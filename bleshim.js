// Web Bluetooth für App-Hüllen ohne navigator.bluetooth (Android-WebView).
// Die Hülle (Shell ≥ 3) bietet nur einen allgemeinen GATT-Baustein: ObstacleShell.ble*(…) → Antworten über window.ObstacleBLE({t,…}).
// Hier entsteht daraus die Teilmenge von navigator.bluetooth, die die App nutzt: requestDevice (mit eigener Geräteauswahl),
// gatt.connect/disconnect, getPrimaryService, getCharacteristic, readValue, writeValue(With|Without)Response,
// start/stopNotifications, Ereignisse characteristicvaluechanged und gattserverdisconnected.
(function () {
  'use strict';
  var S = window.ObstacleShell;
  // Die Hülle hat den Baustein: dann immer ihn nutzen – auch wenn die WebView ein navigator.bluetooth mitbringt,
  // das dort nicht funktioniert (WebView2 unter Windows hat keine Geräteauswahl).
  if (!S || typeof S.bleScan !== 'function') return;

  var reqN = 0, pend = {}, devs = {}, scanL = null;
  var full = function (u) { u = String(u).toLowerCase(); return /^[0-9a-f]{4}$/.test(u) ? '0000' + u + '-0000-1000-8000-00805f9b34fb' : u; };
  var b64 = function (buf) { var b = new Uint8Array(buf.buffer ? buf.buffer.slice(buf.byteOffset, buf.byteOffset + buf.byteLength) : buf), s = ''; for (var i = 0; i < b.length; i++) s += String.fromCharCode(b[i]); return btoa(s); };
  var unb64 = function (s) { var r = atob(s || ''), b = new Uint8Array(r.length); for (var i = 0; i < r.length; i++) b[i] = r.charCodeAt(i); return new DataView(b.buffer); };
  var err = function (name, msg) { var e = new Error(msg); e.name = name; return e; };
  function call(fn) { var args = [].slice.call(arguments, 1); return new Promise(function (res, rej) { var id = 'r' + (++reqN); pend[id] = { res: res, rej: rej }; S[fn].apply(S, args.concat([id])); }); }

  function Evt() { this._l = {}; }
  Evt.prototype.addEventListener = function (t, f) { (this._l[t] = this._l[t] || []).push(f); };
  Evt.prototype.removeEventListener = function (t, f) { var a = this._l[t] || []; var i = a.indexOf(f); if (i >= 0) a.splice(i, 1); };
  Evt.prototype._fire = function (t, ev) { ev.target = ev.currentTarget = this; ev.type = t; var h = this['on' + t]; if (h) try { h.call(this, ev); } catch (e) { console.error(e); } (this._l[t] || []).slice().forEach(function (f) { try { f.call(this, ev); } catch (e) { console.error(e); } }, this); };

  function Chr(dev, svc, c) {
    Evt.call(this); this.service = svc; this.uuid = c.uuid; this.value = null; var p = c.props;
    this.properties = { broadcast: !!(p & 1), read: !!(p & 2), writeWithoutResponse: !!(p & 4), write: !!(p & 8), notify: !!(p & 16), indicate: !!(p & 32) };
    this._d = dev;
  }
  Chr.prototype = Object.create(Evt.prototype);
  Chr.prototype.readValue = function () { var me = this; return call('bleRead', me._d.id, me.service.uuid, me.uuid).then(function (d) { me.value = unb64(d); return me.value; }); };
  Chr.prototype._w = function (v, resp) { return call('bleWrite', this._d.id, this.service.uuid, this.uuid, b64(v), resp).then(function () {}); };
  Chr.prototype.writeValue = function (v) { return this._w(v, !this.properties.writeWithoutResponse || this.properties.write); };
  Chr.prototype.writeValueWithResponse = function (v) { return this._w(v, true); };
  Chr.prototype.writeValueWithoutResponse = function (v) { return this._w(v, false); };
  Chr.prototype.startNotifications = function () { var me = this; return call('bleNotify', me._d.id, me.service.uuid, me.uuid, true).then(function () { return me; }); };
  Chr.prototype.stopNotifications = function () { var me = this; return call('bleNotify', me._d.id, me.service.uuid, me.uuid, false).then(function () { return me; }); };

  function Svc(dev, s) { this.device = dev; this.uuid = s.uuid; this.isPrimary = true; var me = this; this._c = s.chars.map(function (c) { return new Chr(dev, me, c); }); }
  Svc.prototype.getCharacteristic = function (u) { u = full(u); for (var i = 0; i < this._c.length; i++) if (this._c[i].uuid === u) return Promise.resolve(this._c[i]); return Promise.reject(err('NotFoundError', 'Merkmal ' + u + ' fehlt')); };
  Svc.prototype.getCharacteristics = function (u) { var a = u ? this._c.filter(function (c) { return c.uuid === full(u); }) : this._c.slice(); return a.length ? Promise.resolve(a) : Promise.reject(err('NotFoundError', 'keine Merkmale')); };

  function Dev(id, name) {
    Evt.call(this); this.id = id; this.name = name || ''; var me = this;
    this.gatt = {
      device: me, connected: false, _s: [],
      connect: function () { var g = this; return call('bleConnect', me.id).then(function (svcs) { g._s = svcs.map(function (s) { return new Svc(me, s); }); g.connected = true; return g; }); },
      disconnect: function () { S.bleDisconnect(me.id); },
      getPrimaryService: function (u) { u = full(u); for (var i = 0; i < this._s.length; i++) if (this._s[i].uuid === u) return Promise.resolve(this._s[i]); return Promise.reject(err('NotFoundError', 'Dienst ' + u + ' fehlt')); },
      getPrimaryServices: function () { return Promise.resolve(this._s.slice()); }
    };
  }
  Dev.prototype = Object.create(Evt.prototype);

  window.ObstacleBLE = function (m) {
    var p = m.req && pend[m.req];
    if (m.t === 'found') { if (scanL) scanL(m); }
    else if (m.t === 'scanEnd') { if (scanL) scanL(m); }
    else if (m.t === 'connected') { if (m.link != null && devs[m.id]) devs[m.id]._link = m.link; if (p) { delete pend[m.req]; p.res(m.services.map(function (s) { return { uuid: full(s.uuid), chars: s.chars.map(function (c) { return { uuid: full(c.uuid), props: c.props }; }) }; })); } }
    else if (m.t === 'done') { if (p) { delete pend[m.req]; p.res(m.data); } }
    else if (m.t === 'error') { if (p) { delete pend[m.req]; p.rej(err('NetworkError', 'Bluetooth: ' + m.msg)); } else if (scanL) scanL(m); }
    else if (m.t === 'value') {
      var d = devs[m.id]; if (!d) return;
      d.gatt._s.forEach(function (s) { if (s.uuid !== full(m.svc)) return; s._c.forEach(function (c) { if (c.uuid === full(m.chr)) { c.value = unb64(m.data); c._fire('characteristicvaluechanged', {}); } }); });
    }
    else if (m.t === 'disconnected') { var dv = devs[m.id]; if (dv && dv.gatt.connected) { dv.gatt.connected = false; dv._fire('gattserverdisconnected', {}); } }
  };

  function matches(f, m) {
    if (!f || !f.length) return true;
    return f.some(function (x) {
      if (x.name && m.name !== x.name) return false;
      if (x.namePrefix && (m.name || '').indexOf(x.namePrefix) !== 0) return false;
      if (x.services && !x.services.every(function (u) { return (m.uuids || []).map(full).indexOf(full(u)) >= 0; })) return false;
      return !!(x.name || x.namePrefix || x.services);
    });
  }

  // Geräteauswahl: einfache Liste, mit TV-Cursor, Touch oder Maus bedienbar
  function chooser(opts) {
    return new Promise(function (res, rej) {
      var st = S.bleState ? S.bleState() : '1';
      if (st === '0') { rej(err('NotFoundError', 'Dieses Gerät hat kein Bluetooth LE.')); return; }
      if (st === 'off') { rej(err('NotFoundError', 'Bluetooth ist ausgeschaltet – bitte in den Einstellungen einschalten.')); return; }
      var seen = {}, all = {}, nAll = 0, showAll = false, box = document.createElement('div'), done = false;
      box.style.cssText = 'position:fixed;top:0;right:0;bottom:0;left:0;z-index:10000;background:rgba(0,0,0,.6);display:flex;align-items:center;justify-content:center;font:600 16px system-ui,sans-serif';
      box.innerHTML = '<div style="background:#222;color:#fff;border:3px solid #ffd23f;border-radius:14px;padding:16px 18px;min-width:420px;min-width:min(420px,86vw);max-width:92vw">' +
        '<div style="font-size:20px;margin-bottom:8px">Lenkrad verbinden</div><div data-s style="opacity:.8;margin-bottom:10px">Suche läuft … Lenkrad einschalten.</div>' +
        '<div data-l style="display:flex;flex-direction:column;gap:8px;max-height:50vh;overflow:auto"></div>' +
        '<div data-h style="display:none;margin-top:10px;padding:8px 10px;border-radius:10px;background:#333;font-weight:400;font-size:14px;line-height:1.4"></div>' +
        '<div style="display:flex;gap:8px;justify-content:flex-end;flex-wrap:wrap;margin-top:12px"><button data-a style="font:inherit;padding:8px 14px;border-radius:10px;display:none">Alle Geräte zeigen</button><button data-r style="font:inherit;padding:8px 14px;border-radius:10px">Neu suchen</button><button data-x style="font:inherit;padding:8px 14px;border-radius:10px">Abbrechen</button></div></div>';
      var list = box.querySelector('[data-l]'), stat = box.querySelector('[data-s]'), help = box.querySelector('[data-h]'), btnAll = box.querySelector('[data-a]');
      function hint(html) { help.style.display = html ? 'block' : 'none'; help.innerHTML = html || ''; }
      // Nichts gefunden: Ursache eingrenzen. Gar keine Geräte = die Suche selbst liefert nichts (Android bis 11: Standort aus);
      // andere Geräte ja, Lenkrad nein = Lenkrad sendet nicht (meist noch mit Handy/PC verbunden) oder meldet sich anders.
      function diagnose() {
        if (list.children.length) { stat.textContent = 'Gerät antippen zum Verbinden.'; hint(''); return; }
        if (!nAll) {
          stat.textContent = 'Die Suche findet gar keine Bluetooth-Geräte.';
          hint('<b>Standort einschalten:</b> Android (bis Version 11, z. B. viele Beamer und TVs) liefert bei ausgeschaltetem Standort keine Suchergebnisse. ' +
            'Einstellungen → <i>Geräteeinstellungen</i> → <i>Standort</i> (bzw. <i>Standortstatus</i>) einschalten, dann „Neu suchen“.<br>' +
            'Außerdem: Bluetooth an? Die Frage nach Standort bzw. „Geräte in der Nähe“ erlaubt? (sonst: Einstellungen → Apps → ObstacleRacer → Berechtigungen)');
        } else {
          stat.textContent = nAll + ' Bluetooth-' + (nAll === 1 ? 'Gerät' : 'Geräte') + ' in der Nähe, aber kein Lenkrad.';
          hint('<b>Ist das Lenkrad noch mit einem Handy oder PC verbunden?</b> Dann ist es für andere unsichtbar – dort die Seite schließen oder das Lenkrad kurz aus- und einschalten. ' +
            'Danach „Neu suchen“. Mit „Alle Geräte zeigen“ siehst du, was gefunden wurde.');
          btnAll.style.display = '';
        }
      }
      function addBtn(m) {
        var b = document.createElement('button');
        b.style.cssText = 'font:inherit;display:flex;justify-content:space-between;gap:16px;padding:10px 12px;border-radius:10px;background:#ffd23f;color:#111;border:0;text-align:left';
        b.innerHTML = '<span></span><span style="opacity:.6"></span>'; b.firstChild.textContent = m.name || m.id; b.lastChild.textContent = m.rssi + ' dBm';
        b.onclick = function () { var d = devs[m.id] || (devs[m.id] = new Dev(m.id, m.name)); if (m.name) d.name = m.name; end(d); };
        seen[m.id] = b; list.appendChild(b);
      }
      btnAll.onclick = function () { showAll = true; btnAll.style.display = 'none'; for (var k in all) if (!seen[k]) addBtn(all[k]); diagnose(); };
      function end(v, e) { if (done) return; done = true; scanL = null; try { S.bleStopScan(); } catch (x) {} box.remove(); window.removeEventListener('keydown', esc, true); if (e) rej(e); else res(v); }
      function esc(e) { if (e.key === 'Escape' || e.key === 'GoBack' || e.key === 'BrowserBack') { e.preventDefault(); e.stopPropagation(); end(null, err('NotFoundError', 'abgebrochen')); } }
      box.querySelector('[data-x]').onclick = function () { end(null, err('NotFoundError', 'abgebrochen')); };
      box.querySelector('[data-r]').onclick = function () { stat.textContent = 'Suche läuft …'; hint(''); S.bleScan('20000'); };
      box.addEventListener('click', function (e) { if (e.target === box) end(null, err('NotFoundError', 'abgebrochen')); });
      window.addEventListener('keydown', esc, true);
      scanL = function (m) {
        if (m.t === 'scanEnd') { diagnose(); return; }
        if (m.t === 'error') {
          stat.textContent = 'Bluetooth: ' + m.msg;
          if (/Berechtigung/.test(m.msg)) hint('Ohne die Erlaubnis für „Geräte in der Nähe“ bzw. Standort kann Android nicht suchen. Einstellungen → Apps → ObstacleRacer → Berechtigungen, dann „Neu suchen“.');
          else if (/ausgeschaltet/.test(m.msg)) hint('Bluetooth in den Einstellungen des Geräts einschalten, dann „Neu suchen“.');
          return;
        }
        if (!all[m.id]) nAll++;
        all[m.id] = m;
        if (seen[m.id]) { seen[m.id].lastChild.textContent = m.rssi + ' dBm'; if (m.name) seen[m.id].firstChild.textContent = m.name; return; }
        if (!showAll && !opts.acceptAllDevices && !matches(opts.filters, m)) return;
        addBtn(m); stat.textContent = 'Gerät antippen zum Verbinden.'; hint('');
      };
      document.body.appendChild(box);
      S.bleScan('20000');
    });
  }

  var api = {
    getAvailability: function () { return Promise.resolve(!S.bleState || S.bleState() !== '0'); },
    requestDevice: function (opts) { return chooser(opts || {}); },
    _shell: true
  };
  try { Object.defineProperty(navigator, 'bluetooth', { value: api, configurable: true }); } catch (e) { try { navigator.bluetooth = api; } catch (x) {} }
})();
