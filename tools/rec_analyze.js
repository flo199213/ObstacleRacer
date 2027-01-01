#!/usr/bin/env node
// Auswertung einer Aufzeichnung (rec.js): node tools/rec_analyze.js <datei.json> [--json]
// Sucht vor allem nach „Lenkrad meldet etwas, das Auto bekommt nichts“ und zeigt, was drumherum passiert ist.
'use strict';
const fs = require('fs');
const file = process.argv[2];
if (!file) { console.error('Aufruf: node tools/rec_analyze.js <aufzeichnung.json>'); process.exit(1); }
const D = JSON.parse(fs.readFileSync(file, 'utf8'));
const C = D.cols, col = (k, name) => C[k].indexOf(name);
const rows = k => D[k] || [];
const s = ms => (ms / 1000).toFixed(2) + ' s';
const pct = (a, q) => { if (!a.length) return 0; const b = a.slice().sort((x, y) => x - y); return b[Math.min(b.length - 1, Math.floor(q * b.length))]; };
const out = [];
const say = (...a) => out.push(a.join(' '));

const M = D.meta || {};
const dur = Math.max(...['f', 'w', 'e'].map(k => rows(k).length ? rows(k)[rows(k).length - 1][0] : 0));
say(`Aufzeichnung ${D.created} · Dauer ${s(dur)} · ${M.app ? M.app.shell : '?'} · Web ${M.app && M.app.web || '?'}`);
say(`Rennen: ${M.settings ? M.settings.laps + ' Runden, ' + M.settings.bots + ' Bots (Stärke ' + M.settings.botLvl + ')' : '?'} · Autos: ${(M.cars || []).map((c, i) => i + ':' + c.name + (c.bot ? '(Bot)' : ' [' + c.ctrl + ']')).join(', ')}`);
say(`Lenkräder: ${(M.wheels || []).map(w => w.nr + ':' + w.name + (w.conn ? '' : ' (getrennt)')).join(', ') || '–'} · Gamepads: ${(M.pads || []).map(g => g.index + ':' + g.id).join(', ') || '–'}`);

// ---------- Lenkrad-Meldungen ----------
const W = rows('w'), wT = col('w', 't'), wN = col('w', 'wheel'), wSeq = col('w', 'seq'), wDeg = col('w', 'deg'), wGas = col('w', 'gas'), wBrk = col('w', 'brk');
const byWheel = new Map();
for (const r of W) { if (!byWheel.has(r[wN])) byWheel.set(r[wN], []); byWheel.get(r[wN]).push(r); }
const gapsAll = [];
for (const [nr, a] of byWheel) {
  const gaps = [], big = []; let lost = 0;
  for (let i = 1; i < a.length; i++) {
    const g = a[i][wT] - a[i - 1][wT]; gaps.push(g);
    if (g > 150) big.push([a[i - 1][wT], g]);
    const ds = (a[i][wSeq] - a[i - 1][wSeq] + 256) % 256; if (ds > 1 && g < 1000) lost += ds - 1;   // über ein Wiederverbinden hinweg kein Verlust
  }
  gapsAll.push(...big.map(b => [nr, ...b]));
  const span = a.length > 1 ? a[a.length - 1][wT] - a[0][wT] : 0;
  say(`\nLenkrad ${nr}: ${a.length} Meldungen, ${span ? (a.length / span * 1000).toFixed(1) : 0} /s · Abstand Median ${pct(gaps, 0.5).toFixed(1)} ms, 99 % ${pct(gaps, 0.99).toFixed(1)} ms, max ${Math.max(0, ...gaps).toFixed(0)} ms · verlorene Meldungen (Nummernsprünge) ${lost}`);
  // Bluetooth-Takt: Meldungen, die innerhalb von 3 ms ankommen, hat das Betriebssystem gebündelt ausgeliefert.
  // Abschnitte zwischen Pausen > 1 s getrennt betrachten (nach Wiederverbinden kann der Takt anders sein).
  const segs = [[a[0]]]; for (let i = 1; i < a.length; i++) { if (a[i][wT] - a[i - 1][wT] > 1000) segs.push([]); segs[segs.length - 1].push(a[i]); }
  for (const sg of segs) {
    if (sg.length < 20) continue;
    const starts = [sg[0][wT]]; let n = 1, sizes = [];
    for (let i = 1; i < sg.length; i++) { if (sg[i][wT] - sg[i - 1][wT] < 3) n++; else { sizes.push(n); n = 1; starts.push(sg[i][wT]); } }
    sizes.push(n);
    const bg = starts.slice(1).map((t, i) => t - starts[i]), tk = pct(bg, 0.5);
    say(`  ${s(sg[0][wT])} – ${s(sg[sg.length - 1][wT])}: Lieferung alle ${tk.toFixed(0)} ms (${(1000 / Math.max(1, tk)).toFixed(0)}× pro Sekunde), meist ${pct(sizes, 0.5)} Meldungen je Lieferung` +
      (tk > 35 ? ' – langsamer Bluetooth-Takt: Eingabe kommt ruckelig und bis zu ' + tk.toFixed(0) + ' ms verspätet an' : ''));
  }
  if (big.length) say(`  Pausen > 150 ms: ${big.length}` + big.slice(0, 15).map(([t, g]) => `\n    bei ${s(t)}: ${g.toFixed(0)} ms`).join('') + (big.length > 15 ? '\n    …' : ''));
  // Force Feedback unmittelbar vor langen Pausen (Verdacht: Motorstrom bringt das Lenkrad zum Absturz)
  const X = rows('x');
  if (X.length) for (const [t, g] of big.filter(b => b[1] > 1000)) {
    const xs = X.filter(r => r[1] === nr && r[0] <= t + 5 && r[0] > t - 500);
    const cx = k => col('x', k);
    say(`    Force Feedback vor der Pause bei ${s(t)}: ` + (xs.length ? xs.slice(-6).map(r => `${(r[0] - t).toFixed(0)} ms: Feder ${r[cx('spring')]} Mitte ${r[cx('center')]} Dämpf. ${r[cx('damper')]} Rubbeln ${r[cx('rumble')]}@${r[cx('hz')]} Stoß ${r[cx('jolt')]}`).join(' | ') : 'keins gesendet'));
  }
}

// ---------- Ereignisse ----------
const E = rows('e'), eT = col('e', 't'), eTy = col('e', 'type'), eD = col('e', 'data');
const cnt = {}; for (const r of E) cnt[r[eTy]] = (cnt[r[eTy]] || 0) + 1;
say('\nEreignisse: ' + Object.entries(cnt).map(([k, v]) => k + ' ' + v).join(' · '));
const important = ['wheelWatchdog', 'wheelDisconnected', 'wheelRetry', 'wheelConnected', 'wheelSetupError', 'wheelStale', 'wheelFresh', 'ffbStuck', 'ffbError', 'ffbSlow', 'visibility', 'blur', 'focus', 'padConnected', 'padDisconnected', 'longFrame', 'mark'];
const imp = E.filter(r => important.includes(r[eTy]));
if (imp.length) say('Wichtige Ereignisse:' + imp.slice(0, 60).map(r => `\n  ${s(r[eT]).padStart(9)}  ${r[eTy]} ${r[eD] == null ? '' : JSON.stringify(r[eD])}`).join('') + (imp.length > 60 ? `\n  … (${imp.length - 60} weitere)` : ''));

// ---------- Eingabe kommt nicht an ----------
const F = rows('f'), fT = col('f', 't'), fCar = col('f', 'car'), fThr = col('f', 'thr'), fBrk = col('f', 'brk'), fSt = col('f', 'steer');
const fBroken = col('f', 'broken'), fPit = col('f', 'pit'), fDone = col('f', 'done'), fRc = col('f', 'rc'), fVx = col('f', 'vx'), fVy = col('f', 'vy');
const fSurf = col('f', 'surf'), fWall = col('f', 'wall'), fProg = col('f', 'prog');
const COUNT = 3;
const human = (M.cars || []).map((c, i) => ({ ...c, i })).filter(c => !c.bot);
for (const c of human) {
  const fr = F.filter(r => r[fCar] === c.i);
  if (!fr.length) continue;
  say(`\nFahrer ${c.i} „${c.name}“ [${c.ctrl}]: ${fr.length} Bilder`);
  // Lenkrad dieses Fahrers
  const wh = c.ctrl && c.ctrl.startsWith('wh:') ? (M.wheels || []).find(w => 'wh:' + w.id === c.ctrl) : null;
  const wa = wh ? byWheel.get(wh.nr) || [] : [];
  let wi = 0; const drops = []; let cur = null;
  for (const r of fr) {
    const t = r[fT], running = r[fRc] >= COUNT && !r[fDone] && !r[fBroken] && !r[fPit];
    while (wi + 1 < wa.length && wa[wi + 1][wT] <= t) wi++;
    const last = wa[wi];
    const rawActive = last && last[wT] <= t && (last[wGas] > 40 || last[wBrk] > 40 || Math.abs(last[wDeg]) > 8);
    const applied = r[fThr] > 0.02 || r[fBrk] > 0.02 || Math.abs(r[fSt]) > 0.02;
    const bad = wh && running && rawActive && !applied;
    if (bad && !cur) cur = { t0: t, lastMsg: last ? t - last[wT] : null };
    if (!bad && cur) { cur.t1 = t; if (cur.t1 - cur.t0 >= 50) drops.push(cur); cur = null; }   // < 50 ms: Bildwechsel (z. B. Start), kein Aussetzer
  }
  if (cur) { cur.t1 = fr[fr.length - 1][fT]; drops.push(cur); }
  if (wh) {
    const tot = drops.reduce((a, d) => a + d.t1 - d.t0, 0);
    say(`  Lenkrad meldet Eingabe, Auto bekommt keine: ${drops.length}× , zusammen ${s(tot)}` + drops.slice(0, 20).map(d => `\n    ${s(d.t0)} – ${s(d.t1)} (${((d.t1 - d.t0)).toFixed(0)} ms), letzte Meldung davor ${d.lastMsg == null ? '?' : d.lastMsg.toFixed(0) + ' ms'} alt`).join(''));
  }
  // Fahrstatistik
  let grass = 0, wall = 0, hits = 0, sat = 0, spd = 0, n = 0, lastWall = 0, stillIn = 0;
  for (let i = 1; i < fr.length; i++) {
    const dt = fr[i][fT] - fr[i - 1][fT]; if (fr[i][fRc] < COUNT || fr[i][fDone]) continue;
    if (fr[i][fSurf] === 1) grass += dt; if (fr[i][fWall] > 0) wall += dt; if (fr[i][fWall] > 0 && !lastWall) hits++; lastWall = fr[i][fWall] > 0;
    if (Math.abs(fr[i][fSt]) > 0.98) sat += dt;
    const v = Math.hypot(fr[i][fVx], fr[i][fVy]); spd += v; n++;
    if (v < (M.track ? M.track.vmax * 0.05 : 10) && fr[i][fThr] > 0.5) stillIn += dt;
  }
  const runT = fr.filter(r => r[fRc] >= COUNT && !r[fDone]).length ? (fr.filter(r => r[fRc] >= COUNT && !r[fDone]).slice(-1)[0][fT] - fr.find(r => r[fRc] >= COUNT)[fT]) : 0;
  say(`  Fahrzeit ${s(runT)} · Rasen ${s(grass)} · Bandenkontakt ${s(wall)} in ${hits} Treffern · voller Lenkeinschlag ${s(sat)} · Ø Tempo ${M.track ? (spd / Math.max(1, n) / M.track.vmax * 100).toFixed(0) + ' % vmax' : (spd / Math.max(1, n)).toFixed(0)} · Vollgas ohne Vorankommen ${s(stillIn)}`);
  // Rundenzeiten
  if (M.track) { const laps = []; let lastLap = 0, tl = null;
    for (const r of fr) { if (r[fRc] < COUNT) continue; const L = Math.floor(r[fProg] / M.track.n); if (tl == null) tl = r[fT]; if (L > lastLap) { laps.push(r[fT] - tl); tl = r[fT]; lastLap = L; } }
    if (laps.length) say(`  Rundenzeiten: ${laps.map(x => s(x)).join(', ')}`); }
}

// ---------- Markierungen mit Umfeld ----------
const MK = rows('m');
for (const m of MK) {
  const t = m[0];
  say(`\nMarkierung bei ${s(t)} (${m[1]}): Umfeld −3 s … +1 s`);
  for (const [nr, a] of byWheel) {
    const w = a.filter(r => r[wT] > t - 3000 && r[wT] < t + 1000);
    const gaps = w.slice(1).map((r, i) => r[wT] - w[i][wT]);
    say(`  Lenkrad ${nr}: ${w.length} Meldungen, größte Pause ${Math.max(0, ...gaps).toFixed(0)} ms, zuletzt Gas ${w.length ? w[w.length - 1][wGas] : '-'} Winkel ${w.length ? w[w.length - 1][wDeg] : '-'}`);
  }
  for (const c of human) {
    const fr = F.filter(r => r[fCar] === c.i && r[fT] > t - 3000 && r[fT] < t + 1000);
    if (!fr.length) continue;
    const k = fr.filter((_, i) => i % Math.max(1, Math.floor(fr.length / 8)) === 0);
    say(`  Fahrer ${c.i}: ` + k.map(r => `${s(r[fT] - t)} thr ${r[fThr].toFixed(2)} st ${r[fSt].toFixed(2)} v ${Math.hypot(r[fVx], r[fVy]).toFixed(0)}${r[fBroken] ? ' KAPUTT' : ''}${r[fPit] ? ' BOX' : ''}${r[fWall] ? ' BANDE' : ''}`).join(' | '));
  }
  const ev = E.filter(r => r[eT] > t - 3000 && r[eT] < t + 1000 && r[eTy] !== 'race');
  if (ev.length) say('  Ereignisse: ' + ev.map(r => `${s(r[eT] - t)} ${r[eTy]}`).join(', '));
}
console.log(out.join('\n'));
