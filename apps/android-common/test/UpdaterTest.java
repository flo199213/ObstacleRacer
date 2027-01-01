import io.github.flo199213.obstacleracer.shell.WebUpdater;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * JVM-Test des Updaters gegen einen lokalen HTTP-Server.
 * Aufruf: apps/android-common/test/run-tests.sh
 */
public class UpdaterTest {
    static int fails = 0, checks = 0;
    static void ok(boolean c, String what) { checks++; System.out.println((c ? "  ok   " : "  FAIL ") + what); if (!c) fails++; }

    static String sha(byte[] b) throws Exception { StringBuilder s = new StringBuilder(); for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x & 255)); return s.toString(); }

    /** Legt in dir die Dateien an und schreibt ein manifest.json wie tools/make_manifest.py. */
    static String site(Path dir, Map<String, String> files, String version, int minShell, String extra, Map<String, String> lieAbout) throws Exception {
        Files.createDirectories(dir);
        StringBuilder fl = new StringBuilder();
        for (Map.Entry<String, String> e : files.entrySet()) {
            byte[] b = e.getValue().getBytes(StandardCharsets.UTF_8);
            Path p = dir.resolve(e.getKey()); Files.createDirectories(p.getParent()); Files.write(p, b);
            String h = lieAbout != null && lieAbout.containsKey(e.getKey()) ? lieAbout.get(e.getKey()) : sha(b);
            if (fl.length() > 0) fl.append(",\n");
            fl.append("  {\"path\": \"").append(e.getKey()).append("\", \"sha256\": \"").append(h).append("\", \"size\": ").append(b.length).append("}");
        }
        String m = "{\n \"app\": \"ObstacleRacer\",\n \"format\": 1,\n \"version\": \"" + version + "\",\n \"minShell\": " + minShell + ",\n"
            + (extra == null ? "" : extra + ",\n") + " \"entry\": \"index.html\",\n \"files\": [\n" + fl + "\n ]\n}\n";
        Files.write(dir.resolve("manifest.json"), m.getBytes(StandardCharsets.UTF_8));
        return version;
    }

    static final AtomicInteger hits = new AtomicInteger();
    static HttpServer serve(Path dir) throws IOException {
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        s.createContext("/", ex -> {
            String p = ex.getRequestURI().getPath().substring(1);
            Path f = dir.resolve(p).normalize();
            if (!p.equals("manifest.json")) hits.incrementAndGet();
            if (!f.startsWith(dir) || !Files.isRegularFile(f)) { ex.sendResponseHeaders(404, -1); ex.close(); return; }
            byte[] b = Files.readAllBytes(f);
            ex.sendResponseHeaders(200, b.length); ex.getResponseBody().write(b); ex.close();
        });
        s.start();
        return s;
    }

    static String read(WebUpdater u, WebUpdater.Active a, String p) throws IOException {
        try (InputStream in = u.open(a, p)) { return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    }

    static Map<String, String> base() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("index.html", "<h1>v1</h1>"); m.put("peerjs.min.js", "peer();"); m.put("fonts/bangers.css", "@font-face{}"); m.put("fonts/a.woff2", "FONTDATA");
        return m;
    }

    public static void main(String[] args) throws Exception {
        Path tmp = Files.createTempDirectory("updtest");
        Path bundleDir = tmp.resolve("bundle"), srv = tmp.resolve("srv"), root = tmp.resolve("data");
        Map<String, String> files = base();
        String v1 = site(bundleDir, files, "v1", 1, null, null);
        site(srv, files, "v1", 1, null, null);
        HttpServer http = serve(srv);
        String url = "http://127.0.0.1:" + http.getAddress().getPort() + "/";
        WebUpdater.Bundled bundled = p -> { Path f = bundleDir.resolve(p); return Files.isRegularFile(f) ? Files.newInputStream(f) : null; };
        WebUpdater u = new WebUpdater(root.toFile(), bundled, url, 1);

        System.out.println("1) Erststart, Server = mitgelieferte Version");
        WebUpdater.Active a = u.active();
        ok(a.dir == null && a.version.equals(v1), "aktiv: mitgelieferte Kopie v1");
        WebUpdater.Result r = u.update();
        ok(r.status == WebUpdater.Status.UP_TO_DATE, "update(): " + r);
        ok(read(u, a, "index.html").equals("<h1>v1</h1>"), "index.html aus der mitgelieferten Kopie");
        ok(read(u, a, "../etc/passwd") == null && read(u, a, "fehlt.js") == null, "unsichere/fehlende Pfade → null");

        System.out.println("2) Server hat v2 (nur index.html geändert)");
        files.put("index.html", "<h1>v2</h1>");
        site(srv, files, "v2", 1, null, null);
        hits.set(0);
        r = u.update();
        ok(r.status == WebUpdater.Status.UPDATED && "v2".equals(r.version), "update(): " + r);
        ok(r.downloaded == 1 && r.reused == 3 && hits.get() == 1, "nur 1 Datei geladen, 3 lokal übernommen (HTTP-Abrufe: " + hits.get() + ")");
        ok(read(u, a, "index.html").equals("<h1>v1</h1>"), "laufende Sitzung bleibt bei v1");
        ok(u.installedVersion().equals("v2"), "installiert: v2 (aktiv nach Neustart)");
        a = u.active();
        ok(a.dir != null && a.version.equals("v2") && read(u, a, "index.html").equals("<h1>v2</h1>"), "nach Neustart: v2 aus Datenordner");
        ok(read(u, a, "fonts/a.woff2").equals("FONTDATA"), "Unterordner-Datei übernommen");

        System.out.println("3) v3: Schrift geändert – Rest kommt aus dem v2-Ordner");
        files.put("fonts/a.woff2", "FONTDATA-NEU");
        site(srv, files, "v3", 1, null, null);
        hits.set(0);
        r = u.update();
        ok(r.status == WebUpdater.Status.UPDATED && r.downloaded == 1 && hits.get() == 1, "update(): " + r);
        a = u.active();
        ok(a.version.equals("v3") && read(u, a, "fonts/a.woff2").equals("FONTDATA-NEU") && read(u, a, "index.html").equals("<h1>v2</h1>"), "v3 aktiv, Inhalt stimmt");
        ok(!Files.exists(root.resolve("v-v2")), "alter Ordner v-v2 aufgeräumt");

        System.out.println("4) v4 mit falscher Prüfsumme (manifest.json veraltet)");
        Map<String, String> f4 = new LinkedHashMap<>(files); f4.put("index.html", "<h1>v4</h1>");
        site(srv, f4, "v4", 1, null, Map.of("index.html", "0".repeat(64)));
        r = u.update();
        ok(r.status == WebUpdater.Status.REJECTED, "update(): " + r);
        ok(u.installedVersion().equals("v3") && !Files.exists(root.resolve(".staging")), "v3 bleibt, Arbeitsordner weg");

        System.out.println("5) minShell zu hoch");
        site(srv, f4, "v5", 2, null, null);
        r = u.update();
        ok(r.status == WebUpdater.Status.REJECTED && r.detail.contains("App-Hülle 2"), "update(): " + r);
        ok(u.installedVersion().equals("v3"), "v3 bleibt");

        System.out.println("6) Pfad-Angriff im Manifest");
        Path evil = tmp.resolve("evil");
        site(srv, files, "v6", 1, null, null);
        String m6 = Files.readString(srv.resolve("manifest.json")).replace("\"fonts/a.woff2\"", "\"../../evil.txt\"");
        Files.writeString(srv.resolve("manifest.json"), m6);
        r = u.update();
        ok(r.status == WebUpdater.Status.REJECTED && r.detail.contains("unsicher"), "update(): " + r);
        ok(!Files.exists(tmp.resolve("evil.txt")) && !Files.exists(evil), "nichts außerhalb geschrieben");

        System.out.println("7) offline");
        http.stop(0);
        r = u.update();
        ok(r.status == WebUpdater.Status.OFFLINE, "update(): " + r);
        a = u.active();
        ok(a.version.equals("v3") && read(u, a, "index.html").equals("<h1>v2</h1>"), "offline spielbar mit v3");

        System.out.println("8) Umzug der Web-App über updateBase");
        Path srv2 = tmp.resolve("srv2");
        Map<String, String> f8 = new LinkedHashMap<>(files); f8.put("index.html", "<h1>neu-zuhause</h1>");
        HttpServer http2 = serve(srv2);
        String url2 = "http://127.0.0.1:" + http2.getAddress().getPort() + "/neu/";
        Files.createDirectories(srv2.resolve("neu"));
        site(srv2.resolve("neu"), f8, "v8", 1, null, null);
        Path srv3 = tmp.resolve("srv3");
        site(srv3, files, "v7", 1, " \"updateBase\": \"" + url2 + "\"", null);
        HttpServer http3 = serve(srv3);
        u.setBaseUrl("http://127.0.0.1:" + http3.getAddress().getPort() + "/");
        r = u.update();
        ok(r.status == WebUpdater.Status.UPDATED && "v8".equals(r.version), "update(): " + r);
        ok(u.baseUrl().equals(url2), "neue Adresse gemerkt: " + u.baseUrl());
        a = u.active();
        ok(read(u, a, "index.html").equals("<h1>neu-zuhause</h1>"), "Inhalt vom neuen Ort");
        http2.stop(0); http3.stop(0);

        System.out.println("9) App mit neuerer mitgelieferter Kopie neu installiert");
        Map<String, String> f9 = base(); f9.put("index.html", "<h1>apk-neu</h1>");
        site(bundleDir, f9, "v9", 1, null, null);
        a = u.active();
        ok(a.dir == null && a.version.equals("v9") && read(u, a, "index.html").equals("<h1>apk-neu</h1>"), "mitgelieferte v9 gilt");
        ok(!Files.exists(root.resolve("v-v8")), "heruntergeladene v8 aufgeräumt");

        System.out.println("10) Server-Timeout");
        HttpServer slow = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        slow.createContext("/", ex -> { try { Thread.sleep(3000); } catch (InterruptedException ignored) { } ex.sendResponseHeaders(500, -1); ex.close(); });
        slow.setExecutor(java.util.concurrent.Executors.newCachedThreadPool()); slow.start();
        u.setBaseUrl("http://127.0.0.1:" + slow.getAddress().getPort() + "/");
        u.readTimeoutMs = 500;
        long t0 = System.currentTimeMillis();
        r = u.update();
        long dt = System.currentTimeMillis() - t0;
        ok(r.status == WebUpdater.Status.OFFLINE && dt < 2000, "update(): " + r.status + " nach " + dt + " ms");
        slow.stop(0);

        System.out.println();
        System.out.println(fails == 0 ? "ALLE " + checks + " PRÜFUNGEN OK" : fails + " von " + checks + " PRÜFUNGEN FEHLGESCHLAGEN");
        System.exit(fails == 0 ? 0 : 1);
    }
}
