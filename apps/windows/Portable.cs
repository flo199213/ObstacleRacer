using System;
using System.IO;
using System.IO.Compression;
using System.Reflection;

namespace ObstacleRacer
{
    /// <summary>
    /// Alles in einer exe: WebView2-Bibliotheken, WebView2Loader.dll und die mitgelieferte Web-Kopie stecken als
    /// Ressourcen in ObstacleRacer.exe. Beim Start werden die Bibliotheken aus dem Speicher geladen, die Lade-DLL und die
    /// Web-Kopie einmalig in den Datenordner entpackt.
    ///
    /// Datenordner (Strecken, Einstellungen, Updates, WebView2-Profil):
    ///   1. "ObstacleRacer-Daten" neben der exe, wenn er existiert oder angelegt werden kann (portabel, z. B. USB-Stick)
    ///   2. sonst – oder wenn es von einer früheren Installation schon Daten gibt – %LOCALAPPDATA%\ObstacleRacer
    /// </summary>
    static class Portable
    {
        public static string ExeDir => AppDomain.CurrentDomain.BaseDirectory;
        public static string DataDir { get; private set; }

        public static void Init()
        {
            AppDomain.CurrentDomain.AssemblyResolve += (s, e) =>
            {
                string name = new AssemblyName(e.Name).Name;
                using (var st = Res("lib." + name + ".dll"))
                {
                    if (st == null) return null;
                    var ms = new MemoryStream(); st.CopyTo(ms);
                    return Assembly.Load(ms.ToArray());
                }
            };
            DataDir = ChooseDataDir();
        }

        static Stream Res(string name) => Assembly.GetExecutingAssembly().GetManifestResourceStream(name);

        static string ChooseDataDir()
        {
            string legacy = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "ObstacleRacer");
            string portable = Path.Combine(ExeDir, "ObstacleRacer-Daten");
            if (Directory.Exists(portable) && Writable(portable)) return portable;
            if (Directory.Exists(Path.Combine(legacy, "WebView2"))) return legacy;   // frühere Installation: Strecken behalten
            try { Directory.CreateDirectory(portable); if (Writable(portable)) return portable; } catch (Exception) { }
            Directory.CreateDirectory(legacy);
            return legacy;
        }

        static bool Writable(string dir)
        {
            try { string t = Path.Combine(dir, ".schreibtest"); File.WriteAllText(t, "ok"); File.Delete(t); return true; }
            catch (Exception) { return false; }
        }

        /// <summary>Ordner mit der passenden WebView2Loader.dll (aus der exe entpackt).</summary>
        public static string LoaderDir()
        {
            var arch = System.Runtime.InteropServices.RuntimeInformation.ProcessArchitecture;
            string rid = arch == System.Runtime.InteropServices.Architecture.Arm64 ? "win-arm64" : Environment.Is64BitProcess ? "win-x64" : "win-x86";
            string dir = Path.Combine(DataDir, "bin", rid), dll = Path.Combine(dir, "WebView2Loader.dll");
            using (var st = Res("native." + rid + ".WebView2Loader.dll"))
            {
                if (st == null) return null;
                if (!File.Exists(dll) || new FileInfo(dll).Length != st.Length)
                {
                    Directory.CreateDirectory(dir);
                    string tmp = dll + ".tmp";
                    using (var f = File.Create(tmp)) st.CopyTo(f);
                    if (File.Exists(dll)) File.Delete(dll);
                    File.Move(tmp, dll);
                }
            }
            return dir;
        }

        /// <summary>Mitgelieferte Web-Kopie (aus der exe entpackt nach bundled\&lt;Version&gt;).</summary>
        public static string BundledDir()
        {
            using (var st = Res("web.zip"))
            {
                if (st == null) return Path.Combine(ExeDir, "web");   // Entwickler-Build ohne eingebettete Kopie
                using (var zip = new ZipArchive(st, ZipArchiveMode.Read))
                {
                    var me = zip.GetEntry("manifest.json");
                    string version = "unbekannt";
                    if (me != null) using (var r = new StreamReader(me.Open())) { var m = Json.Parse(r.ReadToEnd()) as System.Collections.Generic.Dictionary<string, object>; if (m != null && m.TryGetValue("version", out var v)) version = Convert.ToString(v); }
                    string root = Path.Combine(DataDir, "bundled"), dir = Path.Combine(root, version);
                    if (File.Exists(Path.Combine(dir, "manifest.json"))) return dir;
                    string tmp = dir + ".tmp";
                    if (Directory.Exists(tmp)) Directory.Delete(tmp, true);
                    Directory.CreateDirectory(tmp);
                    foreach (var e in zip.Entries)
                    {
                        if (string.IsNullOrEmpty(e.Name)) continue;
                        string p = Path.GetFullPath(Path.Combine(tmp, e.FullName.Replace('/', Path.DirectorySeparatorChar)));
                        if (!p.StartsWith(Path.GetFullPath(tmp) + Path.DirectorySeparatorChar, StringComparison.OrdinalIgnoreCase)) continue;   // kein Pfad-Ausbruch
                        Directory.CreateDirectory(Path.GetDirectoryName(p));
                        using (var i = e.Open()) using (var o = File.Create(p)) i.CopyTo(o);
                    }
                    if (Directory.Exists(dir)) Directory.Delete(dir, true);
                    Directory.Move(tmp, dir);
                    // ältere entpackte Kopien aufräumen
                    foreach (var d in Directory.GetDirectories(root)) if (!string.Equals(d, dir, StringComparison.OrdinalIgnoreCase)) try { Directory.Delete(d, true); } catch (Exception) { }
                    return dir;
                }
            }
        }
    }
}
