package io.github.flo199213.obstacleracer.shell;

import android.Manifest;
import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.ParcelUuid;
import android.util.Base64;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Allgemeiner Bluetooth-LE-Baustein (GATT) für die Web-App – ohne Wissen über das Lenkrad oder andere Geräte.
 * Die Web-App baut daraus navigator.bluetooth nach. Alle Antworten kommen als Ereignis
 * window.ObstacleBLE({t:…, …}) zurück:
 *   found {id,name,rssi,uuids[]} · scanEnd · connected {id,req,services:[{uuid,chars:[{uuid,props}]}]} · disconnected {id}
 *   done {req,data?} (Lesen liefert data als Base64) · value {id,svc,chr,data} (Benachrichtigung) · error {req?,msg}
 * GATT-Aufträge je Gerät laufen nacheinander (Android kann nur einen gleichzeitig).
 */
@SuppressLint("MissingPermission")
final class Ble {
    interface Emitter { void emit(String json); }
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final long OP_TIMEOUT_MS = 8000;

    private final ShellActivity act;
    private final Emitter out;
    private final Map<String, BluetoothDevice> seen = new HashMap<>();
    private final Map<String, Conn> conns = new HashMap<>();
    private ScanCallback scanCb;
    private String pendingScanMs;   // Suche wartet auf die Berechtigung

    Ble(ShellActivity act, Emitter out) { this.act = act; this.out = out; }

    private BluetoothAdapter adapter() {
        BluetoothManager m = (BluetoothManager) act.getSystemService(Context.BLUETOOTH_SERVICE);
        return m == null ? null : m.getAdapter();
    }

    static String[] permissions() {
        if (Build.VERSION.SDK_INT >= 31) return new String[]{Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT};
        return new String[]{Manifest.permission.ACCESS_FINE_LOCATION};
    }
    private boolean granted() {
        for (String p : permissions()) if (act.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    /** "1" = Bluetooth LE vorhanden und eingeschaltet, "off" = ausgeschaltet, "0" = nicht vorhanden */
    String state() {
        if (!act.getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) return "0";
        BluetoothAdapter a = adapter();
        return a == null ? "0" : a.isEnabled() ? "1" : "off";
    }

    // ---------- Suche ----------
    void scan(String ms) {
        if (!granted()) { pendingScanMs = ms; act.requestPermissions(permissions(), ShellActivity.REQ_BLE); return; }
        BluetoothAdapter a = adapter();
        if (a == null) { err(null, "nicht vorhanden"); return; }
        if (!a.isEnabled()) { err(null, "ausgeschaltet"); return; }
        BluetoothLeScanner sc = a.getBluetoothLeScanner();
        if (sc == null) { err(null, "ausgeschaltet"); return; }
        stopScan();
        scanCb = new ScanCallback() {
            @Override public void onScanResult(int type, ScanResult r) { report(r); }
            @Override public void onBatchScanResults(List<ScanResult> rs) { for (ScanResult r : rs) report(r); }
            @Override public void onScanFailed(int code) { err(null, "Suche fehlgeschlagen (" + code + ")"); scanCb = null; out.emit("{\"t\":\"scanEnd\"}"); }
        };
        try { sc.startScan(null, new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanCb); }
        catch (Exception e) { err(null, "Suche: " + e.getMessage()); scanCb = null; return; }
        long dur = 15000; try { dur = Math.max(1000, Math.min(60000, Long.parseLong(ms))); } catch (Exception ignored) { }
        final ScanCallback mine = scanCb;
        act.ui.postDelayed(() -> { if (scanCb == mine) stopScan(); }, dur);
    }

    void permissionResult(boolean ok) {
        String ms = pendingScanMs; pendingScanMs = null;
        if (ms == null) return;
        if (ok) scan(ms); else { err(null, "keine Berechtigung"); out.emit("{\"t\":\"scanEnd\"}"); }
    }

    void stopScan() {
        if (scanCb == null) return;
        try { BluetoothAdapter a = adapter(); if (a != null && a.getBluetoothLeScanner() != null) a.getBluetoothLeScanner().stopScan(scanCb); } catch (Exception ignored) { }
        scanCb = null;
        out.emit("{\"t\":\"scanEnd\"}");
    }

    private void report(ScanResult r) {
        BluetoothDevice d = r.getDevice(); String id = d.getAddress(); seen.put(id, d);
        ScanRecord rec = r.getScanRecord();
        String name = rec != null && rec.getDeviceName() != null ? rec.getDeviceName() : d.getName();
        StringBuilder u = new StringBuilder("[");
        if (rec != null && rec.getServiceUuids() != null) for (ParcelUuid p : rec.getServiceUuids()) { if (u.length() > 1) u.append(','); u.append(Json.quote(p.toString())); }
        u.append(']');
        out.emit("{\"t\":\"found\",\"id\":" + Json.quote(id) + ",\"name\":" + Json.quote(name) + ",\"rssi\":" + r.getRssi() + ",\"uuids\":" + u + "}");
    }

    // ---------- Verbindung ----------
    private final class Conn extends BluetoothGattCallback {
        final String id; BluetoothGatt g; String connReq;
        final ArrayDeque<Op> q = new ArrayDeque<>(); Op cur;
        Conn(String id) { this.id = id; }

        @Override public void onConnectionStateChange(BluetoothGatt gatt, int status, int state) {
            act.ui.post(() -> {
                if (state == BluetoothProfile.STATE_CONNECTED) { if (!gatt.discoverServices()) fail("Dienste nicht lesbar"); }
                else if (state == BluetoothProfile.STATE_DISCONNECTED) fail("getrennt (" + status + ")");
            });
        }
        @Override public void onServicesDiscovered(BluetoothGatt gatt, int status) {
            act.ui.post(() -> {
                if (status != BluetoothGatt.GATT_SUCCESS) { fail("Dienste nicht lesbar (" + status + ")"); return; }
                if (Build.VERSION.SDK_INT >= 21) try { gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH); } catch (Exception ignored) { }
                StringBuilder s = new StringBuilder("[");
                for (BluetoothGattService sv : gatt.getServices()) {
                    if (s.length() > 1) s.append(',');
                    s.append("{\"uuid\":").append(Json.quote(sv.getUuid().toString())).append(",\"chars\":[");
                    boolean first = true;
                    for (BluetoothGattCharacteristic c : sv.getCharacteristics()) {
                        if (!first) s.append(','); first = false;
                        s.append("{\"uuid\":").append(Json.quote(c.getUuid().toString())).append(",\"props\":").append(c.getProperties()).append('}');
                    }
                    s.append("]}");
                }
                s.append(']');
                String r = connReq; connReq = null;
                out.emit("{\"t\":\"connected\",\"id\":" + Json.quote(id) + ",\"req\":" + Json.quote(r) + ",\"services\":" + s + "}");
            });
        }
        // Android 13+ liefert Werte direkt; ältere Versionen über getValue()
        @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] v, int st) { act.ui.post(() -> finish(st, v)); }
        @SuppressWarnings("deprecation")
        @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, int st) { if (Build.VERSION.SDK_INT < 33) { byte[] v = c.getValue(); act.ui.post(() -> finish(st, v)); } }
        @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int st) { act.ui.post(() -> finish(st, null)); }
        @Override public void onDescriptorWrite(BluetoothGatt g, BluetoothGattDescriptor d, int st) { act.ui.post(() -> finish(st, null)); }
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] v) { value(c, v); }
        @SuppressWarnings("deprecation")
        @Override public void onCharacteristicChanged(BluetoothGatt g, BluetoothGattCharacteristic c) { if (Build.VERSION.SDK_INT < 33) value(c, c.getValue()); }

        private void value(BluetoothGattCharacteristic c, byte[] v) {
            final String js = "{\"t\":\"value\",\"id\":" + Json.quote(id) + ",\"svc\":" + Json.quote(c.getService().getUuid().toString())
                + ",\"chr\":" + Json.quote(c.getUuid().toString()) + ",\"data\":" + Json.quote(b64(v)) + "}";
            out.emit(js);
        }
        private void finish(int st, byte[] v) {
            Op o = cur; if (o == null) return; cur = null; act.ui.removeCallbacks(o.timeout);
            if (st == BluetoothGatt.GATT_SUCCESS) out.emit("{\"t\":\"done\",\"req\":" + Json.quote(o.req) + (v != null ? ",\"data\":" + Json.quote(b64(v)) : "") + "}");
            else err(o.req, "GATT-Fehler " + st);
            next();
        }
        void run(Op o) { q.add(o); if (cur == null) next(); }
        void next() {
            while (cur == null && !q.isEmpty()) {
                Op o = q.poll(); cur = o;
                act.ui.postDelayed(o.timeout, OP_TIMEOUT_MS);
                String e; try { e = o.start.start(); } catch (Exception ex) { e = ex.getMessage() == null ? ex.toString() : ex.getMessage(); }
                if (e != null) { act.ui.removeCallbacks(o.timeout); cur = null; err(o.req, e); }
                else if (o.instant) { act.ui.removeCallbacks(o.timeout); cur = null; out.emit("{\"t\":\"done\",\"req\":" + Json.quote(o.req) + "}"); }
            }
        }
        void fail(String why) {
            if (connReq != null) { err(connReq, why); connReq = null; }
            if (cur != null) { act.ui.removeCallbacks(cur.timeout); err(cur.req, why); cur = null; }
            for (Op o : q) err(o.req, why); q.clear();
            try { if (g != null) g.close(); } catch (Exception ignored) { }
            g = null; conns.remove(id);
            out.emit("{\"t\":\"disconnected\",\"id\":" + Json.quote(id) + "}");
        }
    }
    private interface Start { String start() throws Exception; }   // null = gestartet, sonst Fehlertext
    private final class Op {
        final String req; final Start start; boolean instant; Runnable timeout;
        Op(Conn c, String req, Start s) { this.req = req; this.start = s; timeout = () -> { if (c.cur == this) { c.cur = null; err(req, "Zeitüberschreitung"); c.next(); } }; }
    }

    void connect(String id, String req) {
        if (!granted()) { err(req, "keine Berechtigung"); return; }
        BluetoothAdapter a = adapter(); if (a == null || !a.isEnabled()) { err(req, "ausgeschaltet"); return; }
        Conn c = conns.get(id);
        if (c != null && c.g != null && c.connReq == null) { c.g.discoverServices(); c.connReq = req; return; }   // schon verbunden: Dienste neu melden
        BluetoothDevice d = seen.get(id);
        if (d == null) try { d = a.getRemoteDevice(id); } catch (Exception e) { err(req, "unbekanntes Gerät"); return; }
        c = new Conn(id); c.connReq = req; conns.put(id, c);
        c.g = Build.VERSION.SDK_INT >= 23 ? d.connectGatt(act, false, c, BluetoothDevice.TRANSPORT_LE) : d.connectGatt(act, false, c);
        if (c.g == null) { conns.remove(id); err(req, "Verbindung fehlgeschlagen"); }
    }

    void disconnect(String id) { Conn c = conns.get(id); if (c != null && c.g != null) { try { c.g.disconnect(); } catch (Exception ignored) { } act.ui.postDelayed(() -> { if (conns.get(id) == c) c.fail("getrennt"); }, 1500); } }

    private BluetoothGattCharacteristic chr(Conn c, String svc, String chr) {
        if (c == null || c.g == null) return null;
        BluetoothGattService s = c.g.getService(UUID.fromString(svc));
        return s == null ? null : s.getCharacteristic(UUID.fromString(chr));
    }

    void read(String id, String svc, String ch, String req) {
        Conn c = conns.get(id); if (c == null) { err(req, "nicht verbunden"); return; }
        c.run(new Op(c, req, () -> { BluetoothGattCharacteristic x = chr(c, svc, ch); if (x == null) return "Merkmal fehlt"; return c.g.readCharacteristic(x) ? null : "Lesen abgelehnt"; }));
    }

    @SuppressWarnings("deprecation")
    void write(String id, String svc, String ch, String b64, boolean withResponse, String req) {
        Conn c = conns.get(id); if (c == null) { err(req, "nicht verbunden"); return; }
        byte[] v = Base64.decode(b64, Base64.DEFAULT);
        int type = withResponse ? BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT : BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE;
        c.run(new Op(c, req, () -> {
            BluetoothGattCharacteristic x = chr(c, svc, ch); if (x == null) return "Merkmal fehlt";
            if (Build.VERSION.SDK_INT >= 33) return c.g.writeCharacteristic(x, v, type) == BluetoothGatt.GATT_SUCCESS ? null : "Schreiben abgelehnt";
            x.setWriteType(type); x.setValue(v); return c.g.writeCharacteristic(x) ? null : "Schreiben abgelehnt";
        }));
    }

    @SuppressWarnings("deprecation")
    void notify(String id, String svc, String ch, boolean on, String req) {
        Conn c = conns.get(id); if (c == null) { err(req, "nicht verbunden"); return; }
        final Op[] self = new Op[1];
        self[0] = new Op(c, req, () -> {
            BluetoothGattCharacteristic x = chr(c, svc, ch); if (x == null) return "Merkmal fehlt";
            if (!c.g.setCharacteristicNotification(x, on)) return "Benachrichtigung abgelehnt";
            BluetoothGattDescriptor d = x.getDescriptor(CCCD);
            if (d == null) { self[0].instant = true; return null; }   // ohne CCCD kommt kein Rückruf: sofort fertig
            byte[] v = !on ? BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                : (x.getProperties() & BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0 ? BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE : BluetoothGattDescriptor.ENABLE_INDICATION_VALUE;
            if (Build.VERSION.SDK_INT >= 33) return c.g.writeDescriptor(d, v) == BluetoothGatt.GATT_SUCCESS ? null : "Benachrichtigung abgelehnt";
            d.setValue(v); return c.g.writeDescriptor(d) ? null : "Benachrichtigung abgelehnt";
        });
        c.run(self[0]);
    }

    void closeAll() { stopScan(); for (Conn c : new ArrayList<>(conns.values())) { try { c.g.close(); } catch (Exception ignored) { } } conns.clear(); }

    private void err(String req, String msg) { out.emit("{\"t\":\"error\",\"req\":" + Json.quote(req) + ",\"msg\":" + Json.quote(msg) + "}"); }
    private static String b64(byte[] v) { return v == null ? "" : Base64.encodeToString(v, Base64.NO_WRAP); }
}
