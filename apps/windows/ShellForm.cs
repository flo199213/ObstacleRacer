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
        public const int ShellVersion = 1;
        const string Host = "appassets.obstacleracer";
        const string PublicUrl = "https://flo199213.github.io/ObstacleRacer/";
        const int StartWaitMs = 4000;

        readonly WebView2 web = new WebView2();
        readonly string dataDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "ObstacleRacer");
        WebUpdater updater;
        WebUpdater.Active active;
        volatile string pending;
        bool fullscreen;
        Rectangle windowedBounds;
        string injectedScriptId;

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
            // WebView2Loader.dll liegt bei AnyCPU unter runtimes\win-<arch>\native – explizit setzen
            var arch = System.Runtime.InteropServices.RuntimeInformation.ProcessArchitecture;
            string rid = arch == System.Runtime.InteropServices.Architecture.Arm64 ? "win-arm64" : Environment.Is64BitProcess ? "win-x64" : "win-x86";
            string loader = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "runtimes", rid, "native");
            if (File.Exists(Path.Combine(loader, "WebView2Loader.dll")) && !File.Exists(Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "WebView2Loader.dll")))
                try { CoreWebView2Environment.SetLoaderDllFolderPath(loader); } catch (Exception) { }
            string bundled = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "web");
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
            return "(function(){if(window.top!==window)return;var I=" + Json.Quote(info) + ";" +
                "function P(fn,a){try{window.chrome.webview.postMessage(JSON.stringify({fn:fn,arg:a==null?null:String(a)}));}catch(e){}}" +
                "window.ObstacleShell={info:function(){return I;},restart:function(){P('restart');},setOrientation:function(o){}," +
                "setUpdateUrl:function(u){P('setUpdateUrl',u);return '';},exit:function(){P('exit');}};})();";
        }

        async void OnMessage(object sender, CoreWebView2WebMessageReceivedEventArgs e)
        {
            try
            {
                var m = Json.Parse(e.TryGetWebMessageAsString()) as System.Collections.Generic.Dictionary<string, object>;
                if (m == null) return;
                string fn = m.TryGetValue("fn", out var f) ? f as string : null, arg = m.TryGetValue("arg", out var a) ? a as string : null;
                switch (fn)
                {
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
