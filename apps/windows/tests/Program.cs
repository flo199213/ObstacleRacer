// Gleiche Szenarien wie apps/android-common/test/UpdaterTest.java
using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Net;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Threading;
using ObstacleRacer;

static class T
{
    static int fails, checks, hits;
    static void Ok(bool c, string what) { checks++; Console.WriteLine((c ? "  ok   " : "  FAIL ") + what); if (!c) fails++; }
    static string Sha(byte[] b) => string.Concat(SHA256.HashData(b).Select(x => x.ToString("x2")));

    static void Site(string dir, Dictionary<string, string> files, string ver, int minShell = 1, string extra = null, Dictionary<string, string> lie = null)
    {
        Directory.CreateDirectory(dir);
        var fl = new List<string>();
        foreach (var e in files)
        {
            var b = Encoding.UTF8.GetBytes(e.Value); var p = Path.Combine(dir, e.Key);
            Directory.CreateDirectory(Path.GetDirectoryName(p)); File.WriteAllBytes(p, b);
            string h = lie != null && lie.ContainsKey(e.Key) ? lie[e.Key] : Sha(b);
            fl.Add($"  {{\"path\": \"{e.Key}\", \"sha256\": \"{h}\", \"size\": {b.Length}}}");
        }
        File.WriteAllText(Path.Combine(dir, "manifest.json"), "{\n \"app\": \"ObstacleRacer\",\n \"format\": 1,\n \"version\": \"" + ver + "\",\n \"minShell\": " + minShell +
            ",\n" + (extra == null ? "" : extra + ",\n") + " \"files\": [\n" + string.Join(",\n", fl) + "\n ]\n}\n");
    }

    sealed class Srv : IDisposable
    {
        readonly HttpListener l = new HttpListener(); public readonly string Url; readonly string dir; readonly int delay;
        public Srv(string dir, string prefix = "", int delay = 0)
        {
            this.dir = dir; this.delay = delay;
            var t = new TcpListener(IPAddress.Loopback, 0); t.Start(); int port = ((IPEndPoint)t.LocalEndpoint).Port; t.Stop();
            Url = $"http://127.0.0.1:{port}/{prefix}"; l.Prefixes.Add($"http://127.0.0.1:{port}/"); l.Start();
            new Thread(Loop) { IsBackground = true }.Start();
        }
        void Loop()
        {
            while (l.IsListening)
            {
                HttpListenerContext c; try { c = l.GetContext(); } catch { return; }
                ThreadPool.QueueUserWorkItem(_ =>
                {
                    try
                    {
                        if (delay > 0) Thread.Sleep(delay);
                        string p = Uri.UnescapeDataString(c.Request.Url.AbsolutePath.TrimStart('/'));
                        if (p != "manifest.json" && !p.EndsWith("/manifest.json")) Interlocked.Increment(ref hits);
                        string f = Path.GetFullPath(Path.Combine(dir, p));
                        if (!f.StartsWith(Path.GetFullPath(dir)) || !File.Exists(f)) { c.Response.StatusCode = 404; c.Response.Close(); return; }
                        var b = File.ReadAllBytes(f); c.Response.ContentLength64 = b.Length; c.Response.OutputStream.Write(b); c.Response.Close();
                    }
                    catch { }
                });
            }
        }
        public void Dispose() { try { l.Stop(); l.Close(); } catch { } }
    }

    static string Read(WebUpdater.Active a, string p) { var f = Path.Combine(a.Dir, p); return File.Exists(f) ? File.ReadAllText(f) : null; }
    static Dictionary<string, string> Base() => new() { ["index.html"] = "<h1>v1</h1>", ["peerjs.min.js"] = "peer();", ["fonts/bangers.css"] = "@font-face{}", ["fonts/a.woff2"] = "FONTDATA" };

    static int Main()
    {
        // --bridge <datei>: nur das eingefügte Skript der Windows-Hülle ausgeben (für den Browsertest)
        var av = Environment.GetCommandLineArgs();
        int bi = Array.IndexOf(av, "--bridge");
        if (bi >= 0 && bi + 1 < av.Length) { File.WriteAllText(av[bi + 1], BridgeJs.Build("{\"platform\":\"windows\",\"shell\":2}", "1")); return 0; }
        string tmp = Path.Combine(Path.GetTempPath(), "updtest-" + Guid.NewGuid().ToString("N"));
        string bundle = Path.Combine(tmp, "bundle"), srvDir = Path.Combine(tmp, "srv"), root = Path.Combine(tmp, "data");
        var files = Base();
        Site(bundle, files, "v1"); Site(srvDir, files, "v1");
        var srv = new Srv(srvDir);
        var u = new WebUpdater(root, bundle, srv.Url, 1);

        Console.WriteLine("1) Erststart");
        var a = u.GetActive();
        Ok(a.Source == "mitgeliefert" && a.Version == "v1", "aktiv: mitgelieferte v1");
        var r = u.Update(); Ok(r.Status == WebUpdater.Status.UpToDate, "Update(): " + r);

        Console.WriteLine("2) v2: nur index.html geändert");
        files["index.html"] = "<h1>v2</h1>"; Site(srvDir, files, "v2"); hits = 0;
        r = u.Update();
        Ok(r.Status == WebUpdater.Status.Updated && r.Downloaded == 1 && r.Reused == 3 && hits == 1, "Update(): " + r + " HTTP-Abrufe " + hits);
        Ok(Read(a, "index.html") == "<h1>v1</h1>", "laufende Sitzung bleibt bei v1");
        a = u.GetActive();
        Ok(a.Version == "v2" && Read(a, "index.html") == "<h1>v2</h1>" && Read(a, "fonts/a.woff2") == "FONTDATA", "nach Neustart v2");

        Console.WriteLine("3) v3: Schrift geändert");
        files["fonts/a.woff2"] = "NEU"; Site(srvDir, files, "v3"); hits = 0;
        r = u.Update(); Ok(r.Status == WebUpdater.Status.Updated && r.Downloaded == 1 && hits == 1, "Update(): " + r);
        a = u.GetActive(); Ok(a.Version == "v3" && !Directory.Exists(Path.Combine(root, "v-v2")), "v3 aktiv, v-v2 weg");

        Console.WriteLine("4) falsche Prüfsumme");
        var f4 = new Dictionary<string, string>(files) { ["index.html"] = "<h1>v4</h1>" };
        Site(srvDir, f4, "v4", lie: new() { ["index.html"] = new string('0', 64) });
        r = u.Update(); Ok(r.Status == WebUpdater.Status.Rejected && u.InstalledVersion() == "v3" && !Directory.Exists(Path.Combine(root, ".staging")), "Update(): " + r);

        Console.WriteLine("5) minShell zu hoch");
        Site(srvDir, f4, "v5", minShell: 2);
        r = u.Update(); Ok(r.Status == WebUpdater.Status.Rejected && u.InstalledVersion() == "v3", "Update(): " + r);

        Console.WriteLine("6) Pfad-Angriff");
        Site(srvDir, files, "v6");
        File.WriteAllText(Path.Combine(srvDir, "manifest.json"), File.ReadAllText(Path.Combine(srvDir, "manifest.json")).Replace("\"fonts/a.woff2\"", "\"../../evil.txt\""));
        r = u.Update(); Ok(r.Status == WebUpdater.Status.Rejected && !File.Exists(Path.Combine(tmp, "evil.txt")), "Update(): " + r);

        Console.WriteLine("7) offline");
        srv.Dispose();
        r = u.Update(); a = u.GetActive();
        Ok(r.Status == WebUpdater.Status.Offline && a.Version == "v3" && Read(a, "index.html") == "<h1>v2</h1>", "Update(): " + r.Status + ", v3 weiter spielbar");

        Console.WriteLine("8) Umzug über updateBase");
        string s2 = Path.Combine(tmp, "srv2"), s3 = Path.Combine(tmp, "srv3");
        var f8 = new Dictionary<string, string>(files) { ["index.html"] = "<h1>neu</h1>" };
        Site(Path.Combine(s2, "neu"), f8, "v8");
        using (var srv2 = new Srv(s2, "neu/"))
        {
            Site(s3, files, "v7", extra: " \"updateBase\": \"" + srv2.Url + "\"");
            using var srv3 = new Srv(s3);
            u.SetBaseUrl(srv3.Url);
            r = u.Update(); a = u.GetActive();
            Ok(r.Status == WebUpdater.Status.Updated && r.Version == "v8" && u.BaseUrl() == srv2.Url && Read(a, "index.html") == "<h1>neu</h1>", "Update(): " + r + " → " + u.BaseUrl());
        }

        Console.WriteLine("9) neue mitgelieferte Kopie (App neu installiert)");
        var f9 = Base(); f9["index.html"] = "<h1>exe-neu</h1>"; Site(bundle, f9, "v9");
        a = u.GetActive();
        Ok(a.Source == "mitgeliefert" && a.Version == "v9" && !Directory.Exists(Path.Combine(root, "v-v8")), "mitgelieferte v9 gilt, v-v8 weg");

        Console.WriteLine("10) Timeout");
        using (var slow = new Srv(srvDir, "", 3000))
        {
            u.SetBaseUrl(slow.Url); u.ConnectTimeoutMs = 300; u.ReadTimeoutMs = 300;
            var t0 = DateTime.UtcNow; r = u.Update(); var dt = (DateTime.UtcNow - t0).TotalMilliseconds;
            Ok(r.Status == WebUpdater.Status.Offline && dt < 2900, $"Update(): {r.Status} nach {dt:0} ms");
        }

        Console.WriteLine("11) Ein-Datei-exe: Datenordner, Lade-DLL und Web-Kopie aus den Ressourcen");
        {
            string pd = Path.Combine(Portable.ExeDir, "ObstacleRacer-Daten");
            if (Directory.Exists(pd)) Directory.Delete(pd, true);
            Portable.Init();
            Ok(Portable.DataDir == pd || Portable.DataDir.EndsWith("ObstacleRacer"), $"Datenordner: {Portable.DataDir}");
            string ld = Portable.LoaderDir();
            Ok(ld != null && File.Exists(Path.Combine(ld, "WebView2Loader.dll")) && new FileInfo(Path.Combine(ld, "WebView2Loader.dll")).Length > 50000, $"Lade-DLL entpackt: {ld}");
            string bd = Portable.BundledDir();
            var man = Json.Parse(File.ReadAllText(Path.Combine(bd, "manifest.json"))) as Dictionary<string, object>;
            bool allOk = true; int n = 0;
            foreach (var fo in (List<object>)man["files"]) { var f = (Dictionary<string, object>)fo; string fp = Path.Combine(bd, ((string)f["path"]).Replace('/', Path.DirectorySeparatorChar)); n++;
                if (!File.Exists(fp) || Sha(File.ReadAllBytes(fp)) != (string)f["sha256"]) allOk = false; }
            Ok(allOk && n > 3, $"Web-Kopie entpackt und geprüft: {n} Dateien in {bd}");
            var t1 = Directory.GetLastWriteTimeUtc(bd); string bd2 = Portable.BundledDir();
            Ok(bd2 == bd && Directory.GetLastWriteTimeUtc(bd2) == t1, "zweiter Start entpackt nicht erneut");
            var bu = new WebUpdater(Path.Combine(Portable.DataDir, "web"), bd, "http://127.0.0.1:1/", 1);
            var act = bu.GetActive();
            Ok(act.Version == (string)man["version"], $"Updater nutzt die entpackte Kopie: {act.Version} ({act.Source})");
            Directory.Delete(pd, true);
        }

        Console.WriteLine();
        Console.WriteLine(fails == 0 ? $"ALLE {checks} PRÜFUNGEN OK" : $"{fails} von {checks} PRÜFUNGEN FEHLGESCHLAGEN");
        try { Directory.Delete(tmp, true); } catch { }
        return fails == 0 ? 0 : 1;
    }
}
