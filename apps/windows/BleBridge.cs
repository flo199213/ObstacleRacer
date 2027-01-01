// Allgemeiner Bluetooth-LE-Baustein (GATT) für die Web-App – gleiche Schnittstelle wie Android (Ble.java), ohne Wissen über Geräte.
// Die Web-App (bleshim.js) baut daraus navigator.bluetooth. Antworten gehen als JSON an window.ObstacleBLE({t:…}):
//   found {id,name,rssi,uuids[]} · scanEnd · connected {id,req,services:[{uuid,chars:[{uuid,props}]}]} · disconnected {id}
//   done {req,data?} · value {id,svc,chr,data} · error {req?,msg}; dazu state {v} für bleState().
// Nutzt die WinRT-Schnittstellen von Windows 10/11 (Microsoft.Windows.SDK.Contracts).
using System;
using System.Collections.Generic;
using System.Linq;
using System.Text;
using System.Threading;
using System.Threading.Tasks;
using Windows.Devices.Bluetooth;
using Windows.Devices.Bluetooth.Advertisement;
using Windows.Devices.Bluetooth.GenericAttributeProfile;
using Windows.Devices.Radios;
using Windows.Foundation;
using Windows.Storage.Streams;

namespace ObstacleRacer
{
    sealed class BleBridge : IDisposable
    {
        readonly Action<string> emit;   // schickt JSON an die Seite (der Aufrufer sorgt für den UI-Thread)
        BluetoothLEAdvertisementWatcher watcher;
        System.Threading.Timer scanTimer;
        readonly Dictionary<ulong, Found> seen = new Dictionary<ulong, Found>();
        readonly Dictionary<string, Conn> conns = new Dictionary<string, Conn>();
        readonly object gate = new object();
        public string State { get; private set; } = "1";

        sealed class Found { public string Name; public readonly HashSet<string> Uuids = new HashSet<string>(); }
        sealed class Conn
        {
            public string Id; public BluetoothLEDevice Dev; public GattSession Session; public bool Up;
            public IDisposable Fast; public string Link = "";   // Anforderung schneller Takt (Windows 11), solange sie lebt
            public readonly Dictionary<string, GattCharacteristic> Chars = new Dictionary<string, GattCharacteristic>();
            public readonly Dictionary<string, Windows.Foundation.TypedEventHandler<GattCharacteristic, GattValueChangedEventArgs>> Notifying =
                new Dictionary<string, Windows.Foundation.TypedEventHandler<GattCharacteristic, GattValueChangedEventArgs>>();
            public readonly SemaphoreSlim Lock = new SemaphoreSlim(1, 1);   // GATT-Aufträge nacheinander
        }

        public BleBridge(Action<string> emit) { this.emit = emit; _ = RefreshState(); }

        // ---------- Zustand ----------
        public async Task<string> RefreshState()
        {
            try
            {
                var a = await W(BluetoothAdapter.GetDefaultAsync());
                if (a == null || !a.IsLowEnergySupported) State = "0";
                else { var r = await W(a.GetRadioAsync()); State = r == null || r.State == RadioState.On ? "1" : "off"; }
            }
            catch (Exception) { State = "0"; }
            emit("{\"t\":\"state\",\"v\":" + Json.Quote(State) + "}");
            return State;
        }

        // ---------- Suche ----------
        public async void Scan(string ms)
        {
            try
            {
                await RefreshState();
                if (State == "0") { Err(null, "nicht vorhanden"); emit("{\"t\":\"scanEnd\"}"); return; }
                if (State == "off") { Err(null, "ausgeschaltet"); emit("{\"t\":\"scanEnd\"}"); return; }
                StopScan(false);
                var w = new BluetoothLEAdvertisementWatcher { ScanningMode = BluetoothLEScanningMode.Active };
                w.Received += OnAdvert;
                w.Stopped += (s, e) => { if (ReferenceEquals(s, watcher)) { watcher = null; emit("{\"t\":\"scanEnd\"}"); } if (e.Error != BluetoothError.Success) Err(null, "Suche: " + e.Error); };
                watcher = w; w.Start();
                int dur = 15000; if (int.TryParse(ms, out var d)) dur = Math.Max(1000, Math.Min(60000, d));
                scanTimer?.Dispose(); scanTimer = new System.Threading.Timer(_ => { if (ReferenceEquals(watcher, w)) StopScan(true); }, null, dur, Timeout.Infinite);
            }
            catch (Exception ex) { Err(null, "Suche: " + ex.Message); emit("{\"t\":\"scanEnd\"}"); }
        }

        public void StopScan() => StopScan(true);
        void StopScan(bool report)
        {
            var w = watcher; if (w == null) return;
            watcher = null;
            try { w.Stop(); } catch (Exception) { }
            if (report) emit("{\"t\":\"scanEnd\"}");
        }

        void OnAdvert(BluetoothLEAdvertisementWatcher s, BluetoothLEAdvertisementReceivedEventArgs a)
        {
            // Windows meldet Werbung und Scan-Antwort getrennt: Name und Dienste je Adresse zusammenführen
            Found f;
            lock (gate)
            {
                if (!seen.TryGetValue(a.BluetoothAddress, out f)) seen[a.BluetoothAddress] = f = new Found();
                if (!string.IsNullOrEmpty(a.Advertisement.LocalName)) f.Name = a.Advertisement.LocalName;
                foreach (var u in a.Advertisement.ServiceUuids) f.Uuids.Add(u.ToString().ToLowerInvariant());
            }
            var sb = new StringBuilder("[");
            lock (gate) foreach (var u in f.Uuids) { if (sb.Length > 1) sb.Append(','); sb.Append(Json.Quote(u)); }
            sb.Append(']');
            emit("{\"t\":\"found\",\"id\":" + Json.Quote(Addr(a.BluetoothAddress)) + ",\"name\":" + Json.Quote(f.Name) + ",\"rssi\":" + a.RawSignalStrengthInDBm + ",\"uuids\":" + sb + "}");
        }

        // ---------- Verbindung ----------
        public async void Connect(string id, string req)
        {
            Conn c;
            lock (gate) conns.TryGetValue(id, out c);
            if (c != null && c.Up) { await ReportServices(c, req); return; }
            try
            {
                if (!TryAddr(id, out ulong addr)) { Err(req, "unbekanntes Gerät"); return; }
                var dev = await W(BluetoothLEDevice.FromBluetoothAddressAsync(addr));
                if (dev == null) { Err(req, "Gerät nicht erreichbar"); return; }
                c = new Conn { Id = id, Dev = dev };
                lock (gate) { if (conns.TryGetValue(id, out var old)) Close(old, false); conns[id] = c; }
                try { c.Session = await W(GattSession.FromDeviceIdAsync(dev.BluetoothDeviceId)); c.Session.MaintainConnection = true; } catch (Exception) { }   // Verbindung halten
                RequestFast(c);
                dev.ConnectionStatusChanged += (d, o) => { if (d.ConnectionStatus == BluetoothConnectionStatus.Disconnected && c.Up) Lost(c); };
                var sr = await W(dev.GetGattServicesAsync(BluetoothCacheMode.Uncached));
                if (sr.Status != GattCommunicationStatus.Success) { Close(c, false); Err(req, "Dienste nicht lesbar (" + sr.Status + ")"); return; }
                foreach (var sv in sr.Services)
                {
                    var cr = await W(sv.GetCharacteristicsAsync(BluetoothCacheMode.Uncached));
                    if (cr.Status != GattCommunicationStatus.Success) continue;
                    foreach (var ch in cr.Characteristics) c.Chars[Key(sv.Uuid.ToString(), ch.Uuid.ToString())] = ch;
                }
                c.Up = true;
                await ReportServices(c, req);
            }
            catch (Exception ex) { if (c != null) Close(c, false); Err(req, "Verbindung: " + ex.Message); }
        }

        Task ReportServices(Conn c, string req)
        {
            var bySvc = new Dictionary<string, List<GattCharacteristic>>();
            foreach (var ch in c.Chars.Values)
            {
                string s = ch.Service.Uuid.ToString().ToLowerInvariant();
                if (!bySvc.TryGetValue(s, out var l)) bySvc[s] = l = new List<GattCharacteristic>();
                l.Add(ch);
            }
            var sb = new StringBuilder("[");
            foreach (var kv in bySvc)
            {
                if (sb.Length > 1) sb.Append(',');
                sb.Append("{\"uuid\":").Append(Json.Quote(kv.Key)).Append(",\"chars\":[");
                sb.Append(string.Join(",", kv.Value.Select(ch => "{\"uuid\":" + Json.Quote(ch.Uuid.ToString().ToLowerInvariant()) + ",\"props\":" + (int)ch.CharacteristicProperties + "}")));
                sb.Append("]}");
            }
            sb.Append(']');
            emit("{\"t\":\"connected\",\"id\":" + Json.Quote(c.Id) + ",\"req\":" + Json.Quote(req) + ",\"link\":" + Json.Quote(c.Link) + ",\"services\":" + sb + "}");
            return Task.CompletedTask;
        }

        public void Disconnect(string id) { Conn c; lock (gate) conns.TryGetValue(id, out c); if (c != null) Lost(c); }

        void Lost(Conn c) { bool was = c.Up; Close(c, true); if (was) emit("{\"t\":\"disconnected\",\"id\":" + Json.Quote(c.Id) + "}"); }

        void Close(Conn c, bool remove)
        {
            c.Up = false;
            foreach (var kv in c.Notifying) try { if (c.Chars.TryGetValue(kv.Key, out var ch)) ch.ValueChanged -= kv.Value; } catch (Exception) { }
            c.Notifying.Clear();
            try { c.Fast?.Dispose(); } catch (Exception) { }
            try { c.Session?.Dispose(); } catch (Exception) { }
            try { c.Dev?.Dispose(); } catch (Exception) { }
            if (remove) lock (gate) if (conns.TryGetValue(c.Id, out var cur) && ReferenceEquals(cur, c)) conns.Remove(c.Id);
        }

        // Windows wählt für BLE-Geräte gern einen Takt von ~60 ms: Das Lenkrad kommt dann nur 17× pro Sekunde an (Aufzeichnung vom
        // 01.01.2027). Ab Windows 11 (22H2) lässt sich ein schneller Takt anfordern; ältere Windows ignorieren das einfach.
        static void RequestFast(Conn c)
        {
            try
            {
                if (!Windows.Foundation.Metadata.ApiInformation.IsMethodPresent("Windows.Devices.Bluetooth.BluetoothLEDevice", "RequestPreferredConnectionParameters")) { c.Link = "n/a"; return; }
                RequestFast2(c);
            }
            catch (Exception ex) { c.Link = "Fehler: " + ex.Message; }
        }
        [System.Runtime.CompilerServices.MethodImpl(System.Runtime.CompilerServices.MethodImplOptions.NoInlining)]
        static void RequestFast2(Conn c)
        {
            var r = c.Dev.RequestPreferredConnectionParameters(BluetoothLEPreferredConnectionParameters.ThroughputOptimized);
            c.Fast = r; c.Link = "schnell:" + r.Status;
        }

        // ---------- GATT-Aufträge ----------
        async Task Run(string id, string req, Func<Conn, Task<string>> op)   // op liefert Base64-Daten oder null; Fehler als Ausnahme
        {
            Conn c; lock (gate) conns.TryGetValue(id, out c);
            if (c == null || !c.Up) { Err(req, "nicht verbunden"); return; }
            if (!await c.Lock.WaitAsync(8000)) { Err(req, "Zeitüberschreitung"); return; }
            try
            {
                var t = op(c);
                if (await Task.WhenAny(t, Task.Delay(8000)) != t) { Err(req, "Zeitüberschreitung"); return; }
                string data = await t;
                emit("{\"t\":\"done\",\"req\":" + Json.Quote(req) + (data != null ? ",\"data\":" + Json.Quote(data) : "") + "}");
            }
            catch (Exception ex) { Err(req, ex.Message); }
            finally { c.Lock.Release(); }
        }

        GattCharacteristic Char(Conn c, string svc, string chr)
        {
            if (!c.Chars.TryGetValue(Key(svc, chr), out var ch)) throw new Exception("Merkmal fehlt");
            return ch;
        }

        public async void Read(string id, string svc, string chr, string req) => await Run(id, req, async c =>
        {
            var r = await W(Char(c, svc, chr).ReadValueAsync(BluetoothCacheMode.Uncached));
            if (r.Status != GattCommunicationStatus.Success) throw new Exception("Lesen: " + r.Status);
            return Convert.ToBase64String(FromBuffer(r.Value));
        });

        public async void Write(string id, string svc, string chr, string b64, bool withResponse, string req) => await Run(id, req, async c =>
        {
            var r = await W(Char(c, svc, chr).WriteValueWithResultAsync(ToBuffer(Convert.FromBase64String(b64 ?? "")),
                withResponse ? GattWriteOption.WriteWithResponse : GattWriteOption.WriteWithoutResponse));
            if (r.Status != GattCommunicationStatus.Success) throw new Exception("Schreiben: " + r.Status);
            return null;
        });

        public async void Notify(string id, string svc, string chr, bool on, string req) => await Run(id, req, async c =>
        {
            var ch = Char(c, svc, chr); string k = Key(svc, chr);
            var props = ch.CharacteristicProperties;
            var v = !on ? GattClientCharacteristicConfigurationDescriptorValue.None
                : props.HasFlag(GattCharacteristicProperties.Notify) ? GattClientCharacteristicConfigurationDescriptorValue.Notify
                : GattClientCharacteristicConfigurationDescriptorValue.Indicate;
            var r = await W(ch.WriteClientCharacteristicConfigurationDescriptorWithResultAsync(v));
            if (r.Status != GattCommunicationStatus.Success) throw new Exception("Benachrichtigung: " + r.Status);
            if (on && !c.Notifying.ContainsKey(k)) { Windows.Foundation.TypedEventHandler<GattCharacteristic, GattValueChangedEventArgs> h = (x, e) => OnValue(c.Id, x, e); c.Notifying[k] = h; ch.ValueChanged += h; }
            if (!on && c.Notifying.TryGetValue(k, out var old)) { ch.ValueChanged -= old; c.Notifying.Remove(k); }
            return null;
        });

        void OnValue(string id, GattCharacteristic ch, GattValueChangedEventArgs a)
        {
            emit("{\"t\":\"value\",\"id\":" + Json.Quote(id) + ",\"svc\":" + Json.Quote(ch.Service.Uuid.ToString().ToLowerInvariant()) +
                ",\"chr\":" + Json.Quote(ch.Uuid.ToString().ToLowerInvariant()) + ",\"data\":" + Json.Quote(Convert.ToBase64String(FromBuffer(a.CharacteristicValue))) + "}");
        }

        public void Dispose()
        {
            StopScan(false);
            List<Conn> all; lock (gate) all = conns.Values.ToList();
            foreach (var c in all) Close(c, true);
        }

        // ---------- Hilfen ----------
        // Ohne System.Runtime.WindowsRuntime (dessen passende Version .NET Framework 4.8 nicht mitbringt): eigenes Warten und eigene Puffer
        static Task<T> W<T>(IAsyncOperation<T> op)
        {
            var tcs = new TaskCompletionSource<T>(TaskCreationOptions.RunContinuationsAsynchronously);
            op.Completed = (o, st) =>
            {
                try
                {
                    if (st == AsyncStatus.Completed) tcs.TrySetResult(o.GetResults());
                    else if (st == AsyncStatus.Error) tcs.TrySetException(o.ErrorCode ?? new Exception("WinRT-Fehler"));
                    else tcs.TrySetCanceled();
                }
                catch (Exception ex) { tcs.TrySetException(ex); }
            };
            return tcs.Task;
        }
        static IBuffer ToBuffer(byte[] b) { var w = new DataWriter(); w.WriteBytes(b); return w.DetachBuffer(); }
        static byte[] FromBuffer(IBuffer buf) { if (buf == null) return new byte[0]; var a = new byte[buf.Length]; using (var r = DataReader.FromBuffer(buf)) r.ReadBytes(a); return a; }
        void Err(string req, string msg) => emit("{\"t\":\"error\",\"req\":" + Json.Quote(req) + ",\"msg\":" + Json.Quote(msg) + "}");
        static string Key(string svc, string chr) => svc.ToLowerInvariant() + "|" + chr.ToLowerInvariant();
        static string Addr(ulong a) => string.Join(":", Enumerable.Range(0, 6).Select(i => ((a >> (8 * (5 - i))) & 0xff).ToString("X2")));
        static bool TryAddr(string s, out ulong a)
        {
            a = 0; var p = (s ?? "").Split(':'); if (p.Length != 6) return false;
            foreach (var x in p) { if (!byte.TryParse(x, System.Globalization.NumberStyles.HexNumber, null, out var b)) return false; a = (a << 8) | b; }
            return true;
        }
    }
}
