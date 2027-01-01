// Hält die Web-App lokal aktuell – C#-Fassung von apps/android-common/.../WebUpdater.java (gleicher Ablauf, gleiche Ablage).
//
// Ablage unter root\ (%LOCALAPPDATA%\ObstacleRacer\web):
//   current.txt   Zeile 1: aktive Version, Zeile 2: Version der mitgelieferten Kopie, auf der sie beruht
//   v-<version>\  vollständige, geprüfte Kopie + manifest.json
//   .staging\     Arbeitsordner während eines Updates
//   base.txt      abweichende Update-Adresse (optional)
// Mitgelieferte Kopie: Ordner "web" neben der exe.
using System;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Security.Cryptography;
using System.Text;
using System.Text.RegularExpressions;

namespace ObstacleRacer
{
    public sealed class WebUpdater
    {
        public sealed class Active
        {
            public readonly string Version, Dir, Source;
            public Active(string v, string d, bool bundled) { Version = v; Dir = d; Source = bundled ? "mitgeliefert" : "geladen"; }
        }

        public enum Status { UpToDate, Updated, Offline, Rejected }

        public sealed class Result
        {
            public readonly Status Status; public readonly string Version, Detail; public readonly int Downloaded, Reused;
            public Result(Status s, string v, string d, int dl, int re) { Status = s; Version = v; Detail = d; Downloaded = dl; Reused = re; }
            public override string ToString() => $"{Status} {Version} ({Downloaded} geladen, {Reused} übernommen) {Detail}";
        }

        static readonly object Lock = new object();
        readonly string root, bundledDir, defaultBase;
        readonly int shellVersion;
        public int ConnectTimeoutMs = 3000, ReadTimeoutMs = 8000;

        public WebUpdater(string root, string bundledDir, string defaultBase, int shellVersion)
        {
            this.root = root; this.bundledDir = bundledDir; this.defaultBase = WithSlash(defaultBase); this.shellVersion = shellVersion;
            Directory.CreateDirectory(root);
            ServicePointManager.SecurityProtocol |= SecurityProtocolType.Tls12;
        }

        // ---------- lokaler Stand ----------

        /// <summary>Zu ladende Version bestimmen und alte Versionsordner wegräumen. Beim Start aufrufen.</summary>
        public Active GetActive()
        {
            lock (Lock)
            {
                string bv = BundledVersion();
                var a = new Active(bv, bundledDir, true);
                var cur = ReadCurrent();
                if (cur != null && cur[0].Length > 0)
                {
                    string d = Path.Combine(root, "v-" + cur[0]);
                    if (cur.Length > 1 && cur[1] == bv && File.Exists(Path.Combine(d, "manifest.json"))) a = new Active(cur[0], d, false);
                    else TryDelete(Path.Combine(root, "current.txt"));
                }
                foreach (var d in Directory.GetDirectories(root, "v-*"))
                    if (a.Source == "mitgeliefert" || !SamePath(d, a.Dir)) DeleteTree(d);
                return a;
            }
        }

        public string InstalledVersion()
        {
            var cur = ReadCurrent(); string bv = BundledVersion();
            if (cur != null && cur.Length > 1 && cur[1] == bv && File.Exists(Path.Combine(root, "v-" + cur[0], "manifest.json"))) return cur[0];
            return bv;
        }

        public string BaseUrl()
        {
            try
            {
                string f = Path.Combine(root, "base.txt");
                if (File.Exists(f)) { string b = File.ReadAllText(f).Trim(); if (b.StartsWith("http")) return WithSlash(b); }
            }
            catch (IOException) { }
            return defaultBase;
        }

        public void SetBaseUrl(string url)
        {
            string f = Path.Combine(root, "base.txt");
            if (string.IsNullOrWhiteSpace(url)) { TryDelete(f); return; }
            url = url.Trim();
            if (!url.StartsWith("https://") && !url.StartsWith("http://")) throw new IOException("keine http(s)-Adresse");
            WriteAtomic(f, Encoding.UTF8.GetBytes(WithSlash(url)));
        }

        // ---------- Update ----------

        public Result Update()
        {
            lock (Lock)
            {
                string b = BaseUrl();
                try
                {
                    byte[] raw = Get(b + "manifest.json?t=" + DateTime.UtcNow.Ticks);
                    var m = Manifest(raw);
                    if (m.TryGetValue("updateBase", out var red) && red is string rs && rs.StartsWith("http") && WithSlash(rs) != b)
                    {
                        b = WithSlash(rs); SetBaseUrl(b);
                        raw = Get(b + "manifest.json?t=" + DateTime.UtcNow.Ticks);
                        m = Manifest(raw);
                    }
                    string ver = Str(m["version"]);
                    int minShell = m.TryGetValue("minShell", out var ms) && ms is double dm ? (int)dm : 1;
                    if (minShell > shellVersion) return new Result(Status.Rejected, ver, $"Web-Version braucht App-Hülle {minShell} (installiert: {shellVersion})", 0, 0);
                    if (ver == InstalledVersion()) return new Result(Status.UpToDate, ver, null, 0, 0);
                    return Install(b, ver, raw, m);
                }
                catch (WebException e) { return new Result(Status.Offline, null, e.Status + ": " + e.Message, 0, 0); }
                catch (IOException e) { return new Result(Status.Offline, null, e.Message, 0, 0); }
                catch (Exception e) { return new Result(Status.Rejected, null, e.Message, 0, 0); }
            }
        }

        Result Install(string b, string ver, byte[] raw, Dictionary<string, object> m)
        {
            if (!Regex.IsMatch(ver, "^[A-Za-z0-9._-]{1,64}$")) throw new FormatException("ungültige Version");
            string have = InstalledVersion();
            string haveDir = have == BundledVersion() ? bundledDir : Path.Combine(root, "v-" + have);
            var local = new Dictionary<string, string>();
            try
            {
                foreach (var o in (List<object>)Manifest(File.ReadAllBytes(Path.Combine(haveDir, "manifest.json")))["files"])
                { var f = (Dictionary<string, object>)o; local[Str(f["path"])] = Str(f["sha256"]); }
            }
            catch (Exception) { }

            string st = Path.Combine(root, ".staging");
            DeleteTree(st); Directory.CreateDirectory(st);
            int dl = 0, re = 0;
            foreach (var o in (List<object>)m["files"])
            {
                var f = (Dictionary<string, object>)o;
                string path = Str(f["path"]), sha = Str(f["sha256"]).ToLowerInvariant();
                long size = (long)(double)f["size"];
                if (!SafePath(path)) throw new FormatException("unsicherer Pfad: " + path);
                if (!Regex.IsMatch(sha, "^[0-9a-f]{64}$")) throw new FormatException("ungültiger Hash: " + path);
                string outp = Path.Combine(st, path.Replace('/', Path.DirectorySeparatorChar));
                Directory.CreateDirectory(Path.GetDirectoryName(outp));
                bool ok = false;
                if (local.TryGetValue(path, out var lsha) && lsha == sha)
                {
                    try { using (var inp = File.OpenRead(Path.Combine(haveDir, path.Replace('/', Path.DirectorySeparatorChar)))) ok = CopyChecked(inp, outp, sha, size); }
                    catch (IOException) { }
                    if (ok) re++;
                }
                if (!ok)
                {
                    var req = Request(b + EncodePath(path) + "?v=" + sha.Substring(0, 12));
                    using (var resp = (HttpWebResponse)req.GetResponse())
                    using (var inp = resp.GetResponseStream())
                        if (!CopyChecked(inp, outp, sha, size)) { DeleteTree(st); throw new FormatException("Prüfsumme falsch: " + path + " (manifest.json veraltet?)"); }
                    dl++;
                }
            }
            WriteAtomic(Path.Combine(st, "manifest.json"), raw);
            string dest = Path.Combine(root, "v-" + ver);
            DeleteTree(dest);
            Directory.Move(st, dest);
            WriteAtomic(Path.Combine(root, "current.txt"), Encoding.UTF8.GetBytes(ver + "\n" + BundledVersion() + "\n"));
            return new Result(Status.Updated, ver, null, dl, re);
        }

        // ---------- Hilfen ----------

        string BundledVersion()
        {
            try { return Str(Manifest(File.ReadAllBytes(Path.Combine(bundledDir, "manifest.json")))["version"]); }
            catch (Exception) { return "?"; }
        }

        string[] ReadCurrent()
        {
            string f = Path.Combine(root, "current.txt");
            if (!File.Exists(f)) return null;
            try { return File.ReadAllText(f).Trim().Replace("\r", "").Split('\n'); } catch (IOException) { return null; }
        }

        static Dictionary<string, object> Manifest(byte[] raw)
        {
            var m = Json.Parse(Encoding.UTF8.GetString(raw)) as Dictionary<string, object> ?? throw new FormatException("manifest.json ist kein Objekt");
            if (!(m.TryGetValue("app", out var app) && (app as string) == "ObstacleRacer")) throw new FormatException("fremdes Manifest");
            if (!(m.TryGetValue("format", out var fm) && fm is double d && (int)d == 1)) throw new FormatException("unbekanntes Manifest-Format");
            if (!(m.TryGetValue("files", out var fl) && fl is List<object>)) throw new FormatException("files fehlt");
            Str(m.TryGetValue("version", out var v) ? v : null);
            return m;
        }

        static string Str(object o) => o as string ?? throw new FormatException("Text erwartet");

        public static bool SafePath(string p)
        {
            if (string.IsNullOrEmpty(p) || p.StartsWith("/") || p.IndexOf('\\') >= 0 || p.IndexOf(':') >= 0 || p.IndexOf('\0') >= 0) return false;
            foreach (var seg in p.Split('/')) if (seg.Length == 0 || seg == "." || seg == "..") return false;
            return true;
        }

        static string EncodePath(string p)
        {
            var parts = p.Split('/');
            for (int k = 0; k < parts.Length; k++) parts[k] = Uri.EscapeDataString(parts[k]);
            return string.Join("/", parts);
        }

        static string WithSlash(string u) => u.EndsWith("/") ? u : u + "/";
        static bool SamePath(string a, string b) => string.Equals(Path.GetFullPath(a).TrimEnd('\\', '/'), Path.GetFullPath(b).TrimEnd('\\', '/'), StringComparison.OrdinalIgnoreCase);

        HttpWebRequest Request(string url)
        {
            var r = (HttpWebRequest)WebRequest.Create(url);
            r.Timeout = ConnectTimeoutMs + ReadTimeoutMs; r.ReadWriteTimeout = ReadTimeoutMs;
            r.Headers["Cache-Control"] = "no-cache";
            r.UserAgent = "ObstacleShell/" + shellVersion + " (windows)";
            return r;
        }

        byte[] Get(string url)
        {
            var req = Request(url);
            req.Timeout = ConnectTimeoutMs + 2000;
            using (var resp = (HttpWebResponse)req.GetResponse())
            using (var s = resp.GetResponseStream())
            using (var ms = new MemoryStream())
            {
                s.CopyTo(ms);
                if (ms.Length > (1 << 20)) throw new IOException("zu groß");
                return ms.ToArray();
            }
        }

        static bool CopyChecked(Stream inp, string outp, string sha, long size)
        {
            long n = 0;
            using (var h = SHA256.Create())
            {
                using (var o = File.Create(outp))
                {
                    var buf = new byte[65536]; int r;
                    while ((r = inp.Read(buf, 0, buf.Length)) > 0) { o.Write(buf, 0, r); h.TransformBlock(buf, 0, r, null, 0); n += r; if (n > size) break; }
                }
                h.TransformFinalBlock(new byte[0], 0, 0);
                if (n == size && Hex(h.Hash) == sha) return true;
            }
            TryDelete(outp);
            return false;
        }

        static string Hex(byte[] d) { var b = new StringBuilder(); foreach (var x in d) b.Append(x.ToString("x2")); return b.ToString(); }

        static void WriteAtomic(string f, byte[] data)
        {
            string tmp = f + ".tmp";
            using (var o = new FileStream(tmp, FileMode.Create, FileAccess.Write)) { o.Write(data, 0, data.Length); o.Flush(true); }
            if (File.Exists(f)) File.Replace(tmp, f, null); else File.Move(tmp, f);
        }

        static void TryDelete(string f) { try { File.Delete(f); } catch (Exception) { } }
        static void DeleteTree(string d) { try { if (Directory.Exists(d)) Directory.Delete(d, true); } catch (Exception) { } }
    }
}
