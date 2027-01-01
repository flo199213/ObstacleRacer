package io.github.flo199213.obstacleracer.shell;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hält die Web-App lokal aktuell – reines Java (kein Android), damit es auf der JVM testbar ist.
 *
 * Ablage unter root/:
 *   current.txt      Zeile 1: aktive Version, Zeile 2: Version der mitgelieferten Kopie, auf der sie beruht
 *   v-<version>/     vollständige, geprüfte Kopie aller Dateien + manifest.json
 *   .staging/        Arbeitsordner während eines Updates
 *   base.txt         abweichende Update-Adresse (optional)
 * Ohne current.txt (oder wenn die App mit neuerer Kopie neu installiert wurde) gilt die mitgelieferte Kopie.
 *
 * Ablauf eines Updates: manifest.json laden → nur Dateien mit anderem sha256 herunterladen, unveränderte
 * lokal kopieren → alles prüfen → Ordner umbenennen → current.txt atomar ersetzen. Ein Fehler lässt den
 * alten Stand unberührt. Alte Versionsordner räumt {@link #active()} beim nächsten Start weg.
 */
public final class WebUpdater {
    public interface Bundled { InputStream open(String path) throws IOException; }

    public static final class Active {
        public final String version;   // Web-Version (aus manifest.json)
        public final File dir;         // null = mitgelieferte Kopie
        public final String source;    // "mitgeliefert" oder "geladen"
        Active(String v, File d) { version = v; dir = d; source = d == null ? "mitgeliefert" : "geladen"; }
    }

    public enum Status { UP_TO_DATE, UPDATED, OFFLINE, REJECTED }

    public static final class Result {
        public final Status status; public final String version; public final String detail;
        public final int downloaded, reused;
        Result(Status s, String v, String d, int dl, int re) { status = s; version = v; detail = d; downloaded = dl; reused = re; }
        @Override public String toString() { return status + " " + version + " (" + downloaded + " geladen, " + reused + " übernommen) " + (detail == null ? "" : detail); }
    }

    private static final Object LOCK = new Object();
    private final File root;
    private final Bundled bundled;
    private final String defaultBase;
    private final int shellVersion;
    public int connectTimeoutMs = 3000, readTimeoutMs = 8000;

    public WebUpdater(File root, Bundled bundled, String defaultBase, int shellVersion) {
        this.root = root; this.bundled = bundled; this.defaultBase = withSlash(defaultBase); this.shellVersion = shellVersion;
        root.mkdirs();
    }

    // ---------- lokaler Stand ----------

    /** Bestimmt die zu ladende Version und räumt nicht mehr benutzte Versionsordner weg. Beim App-Start aufrufen. */
    public Active active() {
        synchronized (LOCK) {
            String bundledVer = bundledVersion();
            Active a = new Active(bundledVer, null);
            String[] cur = readCurrent();
            if (cur != null && cur[0].length() > 0) {
                File d = new File(root, "v-" + cur[0]);
                boolean sameBundle = cur.length > 1 && cur[1].equals(bundledVer);
                if (sameBundle && new File(d, "manifest.json").isFile()) a = new Active(cur[0], d);
                else new File(root, "current.txt").delete();   // App wurde mit neuer Kopie installiert → die gilt
            }
            File[] ls = root.listFiles();
            if (ls != null) for (File f : ls)
                if (f.isDirectory() && f.getName().startsWith("v-") && (a.dir == null || !f.equals(a.dir))) deleteTree(f);
            return a;
        }
    }

    /** Version, die nach einem Neustart aktiv wäre (ohne aufzuräumen). */
    public String installedVersion() {
        String[] cur = readCurrent();
        String bv = bundledVersion();
        if (cur != null && cur.length > 1 && cur[1].equals(bv) && new File(root, "v-" + cur[0] + "/manifest.json").isFile()) return cur[0];
        return bv;
    }

    /** Datei der aktiven Version öffnen; null, wenn es sie nicht gibt. */
    public InputStream open(Active a, String path) throws IOException {
        if (!safePath(path)) return null;
        if (a.dir != null) {
            File f = new File(a.dir, path);
            return f.isFile() ? new FileInputStream(f) : null;
        }
        return bundled.open(path);
    }

    public String baseUrl() {
        try {
            File f = new File(root, "base.txt");
            if (f.isFile()) { String b = new String(readAll(new FileInputStream(f)), StandardCharsets.UTF_8).trim(); if (b.startsWith("http")) return withSlash(b); }
        } catch (IOException ignored) { }
        return defaultBase;
    }

    /** Andere Update-Adresse merken; null oder "" stellt die Standardadresse wieder her. */
    public void setBaseUrl(String url) throws IOException {
        File f = new File(root, "base.txt");
        if (url == null || url.trim().isEmpty()) { f.delete(); return; }
        if (!url.startsWith("https://") && !url.startsWith("http://")) throw new IOException("keine http(s)-Adresse");
        writeAtomic(f, withSlash(url.trim()).getBytes(StandardCharsets.UTF_8));
    }

    // ---------- Update ----------

    /** Blockierend: prüft online und installiert ggf. die neue Version (aktiv erst nach Neustart/Neuladen). */
    public Result update() {
        synchronized (LOCK) {
            String base = baseUrl();
            try {
                byte[] raw = get(base + "manifest.json?t=" + System.currentTimeMillis(), 1 << 20);
                Map<String, Object> m = manifest(raw);
                Object redirect = m.get("updateBase");
                if (redirect instanceof String && ((String) redirect).startsWith("http") && !withSlash((String) redirect).equals(base)) {
                    base = withSlash((String) redirect);   // Umzug der Web-App: neue Adresse merken und von dort laden
                    setBaseUrl(base);
                    raw = get(base + "manifest.json?t=" + System.currentTimeMillis(), 1 << 20);
                    m = manifest(raw);
                }
                String ver = str(m.get("version"));
                int minShell = m.get("minShell") instanceof Double ? ((Double) m.get("minShell")).intValue() : 1;
                if (minShell > shellVersion)
                    return new Result(Status.REJECTED, ver, "Web-Version braucht App-Hülle " + minShell + " (installiert: " + shellVersion + ")", 0, 0);
                if (ver.equals(installedVersion())) return new Result(Status.UP_TO_DATE, ver, null, 0, 0);
                return install(base, ver, raw, m);
            } catch (IOException e) {
                return new Result(Status.OFFLINE, null, e.getClass().getSimpleName() + ": " + e.getMessage(), 0, 0);
            } catch (RuntimeException e) {
                return new Result(Status.REJECTED, null, e.getMessage(), 0, 0);
            }
        }
    }

    private Result install(String base, String ver, byte[] rawManifest, Map<String, Object> m) throws IOException {
        if (!ver.matches("[A-Za-z0-9._-]{1,64}")) throw new IllegalArgumentException("ungültige Version");
        // Was liegt schon lokal? (Pfad → sha256) aus der installierten Version
        String have = installedVersion();
        File haveDir = have.equals(bundledVersion()) ? null : new File(root, "v-" + have);
        Map<String, String> local = new HashMap<>();
        try {
            byte[] lm = haveDir == null ? readAll(bundled.open("manifest.json")) : readAll(new FileInputStream(new File(haveDir, "manifest.json")));
            for (Object o : (List<?>) manifest(lm).get("files")) { Map<?, ?> f = (Map<?, ?>) o; local.put(str(f.get("path")), str(f.get("sha256"))); }
        } catch (IOException | RuntimeException ignored) { }

        File st = new File(root, ".staging");
        deleteTree(st);
        if (!st.mkdirs()) throw new IOException("kein Schreibzugriff: " + st);
        int dl = 0, re = 0;
        for (Object o : (List<?>) m.get("files")) {
            Map<?, ?> f = (Map<?, ?>) o;
            String path = str(f.get("path")), sha = str(f.get("sha256")).toLowerCase();
            long size = ((Double) f.get("size")).longValue();
            if (!safePath(path)) throw new IllegalArgumentException("unsicherer Pfad: " + path);
            if (!sha.matches("[0-9a-f]{64}")) throw new IllegalArgumentException("ungültiger Hash: " + path);
            File out = new File(st, path);
            out.getParentFile().mkdirs();
            boolean ok = false;
            if (sha.equals(local.get(path))) {   // unverändert → lokal übernehmen (und trotzdem prüfen)
                try (InputStream in = haveDir == null ? bundled.open(path) : new FileInputStream(new File(haveDir, path))) {
                    if (in != null) ok = copyChecked(in, out, sha, size);
                } catch (IOException ignored) { }
                if (ok) re++;
            }
            if (!ok) {
                String url = base + encodePath(path) + "?v=" + sha.substring(0, 12);
                HttpURLConnection c = open(url);
                try (InputStream in = c.getInputStream()) {
                    if (!copyChecked(in, out, sha, size)) { deleteTree(st); throw new IllegalArgumentException("Prüfsumme falsch: " + path + " (manifest.json veraltet?)"); }
                } finally { c.disconnect(); }
                dl++;
            }
        }
        writeAtomic(new File(st, "manifest.json"), rawManifest);
        File dest = new File(root, "v-" + ver);
        deleteTree(dest);
        if (!st.renameTo(dest)) throw new IOException("Umbenennen fehlgeschlagen");
        writeAtomic(new File(root, "current.txt"), (ver + "\n" + bundledVersion() + "\n").getBytes(StandardCharsets.UTF_8));
        return new Result(Status.UPDATED, ver, null, dl, re);
    }

    // ---------- Hilfen ----------

    private String bundledVersion() {
        try { return str(manifest(readAll(bundled.open("manifest.json"))).get("version")); }
        catch (IOException | RuntimeException e) { return "?"; }
    }

    private String[] readCurrent() {
        File f = new File(root, "current.txt");
        if (!f.isFile()) return null;
        try { return new String(readAll(new FileInputStream(f)), StandardCharsets.UTF_8).trim().split("\n"); }
        catch (IOException e) { return null; }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> manifest(byte[] raw) {
        Object o = Json.parse(new String(raw, StandardCharsets.UTF_8));
        if (!(o instanceof Map)) throw new IllegalArgumentException("manifest.json ist kein Objekt");
        Map<String, Object> m = (Map<String, Object>) o;
        if (!"ObstacleRacer".equals(m.get("app"))) throw new IllegalArgumentException("fremdes Manifest");
        if (!(m.get("format") instanceof Double) || ((Double) m.get("format")).intValue() != 1) throw new IllegalArgumentException("unbekanntes Manifest-Format");
        if (!(m.get("files") instanceof List)) throw new IllegalArgumentException("files fehlt");
        str(m.get("version"));
        return m;
    }

    private static String str(Object o) { if (!(o instanceof String)) throw new IllegalArgumentException("Text erwartet"); return (String) o; }

    static boolean safePath(String p) {
        if (p == null || p.isEmpty() || p.startsWith("/") || p.indexOf('\\') >= 0 || p.indexOf(':') >= 0 || p.indexOf('\0') >= 0) return false;
        for (String seg : p.split("/")) if (seg.isEmpty() || seg.equals(".") || seg.equals("..")) return false;
        return true;
    }

    private static String encodePath(String p) throws IOException {
        StringBuilder b = new StringBuilder();
        for (String seg : p.split("/")) { if (b.length() > 0) b.append('/'); b.append(URLEncoder.encode(seg, "UTF-8").replace("+", "%20")); }
        return b.toString();
    }

    private static String withSlash(String u) { return u.endsWith("/") ? u : u + "/"; }

    private HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(connectTimeoutMs); c.setReadTimeout(readTimeoutMs);
        c.setUseCaches(false); c.setRequestProperty("Cache-Control", "no-cache");
        int code = c.getResponseCode();
        if (code != 200) { c.disconnect(); throw new IOException("HTTP " + code + " für " + url); }
        return c;
    }

    private byte[] get(String url, int max) throws IOException {
        HttpURLConnection c = open(url);
        try (InputStream in = c.getInputStream()) {
            byte[] b = readAll(in);
            if (b.length > max) throw new IOException("zu groß");
            return b;
        } finally { c.disconnect(); }
    }

    private static boolean copyChecked(InputStream in, File out, String sha, long size) throws IOException {
        MessageDigest md;
        try { md = MessageDigest.getInstance("SHA-256"); } catch (Exception e) { throw new IOException(e); }
        long n = 0;
        try (OutputStream o = new FileOutputStream(out)) {
            byte[] buf = new byte[65536];
            for (int r; (r = in.read(buf)) > 0; ) { o.write(buf, 0, r); md.update(buf, 0, r); n += r; if (n > size) break; }
        }
        if (n == size && hex(md.digest()).equals(sha)) return true;
        out.delete();
        return false;
    }

    static String hex(byte[] d) { StringBuilder b = new StringBuilder(); for (byte x : d) b.append(String.format("%02x", x & 255)); return b.toString(); }

    static byte[] readAll(InputStream in) throws IOException {
        if (in == null) throw new IOException("fehlt");
        try (InputStream i = in) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int r; (r = i.read(buf)) > 0; ) o.write(buf, 0, r);
            return o.toByteArray();
        }
    }

    private static void writeAtomic(File f, byte[] data) throws IOException {
        File tmp = new File(f.getPath() + ".tmp");
        try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(data); o.getFD().sync(); }
        if (!tmp.renameTo(f)) { f.delete(); if (!tmp.renameTo(f)) throw new IOException("Umbenennen fehlgeschlagen: " + f); }
    }

    static void deleteTree(File f) {
        File[] ls = f.listFiles();
        if (ls != null) for (File c : ls) deleteTree(c);
        f.delete();
    }
}
