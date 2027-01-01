// Leere Hülle um die Web-App: Vollbild-WKWebView, die Dateien vom lokalen Server (LocalServer) bekommt.
// Beim Start kurz online nach einer neuen Version suchen; was länger dauert, läuft weiter und gilt beim nächsten Start.
import UIKit
import WebKit
import CoreHaptics

final class ShellViewController: UIViewController, WKScriptMessageHandler, WKUIDelegate, WKNavigationDelegate {
    static let shellVersion = 2   // 2: vibrate(Muster) über die Taptic Engine
    static let publicUrl = "https://flo199213.github.io/ObstacleRacer/"
    static let startWait: TimeInterval = 4

    private var web: WKWebView!
    private var server: LocalServer!
    private var updater: WebUpdater!
    private var active: WebUpdater.Active!
    private var pending: String?
    private var lockLandscape = false
    private var haptics: CHHapticEngine?

    override var prefersStatusBarHidden: Bool { true }
    override var prefersHomeIndicatorAutoHidden: Bool { true }
    override var preferredScreenEdgesDeferringSystemGestures: UIRectEdge { .all }
    override var supportedInterfaceOrientations: UIInterfaceOrientationMask { lockLandscape ? .landscape : .all }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        let support = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        let bundled = Bundle.main.resourceURL!.appendingPathComponent("web")
        updater = WebUpdater(root: support.appendingPathComponent("web"), bundledDir: bundled, defaultBase: Self.publicUrl, shellVersion: Self.shellVersion)
        server = LocalServer(rootDir: bundled)

        let cfg = WKWebViewConfiguration()
        cfg.allowsInlineMediaPlayback = true
        cfg.mediaTypesRequiringUserActionForPlayback = []
        cfg.websiteDataStore = .default()   // localStorage bleibt erhalten
        cfg.userContentController.add(self, name: "shell")
        cfg.applicationNameForUserAgent = "ObstacleShell/\(Self.shellVersion) (ios)"
        web = WKWebView(frame: view.bounds, configuration: cfg)
        web.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        web.isOpaque = false
        web.backgroundColor = .black
        web.scrollView.backgroundColor = .black
        web.scrollView.isScrollEnabled = false
        web.scrollView.bounces = false
        web.scrollView.contentInsetAdjustmentBehavior = .never
        web.uiDelegate = self
        web.navigationDelegate = self
        if #available(iOS 16.4, *) { web.isInspectable = true }   // Safari → Entwickler hilft bei Fehlersuche
        view.addSubview(web)

        // Update kurz abwarten, dann laden
        let done = DispatchSemaphore(value: 0)
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            guard let self = self else { return }
            let r = self.updater.update()
            NSLog("ObstacleShell Update: \(r)")
            if r.status == .updated { DispatchQueue.main.async { self.pending = r.version } }
            done.signal()
        }
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in
            _ = done.wait(timeout: .now() + Self.startWait)
            guard let self = self else { return }
            let a = self.updater.active()
            self.server.rootDir = a.dir
            let ok = self.server.start()
            DispatchQueue.main.async {
                self.active = a
                if self.pending == a.version { self.pending = nil }
                if ok { self.load() } else { self.fail("Der lokale Server ließ sich nicht starten.") }
            }
        }
        NotificationCenter.default.addObserver(self, selector: #selector(becameActive), name: UIApplication.didBecomeActiveNotification, object: nil)
    }

    @objc private func becameActive() {
        // iOS schließt Sockets im Hintergrund – Server bei Rückkehr neu öffnen (gleicher Port = gleiche Adresse)
        guard active != nil else { return }
        DispatchQueue.global(qos: .userInitiated).async { [weak self] in _ = self?.server.start() }
    }

    private func load() {
        let ucc = web.configuration.userContentController
        ucc.removeAllUserScripts()
        ucc.addUserScript(WKUserScript(source: bridgeScript(), injectionTime: .atDocumentStart, forMainFrameOnly: true))
        web.load(URLRequest(url: URL(string: "http://127.0.0.1:\(server.port)/index.html")!))
    }

    private func fail(_ msg: String) {
        let l = UILabel(frame: view.bounds.insetBy(dx: 30, dy: 30))
        l.text = msg; l.textColor = .white; l.numberOfLines = 0; l.textAlignment = .center
        view.addSubview(l)
    }

    private func bridgeScript() -> String {
        func q(_ s: String?) -> String {
            guard let s = s, let d = try? JSONSerialization.data(withJSONObject: [s]), let t = String(data: d, encoding: .utf8) else { return "null" }
            return String(t.dropFirst().dropLast())
        }
        let info = "{\"platform\":\"ios\",\"shell\":\(Self.shellVersion),\"web\":\(q(active.version)),\"source\":\(q(active.source)),"
            + "\"pending\":\(q(pending)),\"publicUrl\":\(q(Self.publicUrl)),\"updateUrl\":\(q(updater.baseUrl()))}"
        return "(function(){var I=\(q(info));function P(fn,a){try{webkit.messageHandlers.shell.postMessage({fn:fn,arg:a==null?null:String(a)});}catch(e){}}"
            + "window.ObstacleShell={info:function(){return I;},restart:function(){P('restart');},setOrientation:function(o){P('setOrientation',o);},"
            + "setUpdateUrl:function(u){P('setUpdateUrl',u);return '';},vibrate:function(p){P('vibrate',p);},exit:function(){}};})();"
    }

    // MARK: Schnittstelle zur Web-App

    func userContentController(_ ucc: WKUserContentController, didReceive message: WKScriptMessage) {
        guard let m = message.body as? [String: Any], let fn = m["fn"] as? String else { return }
        let arg = m["arg"] as? String
        switch fn {
        case "restart":
            DispatchQueue.global(qos: .userInitiated).async { [weak self] in
                guard let self = self else { return }
                let a = self.updater.active()
                self.server.rootDir = a.dir
                _ = self.server.start()
                DispatchQueue.main.async { self.active = a; if self.pending == a.version { self.pending = nil }; self.load() }
            }
        case "setOrientation": setOrientation(arg == "landscape")
        case "setUpdateUrl": try? updater.setBaseUrl(arg)
        case "vibrate": vibrate(arg)
        default: break
        }
    }

    // Allgemeiner Baustein: Vibrationsmuster wie bei navigator.vibrate, als JSON-Liste [an, aus, an, …] in ms.
    // iPhones geben Webseiten keine Vibration; hier übernimmt die Taptic Engine (Core Haptics). Kurze Pulse (< 30 ms) werden
    // als einzelner Tipp gespielt, längere als Dauer-Vibration; die Stärke wächst mit der Länge (10 ms leicht … ≥ 95 ms voll).
    private func vibrate(_ json: String?) {
        guard let d = json?.data(using: .utf8), let raw = try? JSONSerialization.jsonObject(with: d) as? [Any] else { return }
        let arr = raw.compactMap { ($0 as? NSNumber)?.doubleValue }
        guard !arr.isEmpty else { return }
        if CHHapticEngine.capabilitiesForHardware().supportsHaptics {
            do {
                if haptics == nil {
                    let e = try CHHapticEngine()
                    e.isAutoShutdownEnabled = true
                    e.resetHandler = { [weak self] in try? self?.haptics?.start() }
                    haptics = e
                }
                try haptics?.start()
                var events: [CHHapticEvent] = []
                var t = 0.0
                for (i, ms) in arr.enumerated() {
                    let dur = max(0, ms) / 1000
                    if i % 2 == 0 && dur > 0 {
                        let p = [CHHapticEventParameter(parameterID: .hapticIntensity, value: Float(min(1, 0.25 + dur * 8))),
                                 CHHapticEventParameter(parameterID: .hapticSharpness, value: 0.5)]
                        events.append(dur < 0.03 ? CHHapticEvent(eventType: .hapticTransient, parameters: p, relativeTime: t)
                                                 : CHHapticEvent(eventType: .hapticContinuous, parameters: p, relativeTime: t, duration: dur))
                    }
                    t += dur
                }
                if let e = haptics, !events.isEmpty { try e.makePlayer(with: CHHapticPattern(events: events, parameters: [])).start(atTime: CHHapticTimeImmediate) }
                return
            } catch { NSLog("ObstacleShell Haptik: \(error)") }
        }
        let g = UIImpactFeedbackGenerator(style: arr[0] >= 40 ? .heavy : arr[0] >= 20 ? .medium : .light)
        g.impactOccurred()
    }

    private func setOrientation(_ landscape: Bool) {
        lockLandscape = landscape
        if #available(iOS 16.0, *) {
            setNeedsUpdateOfSupportedInterfaceOrientations()
            if landscape, let scene = view.window?.windowScene {
                scene.requestGeometryUpdate(.iOS(interfaceOrientations: .landscape)) { _ in }
            }
        } else if landscape {
            UIDevice.current.setValue(UIInterfaceOrientation.landscapeRight.rawValue, forKey: "orientation")
            UIViewController.attemptRotationToDeviceOrientation()
        }
    }

    // MARK: WebView

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        if let u = action.request.url, u.host != "127.0.0.1", u.scheme == "http" || u.scheme == "https" {
            UIApplication.shared.open(u); decisionHandler(.cancel); return   // fremde Links in Safari
        }
        decisionHandler(.allow)
    }

    func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
        if lockLandscape { setOrientation(false) }   // jede Seite startet frei drehbar; die Web-App sperrt selbst
    }

    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) { webView.reload() }

    // Kamera für den QR-Scanner ohne zweite Nachfrage (iOS fragt beim ersten Mal selbst, s. NSCameraUsageDescription)
    @available(iOS 15.0, *)
    func webView(_ webView: WKWebView, requestMediaCapturePermissionFor origin: WKSecurityOrigin, initiatedByFrame frame: WKFrameInfo,
                 type: WKMediaCaptureType, decisionHandler: @escaping (WKPermissionDecision) -> Void) {
        decisionHandler(origin.host == "127.0.0.1" ? .grant : .prompt)
    }

    func webView(_ webView: WKWebView, runJavaScriptAlertPanelWithMessage message: String, initiatedByFrame frame: WKFrameInfo, completionHandler: @escaping () -> Void) {
        let a = UIAlertController(title: nil, message: message, preferredStyle: .alert)
        a.addAction(UIAlertAction(title: "OK", style: .default) { _ in completionHandler() })
        present(a, animated: true)
    }

    func webView(_ webView: WKWebView, runJavaScriptConfirmPanelWithMessage message: String, initiatedByFrame frame: WKFrameInfo, completionHandler: @escaping (Bool) -> Void) {
        let a = UIAlertController(title: nil, message: message, preferredStyle: .alert)
        a.addAction(UIAlertAction(title: "Abbrechen", style: .cancel) { _ in completionHandler(false) })
        a.addAction(UIAlertAction(title: "OK", style: .default) { _ in completionHandler(true) })
        present(a, animated: true)
    }
}
