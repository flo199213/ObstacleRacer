// Winziger HTTP-Server nur auf dem Loopback-Gerät: liefert die aktive Web-Version unter http://127.0.0.1:<port>/ aus.
// http://127.0.0.1 gilt als sicherer Kontext (Kamera, WebRTC, localStorage) – und bleibt bei festem Port dieselbe Adresse,
// damit gespeicherte Strecken erhalten bleiben.
import Foundation
import Network

final class LocalServer {
    static let preferredPorts: [UInt16] = [38217, 38218, 38219, 38220]
    private(set) var port: UInt16 = 0
    private var listener: NWListener?
    private var ready = false
    private let queue = DispatchQueue(label: "obstacleracer.server", qos: .userInitiated, attributes: .concurrent)
    /// Ordner der aktiven Web-Version (wird beim Neuladen umgestellt)
    var rootDir: URL

    init(rootDir: URL) { self.rootDir = rootDir }

    /// Startet (oder startet neu, z. B. nach dem Aufwachen aus dem Hintergrund). Blockiert kurz, bis der Port offen ist.
    @discardableResult
    func start() -> Bool {
        if listener != nil, ready { return true }
        listener?.cancel(); listener = nil; ready = false
        let ports = port != 0 ? [port] + LocalServer.preferredPorts.filter { $0 != port } : LocalServer.preferredPorts
        for p in ports {
            let params = NWParameters.tcp
            params.requiredInterfaceType = .loopback
            params.allowLocalEndpointReuse = true
            guard let np = NWEndpoint.Port(rawValue: p), let l = try? NWListener(using: params, on: np) else { continue }
            let sem = DispatchSemaphore(value: 0)
            var ok = false
            l.stateUpdateHandler = { [weak self, weak l] st in
                switch st {
                case .ready: ok = true; sem.signal()
                case .failed, .cancelled:
                    if let self = self, let l = l, self.listener === l { self.ready = false }   // z. B. nach dem Hintergrund → beim Aufwachen neu
                    sem.signal()
                default: break
                }
            }
            l.newConnectionHandler = { [weak self] c in self?.handle(c) }
            l.start(queue: queue)
            _ = sem.wait(timeout: .now() + 2)
            if ok { listener = l; port = p; ready = true; return true }
            l.cancel()
        }
        return false
    }

    func stop() { listener?.cancel(); listener = nil; ready = false }

    private func handle(_ c: NWConnection) {
        c.start(queue: queue)
        receive(c, Data())
    }

    private func receive(_ c: NWConnection, _ buffer: Data) {
        c.receive(minimumIncompleteLength: 1, maximumLength: 65536) { [weak self] data, _, done, err in
            guard let self = self else { c.cancel(); return }
            var buf = buffer
            if let d = data { buf.append(d) }
            if let r = buf.range(of: Data("\r\n\r\n".utf8)) {
                let head = String(decoding: buf[..<r.lowerBound], as: UTF8.self)
                self.respond(c, head)
            } else if done || err != nil || buf.count > 65536 {
                c.cancel()
            } else {
                self.receive(c, buf)
            }
        }
    }

    private static let mime: [String: String] = [
        "html": "text/html; charset=utf-8", "js": "text/javascript; charset=utf-8", "mjs": "text/javascript; charset=utf-8",
        "css": "text/css; charset=utf-8", "json": "application/json; charset=utf-8", "woff2": "font/woff2", "woff": "font/woff",
        "ttf": "font/ttf", "png": "image/png", "jpg": "image/jpeg", "jpeg": "image/jpeg", "svg": "image/svg+xml", "webp": "image/webp",
        "ico": "image/x-icon", "mp3": "audio/mpeg", "ogg": "audio/ogg", "wav": "audio/wav",
    ]

    private func respond(_ c: NWConnection, _ head: String) {
        let first = head.components(separatedBy: "\r\n").first ?? ""
        let parts = first.split(separator: " ")
        var status = "404 Not Found", type = "text/plain; charset=utf-8", body = Data()
        if parts.count >= 2, parts[0] == "GET" || parts[0] == "HEAD" {
            var path = String(parts[1])
            if let q = path.firstIndex(where: { $0 == "?" || $0 == "#" }) { path = String(path[..<q]) }
            path = path.removingPercentEncoding ?? path
            while path.hasPrefix("/") { path.removeFirst() }
            if path.isEmpty { path = "index.html" }
            if WebUpdater.safePath(path), let d = try? Data(contentsOf: rootDir.appendingPathComponent(path)) {
                status = "200 OK"; body = parts[0] == "HEAD" ? Data() : d
                type = LocalServer.mime[(path as NSString).pathExtension.lowercased()] ?? "application/octet-stream"
            }
        } else if parts.count >= 1 {
            status = "405 Method Not Allowed"
        }
        var h = "HTTP/1.1 \(status)\r\nContent-Type: \(type)\r\nContent-Length: \(body.count)\r\n"
        h += "Cache-Control: no-cache\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n"
        var out = Data(h.utf8); out.append(body)
        c.send(content: out, completion: .contentProcessed { _ in c.cancel() })
    }
}
