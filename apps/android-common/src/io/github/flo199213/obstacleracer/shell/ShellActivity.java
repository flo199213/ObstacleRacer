package io.github.flo199213.obstacleracer.shell;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.os.VibrationAttributes;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Leere Hülle um die Web-App: Vollbild-WebView, die Dateien aus dem lokalen Speicher bekommt.
 *
 * Die Seite läuft unter https://appassets.androidplatform.net/ (sicherer Kontext für WebRTC, Kamera,
 * localStorage), die Dateien liefert shouldInterceptRequest aus der aktiven Version (heruntergeladen oder
 * im APK mitgeliefert). Beim Start wird kurz online nach einer neuen Version gesucht; was länger dauert,
 * läuft im Hintergrund weiter und ist beim nächsten Start aktiv.
 */
public abstract class ShellActivity extends Activity {
    /** Version dieser Hülle. Nur erhöhen, wenn sich die Schnittstelle zur Web-App ändert (→ minShell im Manifest). */
    public static final int SHELL_VERSION = 4;   // 2: keys() und touch() – Bedienlogik liegt ganz in der Web-App; 3: allgemeiner Bluetooth-LE-Baustein (ble*); 4: vibrate(Muster)
    static final int REQ_BLE = 8;
    private Ble ble;
    public static final String ORIGIN = "https://appassets.androidplatform.net/";
    public static final String PUBLIC_URL = "https://flo199213.github.io/ObstacleRacer/";
    static final String TAG = "ObstacleShell";
    /** So lange wartet der (schwarze) Start auf ein Update, bevor der lokale Stand geladen wird. */
    static final long START_WAIT_MS = 4000;

    protected WebView web;
    protected FrameLayout frame;
    protected final Handler ui = new Handler(Looper.getMainLooper());
    private WebUpdater updater;
    private volatile WebUpdater.Active active;
    private volatile String pending;   // installierte, aber noch nicht geladene Version
    private PermissionRequest camRequest;
    private long lastBack;
    private volatile boolean keysClaimed;   // Seite hat mit keys(true) die Fernbedienungs-Tasten übernommen
    private long touchDown;

    /** "android-tv" oder "android" */
    protected abstract String platform();

    /** Ausrichtung, wenn die Seite nichts anderes verlangt. */
    protected int defaultOrientation() { return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED; }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        w.getDecorView().setBackgroundColor(Color.BLACK);
        if (Build.VERSION.SDK_INT >= 28)
            w.getAttributes().layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        setRequestedOrientation(defaultOrientation());

        frame = new FrameLayout(this);
        frame.setBackgroundColor(Color.BLACK);
        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        frame.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(frame);
        immersive();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(100);   // Systemschriftgröße darf das Layout nicht sprengen
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setUserAgentString(s.getUserAgentString() + " ObstacleShell/" + SHELL_VERSION + " (" + platform() + ")");
        WebView.setWebContentsDebuggingEnabled(true);   // chrome://inspect am PC hilft bei Fehlersuche

        ble = new Ble(this, json -> ui.post(() -> { if (web != null) web.evaluateJavascript("window.ObstacleBLE&&window.ObstacleBLE(" + json + ")", null); }));
        web.addJavascriptInterface(new Bridge(), "ObstacleShell");
        web.setWebViewClient(new Client());
        web.setWebChromeClient(new Chrome());

        updater = new WebUpdater(new File(getFilesDir(), "web"), p -> {
            try { return getAssets().open("web/" + p); } catch (IOException e) { return null; }
        }, PUBLIC_URL, SHELL_VERSION);

        // Start: lokalen Stand bestimmen, kurz auf ein Update warten, dann laden
        final CountDownLatch done = new CountDownLatch(1);
        new Thread(() -> {
            WebUpdater.Result r = updater.update();
            Log.i(TAG, "Update: " + r);
            if (r.status == WebUpdater.Status.UPDATED) pending = r.version;
            done.countDown();
            if (r.status == WebUpdater.Status.UPDATED) ui.post(() -> {
                if (active != null && !r.version.equals(active.version))   // kam zu spät für diesen Start
                    Toast.makeText(this, "Update geladen – aktiv beim nächsten Start", Toast.LENGTH_LONG).show();
            });
        }, "web-update").start();
        new Thread(() -> {
            try { done.await(START_WAIT_MS, TimeUnit.MILLISECONDS); } catch (InterruptedException ignored) { }
            WebUpdater.Active a = updater.active();
            ui.post(() -> {
                active = a;
                if (pending != null && pending.equals(a.version)) pending = null;
                Log.i(TAG, "lade Web-Version " + a.version + " (" + a.source + ")");
                web.loadUrl(ORIGIN + "index.html");
            });
        }, "web-start").start();
    }

    /** Vollbild ohne System-Leisten. */
    protected void immersive() {
        View d = getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = d.getWindowInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    @Override public void onWindowFocusChanged(boolean has) { super.onWindowFocusChanged(has); if (has) immersive(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); web.resumeTimers(); immersive(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if (ble != null) ble.closeAll(); if (web != null) { web.destroy(); } super.onDestroy(); }

    /** Zurück: erst an die Seite (Escape schließt Menüs), zweimal schnell hintereinander beendet die App. */
    protected boolean handleBack() {
        long now = System.currentTimeMillis();
        if (now - lastBack < 1800) { finish(); return true; }
        lastBack = now;
        sendKeyToPage("Escape", "Escape", 27);
        Toast.makeText(this, "Nochmal Zurück zum Beenden", Toast.LENGTH_SHORT).show();
        return true;
    }

    protected void sendKeyToPage(String key, String code, int keyCode) {
        String js = "(function(){var o={key:'" + key + "',code:'" + code + "',keyCode:" + keyCode + ",which:" + keyCode + ",bubbles:true,cancelable:true};"
            + "var t=document.activeElement||document.body;t.dispatchEvent(new KeyboardEvent('keydown',o));t.dispatchEvent(new KeyboardEvent('keyup',o));})()";
        web.evaluateJavascript(js, null);
    }

    /** Fernbedienung (kein Gamepad, keine vollwertige Tastatur)? */
    protected static boolean isRemote(KeyEvent e) {
        int src = e.getSource();
        if ((src & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD || (src & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) return false;
        InputDevice d = e.getDevice();
        return d == null || d.getKeyboardType() != InputDevice.KEYBOARD_TYPE_ALPHABETIC;
    }

    /** Tasten, die immer beim System bleiben (Lautstärke, Home, Ein/Aus …). */
    private static boolean systemKey(int k) {
        switch (k) {
            case KeyEvent.KEYCODE_VOLUME_UP: case KeyEvent.KEYCODE_VOLUME_DOWN: case KeyEvent.KEYCODE_VOLUME_MUTE: case KeyEvent.KEYCODE_MUTE:
            case KeyEvent.KEYCODE_HOME: case KeyEvent.KEYCODE_POWER: case KeyEvent.KEYCODE_SLEEP: case KeyEvent.KEYCODE_WAKEUP:
            case KeyEvent.KEYCODE_APP_SWITCH: case KeyEvent.KEYCODE_TV_POWER: case KeyEvent.KEYCODE_TV_INPUT: case KeyEvent.KEYCODE_ASSIST:
            case KeyEvent.KEYCODE_VOICE_ASSIST: case KeyEvent.KEYCODE_SEARCH: case KeyEvent.KEYCODE_ALL_APPS:
                return true;
            default: return false;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        // Hat die Seite die Tasten übernommen, gehen Fernbedienung und Zurück unverändert an sie (window.ObstacleKeys);
        // was sie damit macht (Zeiger, Scrollen, Beenden …), entscheidet allein die Web-App.
        if (keysClaimed && !systemKey(k) && (isRemote(e) || k == KeyEvent.KEYCODE_BACK)
                && (e.getAction() == KeyEvent.ACTION_DOWN || e.getAction() == KeyEvent.ACTION_UP)) {
            String name = KeyEvent.keyCodeToString(k);
            if (name.startsWith("KEYCODE_")) name = name.substring(8);
            web.evaluateJavascript("window.ObstacleKeys&&window.ObstacleKeys(" + Json.quote(name) + "," + e.getAction() + "," + e.getRepeatCount() + ")", null);
            return true;
        }
        if (k == KeyEvent.KEYCODE_BACK) {
            if (e.getAction() == KeyEvent.ACTION_UP) handleBack();
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        if (code == REQ_BLE) { boolean ok = res.length > 0; for (int r : res) if (r != PackageManager.PERMISSION_GRANTED) ok = false; ble.permissionResult(ok); return; }
        if (code == 7 && camRequest != null) {
            PermissionRequest r = camRequest; camRequest = null;
            if (res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED) r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
            else r.deny();
        }
    }

    // ---------- Dateien ausliefern ----------

    private static final Map<String, String> MIME = new HashMap<>();
    static {
        MIME.put("html", "text/html"); MIME.put("js", "text/javascript"); MIME.put("mjs", "text/javascript"); MIME.put("css", "text/css");
        MIME.put("json", "application/json"); MIME.put("woff2", "font/woff2"); MIME.put("woff", "font/woff"); MIME.put("ttf", "font/ttf");
        MIME.put("png", "image/png"); MIME.put("jpg", "image/jpeg"); MIME.put("jpeg", "image/jpeg"); MIME.put("svg", "image/svg+xml");
        MIME.put("webp", "image/webp"); MIME.put("ico", "image/x-icon"); MIME.put("mp3", "audio/mpeg"); MIME.put("ogg", "audio/ogg"); MIME.put("wav", "audio/wav");
    }

    private WebResourceResponse serve(Uri u) {
        String path = u.getPath() == null ? "" : u.getPath();
        if (path.startsWith("/")) path = path.substring(1);
        if (path.isEmpty()) path = "index.html";
        String ext = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1).toLowerCase() : "";
        String mime = MIME.containsKey(ext) ? MIME.get(ext) : "application/octet-stream";
        Map<String, String> h = new HashMap<>();
        h.put("Cache-Control", "no-cache");
        h.put("Access-Control-Allow-Origin", "*");
        InputStream in = null;
        try { WebUpdater.Active a = active; if (a != null) in = updater.open(a, path); } catch (IOException ignored) { }
        if (in == null) return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", h, new ByteArrayInputStream(new byte[0]));
        boolean text = mime.startsWith("text/") || mime.equals("application/json") || mime.equals("image/svg+xml");
        return new WebResourceResponse(mime, text ? "utf-8" : null, 200, "OK", h, in);
    }

    private final class Client extends WebViewClient {
        @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
            Uri u = req.getUrl();
            if ("appassets.androidplatform.net".equals(u.getHost())) return serve(u);
            return null;   // alles andere (PeerJS-Vermittlung …) normal übers Netz
        }
        @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
            Uri u = req.getUrl();
            if ("appassets.androidplatform.net".equals(u.getHost())) return false;
            try { startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
            return true;   // fremde Links im System-Browser öffnen
        }
        @Override public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
            keysClaimed = false;   // jede geladene Seite muss die Tasten selbst übernehmen
            setRequestedOrientation(defaultOrientation());
        }
    }

    private final class Chrome extends WebChromeClient {
        @Override public void onPermissionRequest(PermissionRequest r) {
            ui.post(() -> {
                boolean cam = false;
                for (String res : r.getResources()) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(res)) cam = true;
                if (!cam) { r.deny(); return; }
                if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                } else {
                    camRequest = r;
                    requestPermissions(new String[]{Manifest.permission.CAMERA}, 7);
                }
            });
        }
        @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage m) {
            Log.d(TAG, m.message() + " @" + m.sourceId() + ":" + m.lineNumber());
            return true;
        }
    }

    // ---------- Vibration (Hülle 4) ----------
    private void doVibrate(String json) {
        try {
            String t = json == null ? "" : json.replaceAll("[\\[\\]\\s]", "");
            if (t.isEmpty()) return;
            String[] parts = t.split(",");
            long[] ms = new long[parts.length];
            for (int i = 0; i < parts.length; i++) ms[i] = Math.max(0, Math.min(5000, Math.round(Double.parseDouble(parts[i]))));
            Vibrator v;
            if (Build.VERSION.SDK_INT >= 31) { VibratorManager vm = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE); v = vm == null ? null : vm.getDefaultVibrator(); }
            else v = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            boolean all0 = true; for (long x : ms) if (x > 0) { all0 = false; break; }
            if (all0) { v.cancel(); return; }
            if (Build.VERSION.SDK_INT >= 26) {
                long[] tim = new long[ms.length + 1]; int[] amp = new int[ms.length + 1];
                tim[0] = 0; amp[0] = 0;
                for (int i = 0; i < ms.length; i++) { tim[i + 1] = ms[i]; amp[i + 1] = i % 2 == 0 ? (int) Math.min(255, 70 + ms[i] * 2) : 0; }
                VibrationEffect e = VibrationEffect.createWaveform(tim, v.hasAmplitudeControl() ? amp : null, -1);
                if (Build.VERSION.SDK_INT >= 33) v.vibrate(e, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA));
                else v.vibrate(e);
            } else {
                long[] pat = new long[ms.length + 1]; pat[0] = 0; System.arraycopy(ms, 0, pat, 1, ms.length);
                v.vibrate(pat, -1);
            }
        } catch (Exception e) { Log.w(TAG, "vibrate", e); }
    }

    // ---------- Schnittstelle zur Web-App: window.ObstacleShell ----------

    private final class Bridge {
        @JavascriptInterface public String info() {
            WebUpdater.Active a = active;
            return "{\"platform\":" + Json.quote(platform()) + ",\"shell\":" + SHELL_VERSION
                + ",\"web\":" + Json.quote(a == null ? null : a.version) + ",\"source\":" + Json.quote(a == null ? null : a.source)
                + ",\"pending\":" + Json.quote(pending) + ",\"publicUrl\":" + Json.quote(PUBLIC_URL)
                + ",\"updateUrl\":" + Json.quote(updater.baseUrl()) + "}";
        }
        /** Seite neu laden – mit der neuesten installierten Version. */
        @JavascriptInterface public void restart() { ui.post(() -> recreate()); }
        /** Allgemeiner Baustein: Vibrationsmuster wie navigator.vibrate, als JSON-Liste [an, aus, an, …] in ms.
         *  Die Android-WebView setzt navigator.vibrate nicht um; deshalb vibriert die Hülle selbst (Stärke nach Pulslänge). */
        @JavascriptInterface public void vibrate(String json) { ui.post(() -> doVibrate(json)); }
        /** "landscape", "portrait" oder "auto" */
        @JavascriptInterface public void setOrientation(String o) {
            ui.post(() -> setRequestedOrientation("landscape".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : "portrait".equals(o) ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT : defaultOrientation()));
        }
        /** Andere Update-Adresse (leer = Standard). Gibt "" oder eine Fehlermeldung zurück. */
        @JavascriptInterface public String setUpdateUrl(String url) {
            try { updater.setBaseUrl(url); return ""; } catch (IOException e) { return e.getMessage(); }
        }
        @JavascriptInterface public void exit() { ui.post(() -> finish()); }
        /** true: Fernbedienungs-Tasten und Zurück gehen an window.ObstacleKeys(name, action 0=ab/1=auf, repeat). */
        @JavascriptInterface public void keys(boolean claim) { keysClaimed = claim; }
        /** Echten Finger-Druck auslösen: action 0=ab, 1=auf, 2=bewegen, 3=abbrechen; x/y in CSS-Pixeln. */
        @JavascriptInterface public void touch(int action, float x, float y) { ui.post(() -> injectTouch(action, x, y)); }
        // Bluetooth LE (Shell 3): reiner GATT-Baustein, Antworten über window.ObstacleBLE – die Web-App baut navigator.bluetooth daraus
        @JavascriptInterface public String bleState() { return ble.state(); }
        @JavascriptInterface public void bleScan(String ms) { ui.post(() -> ble.scan(ms)); }
        @JavascriptInterface public void bleStopScan() { ui.post(() -> ble.stopScan()); }
        @JavascriptInterface public void bleConnect(String id, String req) { ui.post(() -> ble.connect(id, req)); }
        @JavascriptInterface public void bleDisconnect(String id) { ui.post(() -> ble.disconnect(id)); }
        @JavascriptInterface public void bleRead(String id, String svc, String chr, String req) { ui.post(() -> ble.read(id, svc, chr, req)); }
        @JavascriptInterface public void bleWrite(String id, String svc, String chr, String b64, boolean withResponse, String req) { ui.post(() -> ble.write(id, svc, chr, b64, withResponse, req)); }
        @JavascriptInterface public void bleNotify(String id, String svc, String chr, boolean on, String req) { ui.post(() -> ble.notify(id, svc, chr, on, req)); }
    }

    private void injectTouch(int action, float x, float y) {
        float d = web.getScale() > 0 ? web.getScale() : getResources().getDisplayMetrics().density;
        long now = android.os.SystemClock.uptimeMillis();
        int a = action == 0 ? MotionEvent.ACTION_DOWN : action == 1 ? MotionEvent.ACTION_UP : action == 2 ? MotionEvent.ACTION_MOVE : MotionEvent.ACTION_CANCEL;
        if (a == MotionEvent.ACTION_DOWN) touchDown = now;
        MotionEvent.PointerProperties[] pp = { new MotionEvent.PointerProperties() };
        pp[0].id = 0; pp[0].toolType = MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords[] pc = { new MotionEvent.PointerCoords() };
        pc[0].x = x * d; pc[0].y = y * d; pc[0].pressure = 1f; pc[0].size = 1f;
        MotionEvent ev = MotionEvent.obtain(touchDown, now, a, 1, pp, pc, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        web.dispatchTouchEvent(ev);
        ev.recycle();
    }
}
