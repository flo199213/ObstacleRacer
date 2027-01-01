// Hält die Web-App lokal aktuell – Swift-Fassung von apps/android-common/.../WebUpdater.java (gleicher Ablauf, gleiche Ablage).
//
// Ablage unter root/ (Application Support/web):
//   current.txt   Zeile 1: aktive Version, Zeile 2: Version der mitgelieferten Kopie, auf der sie beruht
//   v-<version>/  vollständige, geprüfte Kopie + manifest.json
//   .staging/     Arbeitsordner während eines Updates
//   base.txt      abweichende Update-Adresse (optional)
// Mitgelieferte Kopie: Ordner "web" im App-Bundle.
import Foundation
import CryptoKit

final class WebUpdater {
    struct Active { let version: String; let dir: URL; let bundled: Bool; var source: String { bundled ? "mitgeliefert" : "geladen" } }
    enum Status: String { case upToDate, updated, offline, rejected }
    struct Result: CustomStringConvertible {
        let status: Status; let version: String?; let detail: String?; var downloaded = 0, reused = 0
        var description: String { "\(status) \(version ?? "-") (\(downloaded) geladen, \(reused) übernommen) \(detail ?? "")" }
    }
    struct Failure: Error { let offline: Bool; let message: String }

    private static let lock = NSLock()
    private let root: URL, bundledDir: URL, defaultBase: String, shellVersion: Int
    private let fm = FileManager.default
    var connectTimeout: TimeInterval = 3, readTimeout: TimeInterval = 8

    init(root: URL, bundledDir: URL, defaultBase: String, shellVersion: Int) {
        self.root = root; self.bundledDir = bundledDir; self.defaultBase = WebUpdater.withSlash(defaultBase); self.shellVersion = shellVersion
        try? fm.createDirectory(at: root, withIntermediateDirectories: true)
        var r = root; var v = URLResourceValues(); v.isExcludedFromBackup = true; try? r.setResourceValues(v)
    }

    // MARK: lokaler Stand

    /// Zu ladende Version bestimmen und alte Versionsordner wegräumen. Beim Start aufrufen.
    func active() -> Active {
        WebUpdater.lock.lock(); defer { WebUpdater.lock.unlock() }
        let bv = bundledVersion()
        var a = Active(version: bv, dir: bundledDir, bundled: true)
        if let cur = readCurrent(), !cur[0].isEmpty {
            let d = root.appendingPathComponent("v-" + cur[0])
            if cur.count > 1, cur[1] == bv, fm.fileExists(atPath: d.appendingPathComponent("manifest.json").path) { a = Active(version: cur[0], dir: d, bundled: false) }
            else { try? fm.removeItem(at: root.appendingPathComponent("current.txt")) }
        }
        for name in (try? fm.contentsOfDirectory(atPath: root.path)) ?? [] where name.hasPrefix("v-") {
            let d = root.appendingPathComponent(name)
            if a.bundled || d.standardizedFileURL != a.dir.standardizedFileURL { try? fm.removeItem(at: d) }
        }
        return a
    }

    func installedVersion() -> String {
        let bv = bundledVersion()
        if let cur = readCurrent(), cur.count > 1, cur[1] == bv, fm.fileExists(atPath: root.appendingPathComponent("v-\(cur[0])/manifest.json").path) { return cur[0] }
        return bv
    }

    func baseUrl() -> String {
        if let s = try? String(contentsOf: root.appendingPathComponent("base.txt"), encoding: .utf8) {
            let b = s.trimmingCharacters(in: .whitespacesAndNewlines); if b.hasPrefix("http") { return WebUpdater.withSlash(b) }
        }
        return defaultBase
    }

    func setBaseUrl(_ url: String?) throws {
        let f = root.appendingPathComponent("base.txt")
        guard let u = url?.trimmingCharacters(in: .whitespacesAndNewlines), !u.isEmpty else { try? fm.removeItem(at: f); return }
        guard u.hasPrefix("https://") || u.hasPrefix("http://") else { throw Failure(offline: false, message: "keine http(s)-Adresse") }
        try Data(WebUpdater.withSlash(u).utf8).write(to: f, options: .atomic)
    }

    // MARK: Update (blockierend, nicht im Hauptthread aufrufen)

    func update() -> Result {
        WebUpdater.lock.lock(); defer { WebUpdater.lock.unlock() }
        var base = baseUrl()
        do {
            var raw = try get(base + "manifest.json?t=\(Int(Date().timeIntervalSince1970 * 1000))")
            var m = try manifest(raw)
            if let red = m["updateBase"] as? String, red.hasPrefix("http"), WebUpdater.withSlash(red) != base {
                base = WebUpdater.withSlash(red); try setBaseUrl(base)
                raw = try get(base + "manifest.json?t=\(Int(Date().timeIntervalSince1970 * 1000))")
                m = try manifest(raw)
            }
            let ver = m["version"] as! String
            let minShell = (m["minShell"] as? NSNumber)?.intValue ?? 1
            if minShell > shellVersion { return Result(status: .rejected, version: ver, detail: "Web-Version braucht App-Hülle \(minShell) (installiert: \(shellVersion))") }
            if ver == installedVersion() { return Result(status: .upToDate, version: ver, detail: nil) }
            return try install(base: base, ver: ver, raw: raw, m: m)
        } catch let f as Failure {
            return Result(status: f.offline ? .offline : .rejected, version: nil, detail: f.message)
        } catch {
            return Result(status: .rejected, version: nil, detail: "\(error)")
        }
    }

    private func install(base: String, ver: String, raw: Data, m: [String: Any]) throws -> Result {
        guard ver.range(of: "^[A-Za-z0-9._-]{1,64}$", options: .regularExpression) != nil else { throw Failure(offline: false, message: "ungültige Version") }
        let have = installedVersion()
        let haveDir = have == bundledVersion() ? bundledDir : root.appendingPathComponent("v-" + have)
        var local: [String: String] = [:]
        if let lm = try? manifest(Data(contentsOf: haveDir.appendingPathComponent("manifest.json"))), let fl = lm["files"] as? [[String: Any]] {
            for f in fl { if let p = f["path"] as? String, let h = f["sha256"] as? String { local[p] = h } }
        }
        let st = root.appendingPathComponent(".staging")
        try? fm.removeItem(at: st)
        try fm.createDirectory(at: st, withIntermediateDirectories: true)
        var res = Result(status: .updated, version: ver, detail: nil)
        for case let f as [String: Any] in (m["files"] as? [Any]) ?? [] {
            guard let path = f["path"] as? String, let sha0 = f["sha256"] as? String, let size = (f["size"] as? NSNumber)?.intValue else { throw Failure(offline: false, message: "Eintrag unvollständig") }
            let sha = sha0.lowercased()
            guard WebUpdater.safePath(path) else { throw Failure(offline: false, message: "unsicherer Pfad: \(path)") }
            guard sha.range(of: "^[0-9a-f]{64}$", options: .regularExpression) != nil else { throw Failure(offline: false, message: "ungültiger Hash: \(path)") }
            let out = st.appendingPathComponent(path)
            try fm.createDirectory(at: out.deletingLastPathComponent(), withIntermediateDirectories: true)
            var ok = false
            if local[path] == sha, let d = try? Data(contentsOf: haveDir.appendingPathComponent(path)), WebUpdater.check(d, sha, size) {
                try d.write(to: out); ok = true; res.reused += 1
            }
            if !ok {
                let enc = path.split(separator: "/").map { $0.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? String($0) }.joined(separator: "/")
                let d = try get(base + enc + "?v=" + String(sha.prefix(12)))
                guard WebUpdater.check(d, sha, size) else { try? fm.removeItem(at: st); throw Failure(offline: false, message: "Prüfsumme falsch: \(path) (manifest.json veraltet?)") }
                try d.write(to: out); res.downloaded += 1
            }
        }
        try raw.write(to: st.appendingPathComponent("manifest.json"), options: .atomic)
        let dest = root.appendingPathComponent("v-" + ver)
        try? fm.removeItem(at: dest)
        try fm.moveItem(at: st, to: dest)
        try Data("\(ver)\n\(bundledVersion())\n".utf8).write(to: root.appendingPathComponent("current.txt"), options: .atomic)
        return res
    }

    // MARK: Hilfen

    private func bundledVersion() -> String {
        guard let d = try? Data(contentsOf: bundledDir.appendingPathComponent("manifest.json")), let m = try? manifest(d) else { return "?" }
        return m["version"] as! String
    }

    private func readCurrent() -> [String]? {
        guard let s = try? String(contentsOf: root.appendingPathComponent("current.txt"), encoding: .utf8) else { return nil }
        return s.trimmingCharacters(in: .whitespacesAndNewlines).components(separatedBy: "\n")
    }

    private func manifest(_ raw: Data) throws -> [String: Any] {
        guard let m = (try? JSONSerialization.jsonObject(with: raw)) as? [String: Any] else { throw Failure(offline: false, message: "manifest.json unlesbar") }
        guard m["app"] as? String == "ObstacleRacer" else { throw Failure(offline: false, message: "fremdes Manifest") }
        guard (m["format"] as? NSNumber)?.intValue == 1 else { throw Failure(offline: false, message: "unbekanntes Manifest-Format") }
        guard m["files"] is [Any], m["version"] is String else { throw Failure(offline: false, message: "Manifest unvollständig") }
        return m
    }

    static func safePath(_ p: String) -> Bool {
        if p.isEmpty || p.hasPrefix("/") || p.contains("\\") || p.contains(":") || p.contains("\0") { return false }
        for seg in p.split(separator: "/", omittingEmptySubsequences: false) where seg.isEmpty || seg == "." || seg == ".." { return false }
        return true
    }

    private static func check(_ d: Data, _ sha: String, _ size: Int) -> Bool {
        d.count == size && SHA256.hash(data: d).map { String(format: "%02x", $0) }.joined() == sha
    }

    private static func withSlash(_ u: String) -> String { u.hasSuffix("/") ? u : u + "/" }

    private func get(_ url: String) throws -> Data {
        guard let u = URL(string: url) else { throw Failure(offline: false, message: "ungültige Adresse") }
        var req = URLRequest(url: u, cachePolicy: .reloadIgnoringLocalAndRemoteCacheData, timeoutInterval: connectTimeout + readTimeout)
        req.setValue("no-cache", forHTTPHeaderField: "Cache-Control")
        let cfg = URLSessionConfiguration.ephemeral
        cfg.timeoutIntervalForRequest = max(connectTimeout, readTimeout); cfg.timeoutIntervalForResource = connectTimeout + readTimeout + 20
        cfg.waitsForConnectivity = false
        let sem = DispatchSemaphore(value: 0)
        var out: Data?, err: Failure?
        let session = URLSession(configuration: cfg)
        defer { session.finishTasksAndInvalidate() }
        session.dataTask(with: req) { d, r, e in
            if let e = e { err = Failure(offline: true, message: e.localizedDescription) }
            else if let h = r as? HTTPURLResponse, h.statusCode != 200 { err = Failure(offline: true, message: "HTTP \(h.statusCode) für \(url)") }
            else { out = d }
            sem.signal()
        }.resume()
        sem.wait()
        if let e = err { throw e }
        return out ?? Data()
    }
}
