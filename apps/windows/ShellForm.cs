// Leere Hülle um die Web-App: randloses Vollbildfenster mit WebView2 (Edge-Engine, auf Windows 10/11 vorinstalliert).
// Die Seite läuft unter https://appassets.obstacleracer/ (sicherer Kontext für WebRTC, Kamera, localStorage);
// dahinter liegt per Ordner-Zuordnung die aktive Version (heruntergeladen oder neben der exe mitgeliefert).
//   F11            Vollbild an/aus
//   Alt+F4         beenden
using System;
using System.Drawing;
using System.IO;
using System.Threading;
using System.Threading.Tasks;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace ObstacleRacer
{
    public sealed class ShellForm : Form
    {
        public const int ShellVersion = 2;   // 2: Bluetooth-LE-Baustein (ble*) und saveFile
        const string Host = "appassets.obstacleracer";
        const string PublicUrl = "https://flo199213.github.io/ObstacleRacer/";
        const int StartWaitMs = 4000;

        readonly WebView2 web = new WebView2();
        readonly string dataDir = Portable.DataDir;   // neben der exe (portabel) oder %LOCALAPPDATA%\ObstacleRacer
        WebUpdater updater;
        WebUpdater.Active active;
        volatile string pending;
        bool fullscreen;
        Rectangle windowedBounds;
        string injectedScriptId;
        BleBridge ble;

        public ShellForm()
        {
            Text = "ObstacleRacer";
            BackColor = Color.Black;
            KeyPreview = true;
            try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch (Exception) { }
            StartPosition = FormStartPosition.CenterScreen;
            Size = new Size(1280, 800);
            web.DefaultBackgroundColor = Color.Black;
            web.Dock = DockStyle.Fill;
            Controls.Add(web);
            SetFullscreen(!Environment.GetCommandLineArgs().Contains("--window"));
            Load += async (s, e) => await StartAsync();
        }

        void SetFullscreen(bool on)
        {
            if (on == fullscreen && FormBorderStyle == (on ? FormBorderStyle.None : FormBorderStyle.Sizable)) return;
            fullscreen = on;
            if (on)
            {
                if (WindowState == FormWindowState.Normal) windowedBounds = Bounds;
                FormBorderStyle = FormBorderStyle.None;
                WindowState = FormWindowState.Normal;
                Bounds = Screen.FromControl(this).Bounds;
                TopMost = false;
            }
            else
            {
                FormBorderStyle = FormBorderStyle.Sizable;
                if (!windowedBounds.IsEmpty) Bounds = windowedBounds;
            }
        }

        protected override bool ProcessCmdKey(ref Message msg, Keys keyData)
        {
            if (keyData == Keys.F11) { SetFullscreen(!fullscreen); return true; }
            return base.ProcessCmdKey(ref msg, keyData);
        }

        async Task StartAsync()
        {
            // WebView2Loader.dll und die Web-Kopie stecken in der exe und werden in den Datenordner entpackt
            string bundled;
            try
            {
                string loader = Portable.LoaderDir();
                if (loader != null) CoreWebView2Environment.SetLoaderDllFolderPath(loader);
                bundled = Portable.BundledDir();
            }
            catch (Exception ex)
            {
                MessageBox.Show(this, "ObstacleRacer konnte seine Dateien nicht entpacken:\n" + ex.Message + "\n\nDatenordner: " + dataDir, "ObstacleRacer", MessageBoxButtons.OK, MessageBoxIcon.Error);
                Close(); return;
            }
            updater = new WebUpdater(Path.Combine(dataDir, "web"), bundled, PublicUrl, ShellVersion);

            // kurz auf ein Update warten, dann laden; längere Downloads laufen weiter und gelten beim nächsten Start
            var upd = Task.Run(() =>
            {
                var r = updater.Update();
                if (r.Status == WebUpdater.Status.Updated) pending = r.Version;
                return r;
            });
            var envTask = CreateEnvironment();
            await Task.WhenAny(upd, Task.Delay(StartWaitMs));
            active = updater.GetActive();
            if (pending == active.Version) pending = null;

            CoreWebView2Environment env;
            try { env = await envTask; await web.EnsureCoreWebView2Async(env); }
            catch (Exception ex)
            {
                MessageBox.Show(this, "Die WebView2-Laufzeit von Microsoft fehlt oder startet nicht.\n\n" +
                    "Bitte installieren: https://go.microsoft.com/fwlink/p/?LinkId=2124703\n\n" + ex.Message,
                    "ObstacleRacer", MessageBoxButtons.OK, MessageBoxIcon.Error);
                Close();
                return;
            }
            var core = web.CoreWebView2;
            var st = core.Settings;
            st.AreDefaultContextMenusEnabled = false;
            st.IsZoomControlEnabled = false;
            st.IsStatusBarEnabled = false;
            st.AreBrowserAcceleratorKeysEnabled = false;   // kein Strg+R/Strg+W/F5 aus Versehen mitten im Rennen
            st.IsPinchZoomEnabled = false;
            st.UserAgent = st.UserAgent + " ObstacleShell/" + ShellVersion + " (windows)";
            core.PermissionRequested += (s, e) =>
            {
                if (e.PermissionKind == CoreWebView2PermissionKind.Camera || e.PermissionKind == CoreWebView2PermissionKind.Microphone ||
                    e.PermissionKind == CoreWebView2PermissionKind.Autoplay || e.PermissionKind == CoreWebView2PermissionKind.WindowManagement)
                    e.State = CoreWebView2PermissionState.Allow;
            };
            core.NewWindowRequested += (s, e) => { e.Handled = true; OpenExternal(e.Uri); };
            core.NavigationStarting += (s, e) =>
            {
                if (!Uri.TryCreate(e.Uri, UriKind.Absolute, out var u) || u.Host == Host) return;
                e.Cancel = true; OpenExternal(e.Uri);   // fremde Links im normalen Browser
            };
            core.ContainsFullScreenElementChanged += (s, e) => SetFullscreen(core.ContainsFullScreenElement || fullscreen);
            core.WebMessageReceived += OnMessage;
            ble = new BleBridge(json => Post("{\"ble\":" + json + "}"));
            FormClosed += (s, e) => { try { ble.Dispose(); } catch (Exception) { } };
            await LoadActive();

            _ = upd.ContinueWith(t =>
            {
                if (t.Result.Status == WebUpdater.Status.Updated && t.Result.Version != active.Version)
                    BeginInvoke((Action)(() => Text = "ObstacleRacer – Update geladen, aktiv beim nächsten Start"));
            });
        }

        async Task LoadActive()
        {
            var core = web.CoreWebView2;
            core.SetVirtualHostNameToFolderMapping(Host, active.Dir, CoreWebView2HostResourceAccessKind.Allow);
            if (injectedScriptId != null) core.RemoveScriptToExecuteOnDocumentCreated(injectedScriptId);
            injectedScriptId = await core.AddScriptToExecuteOnDocumentCreatedAsync(BridgeScript());
            core.Navigate("https://" + Host + "/index.html");
        }

        Task<CoreWebView2Environment> CreateEnvironment()
        {
            var opts = new CoreWebView2EnvironmentOptions("--autoplay-policy=no-user-gesture-required");
            return CoreWebView2Environment.CreateAsync(null, Path.Combine(dataDir, "WebView2"), opts);
        }

        /// <summary>window.ObstacleShell für die Web-App (gleiche Schnittstelle wie Android/iOS).</summary>
        string BridgeScript()
        {
            string info = "{\"platform\":\"windows\",\"shell\":" + ShellVersion + ",\"web\":" + Json.Quote(active.Version) +
                ",\"source\":" + Json.Quote(active.Source) + ",\"pending\":" + Json.Quote(pending) +
                ",\"publicUrl\":" + Json.Quote(PublicUrl) + ",\"updateUrl\":" + Json.Quote(updater.BaseUrl()) + "}";
            return BridgeJs.Build(info, ble != null ? ble.State : "1");
        }

        void Post(string json)
        {
            if (IsDisposed) return;
            if (InvokeRequired) { try { BeginInvoke((Action)(() => Post(json))); } catch (Exception) { } return; }
            try { web.CoreWebView2?.PostWebMessageAsString(json); } catch (Exception) { }
        }

        /// <summary>Aufzeichnung speichern: Ordner „Aufzeichnungen“ neben der exe, sonst im Datenordner.</summary>
        static string SaveFile(string name, string text)
        {
            name = Path.GetFileName(name ?? "aufzeichnung.json");
            foreach (var root in new[] { Portable.ExeDir, Portable.DataDir })
            {
                try
                {
                    string dir = Path.Combine(root, "Aufzeichnungen"); Directory.CreateDirectory(dir);
                    string p = Path.Combine(dir, name); File.WriteAllText(p, text ?? "", new System.Text.UTF8Encoding(false)); return p;
                }
                catch (Exception) { }
            }
            return null;
        }

        async void OnMessage(object sender, CoreWebView2WebMessageReceivedEventArgs e)
        {
            try
            {
                var m = Json.Parse(e.TryGetWebMessageAsString()) as System.Collections.Generic.Dictionary<string, object>;
                if (m == null) return;
                string fn = m.TryGetValue("fn", out var f) ? f as string : null, arg = m.TryGetValue("arg", out var a) ? a as string : null;
                var args = m.TryGetValue("args", out var aa) && aa is System.Collections.Generic.List<object> l ? l.ConvertAll(x => x as string) : new System.Collections.Generic.List<string>();
                string A(int i) => i < args.Count ? args[i] : null;
                switch (fn)
                {
                    case "bleScan": ble.Scan(A(0)); break;
                    case "bleStopScan": ble.StopScan(); break;
                    case "bleConnect": ble.Connect(A(0), A(1)); break;
                    case "bleDisconnect": ble.Disconnect(A(0)); break;
                    case "bleRead": ble.Read(A(0), A(1), A(2), A(3)); break;
                    case "bleWrite": ble.Write(A(0), A(1), A(2), A(3), A(4) == "1", A(5)); break;
                    case "bleNotify": ble.Notify(A(0), A(1), A(2), A(3) == "1", A(4)); break;
                    case "saveFile": { string n = A(0), t = A(1); string p = await Task.Run(() => SaveFile(n, t)); Post("{\"saved\":" + Json.Quote(p) + "}"); break; }
                    case "restart":
                        active = updater.GetActive();
                        if (pending == active.Version) pending = null;
                        await LoadActive();
                        break;
                    case "setUpdateUrl": updater.SetBaseUrl(arg); break;
                    case "exit": Close(); break;
                }
            }
            catch (Exception) { }
        }

        static void OpenExternal(string url)
        {
            try { System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo(url) { UseShellExecute = true }); } catch (Exception) { }
        }
    }

    static class ArgsExt
    {
        public static bool Contains(this string[] a, string v) { foreach (var x in a) if (string.Equals(x, v, StringComparison.OrdinalIgnoreCase)) return true; return false; }
    }
}
