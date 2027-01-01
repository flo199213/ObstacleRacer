#!/usr/bin/env node
/* Prüfstand für die Fahrphysik (drive.js) – ohne Browser.
 *   node tools/drive_test.js            alle Fahrversuche mit Bewertung
 *   node tools/drive_test.js andere.js  dieselben Versuche mit einer anderen Physik (gleiche Schnittstelle), zum Vergleichen
 * Die Maße entsprechen einer typischen Strecke im Spiel (1280×720): Wagenlänge 48, Höchsttempo 328 Einheiten/s.
 * Grenzen in CHECKS sind die Mindestanforderungen ans Fahrgefühl; bei Verbesserungen hier nachschärfen. */
'use strict';
const path = require('path');
const DRIVE = require(path.resolve(process.argv[2] || path.join(__dirname, '..', 'drive.js')));

const carL = 48, carW = 24, vmax = 328, HW = carL * 1.4;   // halbe Fahrbahnbreite ≈ echte Strecken

function world(surfFn) {
  const W = { vmax, carL, carW, lapLen: 3000, dmgOn: false, tireOn: false, hits: 0,
    surf: surfFn,
    free(c, x, y, a) { const f = [Math.cos(a), Math.sin(a)], r = [-f[1], f[0]], hl = carL * 0.48, hw = carW * 0.48;
      for (const [u, v] of [[hl, hw], [hl, -hw], [-hl, hw], [-hl, -hw], [hl, 0], [-hl, 0]]) if (!surfFn(x + f[0] * u + r[0] * v, y + f[1] * u + r[1] * v)) return false; return true; },
    event(t) { if (t === 'hit') W.hits++; }, ffb() {}, puff() {}, sparks() {}, skid() {} };
  return W;
}
const car = o => Object.assign({ x: 0, y: 0, a: 0, vx: 0, vy: 0, w: 0, st: 0, boost: 0, drift: 0, tire: 1, dmg: 0, idx: 0 }, o);
const run = (c, W, inp, t, each) => { const dt = 1 / 60; for (let k = 0; k < Math.round(t / dt); k++) { DRIVE.step(c, typeof inp === 'function' ? inp(c, k * dt) : inp, dt, W); if (each) each(c, k * dt); } };
const spd = c => Math.hypot(c.vx, c.vy);
const deg = r => r * 180 / Math.PI;

// gerader Kanal: Fahrbahn |y| < HW, darüber hinaus Bande
const corridor = () => world((x, y) => Math.abs(y) < HW ? 2 : 0);
// Oval (Stadion): Geraden 700 lang, Kurvenradius 260 (Mittellinie), Fahrbahn ± HW
const OV = { L: 700, R: 260 };
function ovalDist(x, y) { const hx = OV.L / 2, cx = Math.max(-hx, Math.min(hx, x)); return Math.hypot(x - cx, y) - OV.R; }
const oval = () => world((x, y) => Math.abs(ovalDist(x, y)) < HW ? 2 : 0);

const R = {};
{ // 1. im Stand lenken
  const c = car({}), W = corridor(); run(c, W, { thr: 0, brk: 0, steer: 1 }, 1); R.standTurn = Math.abs(deg(c.a));
}
{ // 2. Beschleunigen
  const c = car({}), W = corridor(); let t90 = null; run(c, W, { thr: 1, brk: 0, steer: 0 }, 3, (c, t) => { if (t90 === null && spd(c) > vmax * 0.9) t90 = t; }); R.t90 = t90 ?? 99;
}
{ // 2b. Höchsttempo wird eingehalten (vorher bis 157 %), Teilgas hat ein eigenes Tempo, analoge Lenkung reagiert schnell
  let c = car({}), W = corridor(), top = 0; run(c, W, { thr: 1, brk: 0, steer: 0 }, 4, c => { top = Math.max(top, spd(c)); }); R.top = top / vmax;
  c = car({}); run(c, W, { thr: 0.5, brk: 0, steer: 0 }, 5); R.half = spd(c) / vmax;
  // Einlenkzeit: bis 63 % der Drehrate, die das Auto mit diesem Einschlag am Ende erreicht
  const lag = analog => { const c = car({ vx: vmax * 0.6 }), W2 = world(() => 2), ys = []; run(c, W2, { thr: 0.6, brk: 0, steer: 1, analog }, 1, (c, tt) => ys.push([tt, c.w]));
    const fin = ys[ys.length - 1][1], hit = ys.find(y => y[1] >= 0.63 * fin); return hit ? hit[0] : 9; };
  R.lagKey = lag(false); R.lagAna = lag(true);
  // tempoabhängige Lenkung bei Höchsttempo: Drehrate bei vollem Einschlag und bei kleinem Lenkradausschlag (0,2 ≈ 18°)
  const yawAt = (steer, analog) => { const c = car({ vx: vmax }), W2 = world(() => 2); run(c, W2, { thr: 1, brk: 0, steer, analog }, 0.5); return Math.abs(c.w); };
  R.yawTopFull = yawAt(1, true); R.yawTopSmall = yawAt(0.2, true);
}
{ // 3. engster Bogen aus dem Stand (Vollgas + voller Einschlag), Radius in Wagenlängen über die erste halbe Umdrehung
  const W = world(() => 2), c = car({}); let pts = [];
  run(c, W, { thr: 1, brk: 0, steer: 1 }, 1.2, c => pts.push([c.x, c.y, c.a]));
  const i = pts.findIndex(p => p[2] > Math.PI / 2); const p = pts[i > 0 ? i : pts.length - 1];
  R.radius90 = Math.hypot(p[0], p[1]) / Math.SQRT2 / carL;   // Sehne eines Viertelkreises = r·√2
  R.turn1s = deg(pts[59][2]);
}
{ // 4. schräg (35°) mit 70 % Tempo in die Bande, dann mit Gas weglenken, bis das Auto geradeaus zeigt: Zeit bis 1 Wagenbreite Abstand
  const W = corridor(), a = 35 * Math.PI / 180, c = car({ y: HW - carW - 10, a, vx: Math.cos(a) * vmax * 0.7, vy: Math.sin(a) * vmax * 0.7 });
  let hit = null, free = null, stuck = 0, clear = 0;
  run(c, W, (c, t) => ({ thr: 1, brk: 0, steer: hit === null ? 0 : Math.max(-1, Math.min(1, -c.a * 3)) }), 3, (c, t) => {
    if (hit === null && c.wall > 0) hit = t;
    if (hit === null) return;
    if (c.wall > 0) { stuck += 1 / 60; clear = 0; } else clear += 1 / 60;
    if (free === null && clear >= 0.2 && spd(c) > vmax * 0.5) free = t - 0.2 - hit;   // frei: 0,2 s ohne Kontakt bei > 50 % Tempo
  });
  R.escape = free ?? 99; R.wallTime = stuck; R.escSpeed = spd(c) / vmax;
}
{ // 5. an der Bande entlangschrammen (leicht zur Bande gelenkt) mit Vollgas
  const W = corridor(), c = car({ y: HW - carW * 0.75, a: 0.05, vx: vmax * 0.8 }); let minV = 9;
  run(c, W, { thr: 1, brk: 0, steer: 0.25 }, 2, (c, t) => { if (t > 0.3) minV = Math.min(minV, spd(c) / vmax); });
  R.scrapeMin = minV; R.scrapeEnd = spd(c) / vmax;
}
{ // 6. zwei Runden Oval mit einfachem Fahrer (Zielpunkt voraus auf der Mittellinie, Tempo nach Kurve)
  const W = oval(); const c = car({ x: 0, y: -OV.R, a: 0 }); let lap = 0, prevQ = null, t0 = null, laps = [], wallT = 0;
  const centre = (x, y) => { const hx = OV.L / 2, cx = Math.max(-hx, Math.min(hx, x)), d = Math.hypot(x - cx, y) || 1; return [cx + (x - cx) / d * OV.R, y / d * OV.R]; };
  const ahead = (x, y, s) => { let p = centre(x, y); for (let k = 0; k < 20; k++) { const hx = OV.L / 2, cx = Math.max(-hx, Math.min(hx, p[0])); const n = [(p[0] - cx), p[1]], l = Math.hypot(...n) || 1; const t = [-n[1] / l, n[0] / l]; p = centre(p[0] + t[0] * s / 20, p[1] + t[1] * s / 20); } return p; };
  const drv = c => { const v = spd(c), tgt = ahead(c.x, c.y, Math.max(carL * 2.5, v * 0.45)); let da = Math.atan2(tgt[1] - c.y, tgt[0] - c.x) - c.a;
    while (da > Math.PI) da -= 2 * Math.PI; while (da < -Math.PI) da += 2 * Math.PI;
    const inCurve = Math.abs(c.x) > OV.L / 2 - v * 0.5, vt = inCurve ? vmax * 0.78 : vmax; return { thr: v < vt ? 1 : 0, brk: v > vt * 1.1 ? 1 : 0, steer: Math.max(-1, Math.min(1, da * 2.4)) }; };
  run(c, W, drv, 40, (c, t) => { const q = c.x > 0 && c.y < 0; if (prevQ === false && q) { if (t0 !== null) laps.push(t - t0); t0 = t; } prevQ = q; if (c.wall > 0) wallT += 1 / 60; });
  R.lap = laps.length ? Math.min(...laps) : 99; R.laps = laps.length; R.ovalWall = wallT; R.ovalHits = W.hits;
}

const CHECKS = [
  ['Lenken im Stand dreht nicht', R.standTurn.toFixed(1) + '°', R.standTurn < 1],
  ['0 → 90 % Tempo', R.t90.toFixed(2) + ' s', R.t90 < 1.2],
  ['Höchsttempo mit Vollgas', (R.top * 100).toFixed(0) + ' %', R.top > 0.97 && R.top < 1.03],
  ['Halbgas: Dauertempo', (R.half * 100).toFixed(0) + ' %', R.half > 0.6 && R.half < 0.9],
  ['Lenkung: Einlenken bis 63 % Drehrate (Tastatur / analog)', (R.lagKey * 1000).toFixed(0) + ' / ' + (R.lagAna * 1000).toFixed(0) + ' ms', R.lagAna < R.lagKey * 0.8 || R.lagAna < 0.12],
  ['Höchsttempo: Drehrate bei vollem Einschlag', R.yawTopFull.toFixed(2) + ' rad/s (Radius ' + (vmax / R.yawTopFull / carL).toFixed(1) + ' WL)', R.yawTopFull > 1.6 && R.yawTopFull < 2.6],
  ['Höchsttempo: Drehrate bei 18° Lenkrad (kein Pendeln)', R.yawTopSmall.toFixed(2) + ' rad/s', R.yawTopSmall < 0.35],
  ['Engster Bogen aus dem Stand (Radius)', R.radius90.toFixed(2) + ' Wagenlängen', R.radius90 > 0.5 && R.radius90 < 1.6],
  ['Drehung nach 1 s Vollgas + Einschlag', R.turn1s.toFixed(0) + '°', R.turn1s > 120],
  ['Bande (35°, 70 %): wieder frei nach', R.escape.toFixed(2) + ' s', R.escape < 0.8],
  ['Bande: Kontaktzeit insgesamt', R.wallTime.toFixed(2) + ' s', R.wallTime < 0.6],
  ['Bande: Tempo 3 s danach', (R.escSpeed * 100).toFixed(0) + ' %', R.escSpeed > 0.6],
  ['Schrammen: kleinstes Tempo', (R.scrapeMin * 100).toFixed(0) + ' %', R.scrapeMin > 0.45],
  ['Oval: beste Runde', R.lap.toFixed(2) + ' s (' + R.laps + ' Runden in 40 s)', R.laps >= 2],
  ['Oval: Zeit an der Bande (40 s)', R.ovalWall.toFixed(2) + ' s', R.ovalWall < 0.5],
];
let bad = 0;
for (const [n, v, ok] of CHECKS) { if (!ok) bad++; console.log((ok ? '✓ ' : '✗ ') + n.padEnd(46) + v); }
console.log(bad ? `\n${bad} Prüfung(en) nicht erfüllt` : '\nAlle Prüfungen erfüllt');
process.exitCode = bad ? 1 : 0;
