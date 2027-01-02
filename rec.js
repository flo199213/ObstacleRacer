/* ObstacleRacer – Fahrtenschreiber (Aufzeichnung für die Analyse von Steuerung und Fahrgefühl)
 *
 * Eingeschaltet über die Lobby („Aufzeichnen“). Während eines Rennens werden gesammelt:
 *   f  Autozustand je Bild (Menschen jedes Bild, Bots 10×/s) inklusive der Eingabe, die die Physik bekommen hat
 *   w  jede Lenkrad-Meldung roh (Zeit, laufende Nummer, Winkel, Gas, Bremse, Tasten, Status)
 *   g  Gamepad-Rohwerte je Bild (nur verbundene Gamepads)
 *   e  Ereignisse (Verbindung, Abbruch, Wiederverbinden, Force-Feedback-Fehler, lange Bilder, Fenster im Hintergrund …)
 *   m  Markierungen: F8 oder am Lenkrad A+B zusammen – „genau jetzt war etwas komisch“
 * Beim Verlassen des Rennens wird alles als JSON gespeichert (App-Hülle: saveFile, sonst Download).
 * Auswertung: node tools/rec_analyze.js <datei.json>
 */
(function (root) {
  'use strict';
  const MAX_ROWS = 400000;   // Obergrenze je Tabelle (~ 1 h), danach wird nicht mehr angehängt
  const now = () => performance.now();
  const r1 = v => Math.round(v * 10) / 10, r3 = v => Math.round(v * 1000) / 1000;
  let R = null, frameN = 0, lastFrameT = 0;

  const REC = {
    get on() { return !!R; },
    cols: {
      f: ['t', 'rc', 'car', 'x', 'y', 'a', 'vx', 'vy', 'w', 'thr', 'brk', 'steer', 'surf', 'wall', 'prog', 'dmg', 'tire', 'slip', 'broken', 'pit', 'done'],
      w: ['t', 'wheel', 'seq', 'deg', 'gas', 'brk', 'btn', 'flags'],
      g: ['t', 'pad', 'ax0', 'ax1', 'ax2', 'ax3', 'buttons'],
      e: ['t', 'type', 'data'],
      m: ['t', 'source'],
      x: ['t', 'wheel', 'seq', 'spring', 'center', 'damper', 'rumble', 'hz', 'jolt', 'joltId', 'flags'],   // Force Feedback ans Lenkrad (Rohbytes)
    },
    start(meta) {
      R = { format: 'obstacleracer-rec', v: 1, created: new Date().toISOString(), t0: now(), meta, cols: REC.cols, f: [], w: [], g: [], e: [], m: [], x: [], saved: false };
      frameN = 0; lastFrameT = 0;
      REC.ev('start', { cars: (meta.cars || []).length });
    },
    t() { return R ? r1(now() - R.t0) : 0; },
    push(k, row) { if (R && R[k].length < MAX_ROWS) R[k].push(row); },
    ev(type, data) { if (R) REC.push('e', [REC.t(), type, data === undefined ? null : data]); },
    mark(source) { if (!R) return; REC.push('m', [REC.t(), source]); REC.ev('mark', source); if (root.toast) root.toast('● Markierung gesetzt'); },
    // je gezeichnetem Bild aus raceLoop
    frame(race, surfAt) {
      if (!R || !race) return;
      const t = REC.t(), dtF = lastFrameT ? t - lastFrameT : 0; lastFrameT = t; frameN++;
      if (dtF > 50) REC.ev('longFrame', r1(dtF));
      race.cars.forEach((c, i) => {
        if (c.bot && frameN % 6) return;
        const inp = c.lastInp || {};
        REC.push('f', [t, r3(race.clock), i, r1(c.x), r1(c.y), r3(c.a), r1(c.vx), r1(c.vy), r3(c.w || 0), r3(inp.thr || 0), r3(inp.brk || 0), r3(inp.steer || 0),
          surfAt(c.x, c.y), r3(c.wall || 0), r1(c.prog), r3(c.dmg || 0), r3((c.tire != null ? c.tire : 1)), r3(c.slip || 0), r3(c.broken || 0), r3(c.pit || 0), c.done ? 1 : 0]);
      });
    },
    wheel(w, dv) {
      if (!R) return;
      REC.push('w', [REC.t(), w.nr, dv.getUint8(1), dv.getInt16(2, true) / 100, dv.getUint8(4), dv.getUint8(5), dv.getUint8(6), dv.getUint8(7)]);
      // Markierung am Lenkrad: A+B gleichzeitig drücken
      const both = (dv.getUint8(6) & 3) === 3;
      if (both && !w.recAB) REC.mark('lenkrad ' + w.nr);
      w.recAB = both;
    },
    ffb(w, a) {
      if (!R) return;
      const i8 = v => v > 127 ? v - 256 : v;
      REC.push('x', [REC.t(), w.nr, a[1], a[2], i8(a[3]), a[4], a[5], a[6], i8(a[7]), a[8], a[9]]);
    },
    pad(g) {
      if (!R || !g) return;
      let bm = 0; (g.buttons || []).forEach((b, i) => { if (i < 31 && (b.pressed || b.value > 0.5)) bm |= 1 << i; });
      const ax = g.axes || [];
      REC.push('g', [REC.t(), g.index, r3(ax[0] || 0), r3(ax[1] || 0), r3(ax[2] || 0), r3(ax[3] || 0), bm]);
    },
    data() { return R; },
    // speichern; liefert den Dateinamen oder null
    save(reason) {
      if (!R || R.saved || (!R.f.length && !R.w.length)) { R = null; return null; }
      REC.ev('stop', reason || null);
      const d = new Date(), p = n => String(n).padStart(2, '0');
      const name = `obstacleracer-aufzeichnung-${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}_${p(d.getHours())}-${p(d.getMinutes())}-${p(d.getSeconds())}.json`;
      const out = Object.assign({}, R); delete out.t0; delete out.saved;
      const text = JSON.stringify(out);
      R.saved = true; R = null;
      const S = root.ObstacleShell;
      if (S && typeof S.saveFile === 'function') { try { S.saveFile(name, text); return name; } catch (e) { /* weiter mit Download */ } }
      try {
        const a = document.createElement('a'); a.href = URL.createObjectURL(new Blob([text], { type: 'application/json' })); a.download = name;
        document.body.append(a); a.click(); setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 4000);
        return name;
      } catch (e) { return null; }
    },
  };
  if (typeof document !== 'undefined') {
    document.addEventListener('visibilitychange', () => REC.ev('visibility', document.visibilityState));
    addEventListener('blur', () => REC.ev('blur')); addEventListener('focus', () => REC.ev('focus'));
    addEventListener('keydown', e => { if (e.key === 'F8' && R) { e.preventDefault(); REC.mark('taste F8'); } }, true);
    addEventListener('gamepadconnected', e => REC.ev('padConnected', { index: e.gamepad.index, id: e.gamepad.id }));
    addEventListener('gamepaddisconnected', e => REC.ev('padDisconnected', { index: e.gamepad.index, id: e.gamepad.id }));
  }
  root.REC = REC;
  if (typeof module !== 'undefined' && module.exports) module.exports = REC;
})(typeof window !== 'undefined' ? window : globalThis);
