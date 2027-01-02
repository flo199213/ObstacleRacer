/* ObstacleRacer – Fahrphysik der Autos (Arcade, Draufsicht)
 *
 * Alles, was sich auf das Fahrgefühl auswirkt, steht in dieser Datei und NUR hier. Die Spielwelt (index.html) liefert
 * über die Schnittstelle W, wo Asphalt, Rasen und Banden sind, und bekommt Effekte (Drift, Stoß, Bremsspuren …)
 * als Rückrufe. So lässt sich das Fahren gezielt verbessern, ohne den Rest anzufassen, und mit
 * `node tools/drive_test.js` ohne Browser nachmessen.
 *
 * Ablauf je Teilschritt (DRIVE.step teilt den Frame in Schritte von höchstens P.maxStep):
 *   1. surface()    Untergrund → Haftung, Höchsttempo, Beschleunigung
 *   2. steer()      Lenkwinkel → Drehrate (nur wenn das Auto rollt), dreht nie in eine Bande hinein
 *   3. drive()      Gas, Bremse, Rückwärts, Ausrollen, Höchsttempo
 *   4. tires()      Seitenführung, Rutschen/Driften, Drift-Boost, Reifenverschleiß, Bremsspuren
 *   5. move()       Bewegen mit Bande: abprallen, an der Bande entlanggleiten, aus Überlappung herausschieben
 *
 * Zustand am Auto c: x, y, a (Winkel), vx, vy, w (Drehrate), st (geglätteter Lenkwinkel), boost, drift, slip,
 * tire, dmg, … Eingabe inp: { thr 0…1, brk 0…1, steer -1…1 }.
 *
 * Schnittstelle W (Welt):
 *   vmax, carL, carW, lapLen, dmgOn, tireOn     Maße und Regeln
 *   surf(x, y)        0 = kein Untergrund, 1 = Rasen, 2 = Asphalt, 3 = sonstige befahrbare Fläche
 *   free(c, x, y, a)  passt das Auto mit Winkel a an diese Stelle (keine Bande, kein Hindernis)?
 *   event(type, c, mag)   'drift' | 'boost' | 'hit'
 *   ffb(c, side, mag)     Stoß fürs Lenkrad (Force Feedback)
 *   puff(c, x, y)         Driftrauch   ·   sparks(x, y)   Funken beim harten Aufprall
 *   skid(c, prev, alpha)  Bremsspur vom letzten Reifenpaar prev zum aktuellen (c.lastSkid)
 */
(function (root) {
  'use strict';

  // ---------- Stellschrauben ----------
  // Tempo-Angaben relativ zu vmax (Höchsttempo auf Asphalt), Längen relativ zur Wagenlänge carL.
  const P = {
    maxStep: 1 / 120,        // größter Teilschritt in s (stabile Kollisionen auch bei ruckelnden Frames)

    // Lenkung
    steerResp: 16,           // wie schnell der Lenkwinkel der Eingabe folgt (1/s) – Tastatur (nur −1/0/1, braucht Glättung)
    steerRespAnalog: 45,     // dasselbe bei analoger Eingabe (Lenkrad, Stick, Handy-Joystick; inp.analog): fast direkt
    yawMax: 4.2,             // größte Drehrate in rad/s
    minRadius: 0.6,          // kleinster Wendekreis (Radius) in Wagenlängen: bis zu diesem Tempo dreht das Auto proportional zum Tempo
    yawHighSpeedCut: 0.5,    // tempoabhängige Lenkung: bei Höchsttempo so viel weniger Drehrate (v7.10: 0.18 → 0.5; vorher Schlangenlinien)
    yawCutPow: 1.5,          // Verlauf der Abnahme über dem Tempo (> 1: bei mittlerem Tempo bleibt die Lenkung fast voll)
    steerExpo: 0.35,         // analoge Eingabe: um die Mitte feinfühliger, je schneller desto mehr (0 = linear); voller Einschlag bleibt voll
    yawResp: 12,             // wie schnell die Drehrate dem Ziel folgt (1/s); Stöße klingen damit ab
    gripSteer: 0.25,         // Anteil der Lenkung, der bei wenig Haftung verloren geht

    // Antrieb
    accel: 1.7,              // Beschleunigung in vmax/s
    reverseBoost: 2.5,       // Gas beim Rückwärtsrollen bremst kräftiger ab
    brake: 3.0,              // Bremsverzögerung in vmax/s
    reverseMax: 0.4,         // Höchsttempo rückwärts
    reverseAccel: 0.7,       // Rückwärts-Beschleunigung (Anteil von accel)
    rollDrag: 0.7,           // Ausrollen ohne Gas (1/s); Rasen: grassDrag
    topPull: 3,              // wie hart über dem Höchsttempo abgeregelt wird (1/s), z. B. beim Auffahren auf Rasen
    thrCurve: 3,             // Gas bestimmt das Tempo: Zieltempo = Höchsttempo · Gas^(1/thrCurve) (Halbgas ≈ 80 %); Schub fällt zum Ziel hin ab
    boostTop: 1.25, boostAcc: 1.5, boostTime: 0.9,

    // Untergrund
    grassTop: 0.55, grassAcc: 0.6, grassGrip: 0.6, grassDrag: 1.8,

    // Reifen / Seitenführung
    latForce: 2.9,           // größte Querbeschleunigung in vmax/s (bei voller Haftung)
    latDamp: 1.5,            // zusätzliche Dämpfung der Querbewegung (1/s)
    tireGripMin: 0.22,       // Haftung mit abgefahrenen Reifen
    tireGood: 0.35,          // bis zu diesem Restprofil volle Haftung
    dmgTopLoss: 0.35,        // Höchsttempo-Verlust bei vollem Schaden

    // Drift
    driftSlip: 0.14, driftMinSpeed: 0.35, driftEvent: 0.12, driftBoostMin: 0.55, driftEndGap: 0.08,

    // Bande
    wallRestitution: 0.3,    // wie stark das Auto von der Bande abprallt (0 = gar nicht, 1 = voll)
    wallFriction: 0.08,      // Tempoverlust entlang der Bande je Stoß (Anteil)
    wallSpin: 3,             // Drehimpuls bei schrägem Anprall
    wallAlign: 6,            // richtet das Auto beim Schrammen an der Bande aus (1/s)
    wallDamage: 0.26, hitEvent: 0.15, hitFfb: 0.08, hitSparks: 0.25,
  };

  const clamp = (v, a, b) => v < a ? a : v > b ? b : v;
  const sgn = v => v < 0 ? -1 : 1;

  // 1. Untergrund
  function surface(c, inp, W) {
    const s = W.surf(c.x, c.y), grass = s === 1;
    const dmgF = W.dmgOn ? 1 - P.dmgTopLoss * Math.min(1, c.dmg || 0) : 1, tireF = W.tireOn ? ((c.tire != null ? c.tire : 1)) : 1;
    const tg = clamp(tireF / P.tireGood, 0, 1), boost = c.boost > 0;
    return {
      s, grass,
      top: W.vmax * (grass ? P.grassTop : 1) * dmgF * (c.bot ? (c.skill || 1) : 1) * (boost ? P.boostTop : 1),
      acc: W.vmax * P.accel * (grass ? P.grassAcc : 1) * (boost ? P.boostAcc : 1),
      grip: (grass ? P.grassGrip : 1) * (P.tireGripMin + (1 - P.tireGripMin) * tg * tg),
    };
  }

  // 2. Lenkung: Lenkwinkel c.st → Drehrate c.w; im Stand keine Drehung, bei wenig Tempo fester Wendekreis
  function steer(c, inp, dt, S, W) {
    c.st = (c.st || 0) + ((inp.steer || 0) - (c.st || 0)) * Math.min(1, (inp.analog ? P.steerRespAnalog : P.steerResp) * dt);
    const f = [Math.cos(c.a), Math.sin(c.a)], vf = c.vx * f[0] + c.vy * f[1], spd = Math.abs(vf);
    const fr = clamp(spd / W.vmax, 0, 1);
    const ramp = clamp(spd / (P.yawMax * P.minRadius * W.carL), 0, 1) * (1 - P.yawHighSpeedCut * Math.pow(fr, P.yawCutPow));
    // Lenkrad/Stick: kleine Ausschläge wirken bei Tempo schwächer (kein Zittern/Pendeln), großer Ausschlag bleibt voll
    const e = inp.analog ? P.steerExpo * fr : 0, st = c.st * (1 - e + e * c.st * c.st);
    const wT = st * P.yawMax * ramp * (vf < 0 ? -1 : 1) * (1 - P.gripSteer + P.gripSteer * S.grip);
    c.w = (c.w || 0) + (wT - (c.w || 0)) * Math.min(1, P.yawResp * dt);
    const na = c.a + c.w * dt;
    if (W.free(c, c.x, c.y, na)) c.a = na;      // nie in eine Bande hineindrehen (sonst klemmt das Auto fest)
    else c.w *= 0.3;
  }

  // 3. Antrieb: liefert die neue Längsgeschwindigkeit
  function drive(c, inp, dt, S, W, vf) {
    const thr = c.done ? 0 : (inp.thr || 0), brk = c.done ? 0 : (inp.brk || 0), v0 = vf;
    // Schub fällt zum Höchsttempo hin ab (vorher voller Schub gegen eine schwache Abregelung: Vollgas ergab bis zu 157 % Tempo,
    // Aufzeichnung vom 01.01.2027). Teilgas hat ein eigenes, niedrigeres Zieltempo; darüber rollt das Auto sanft aus.
    if (thr) {
      if (vf < 0) vf += S.acc * thr * dt * P.reverseBoost;
      else {
        const push = thr - Math.pow(clamp(vf / S.top, 0, 2), P.thrCurve);
        if (push > 0) vf += S.acc * push * dt;
        else if (!brk) vf *= 1 - Math.min(1, (S.grass ? P.grassDrag : P.rollDrag) * (1 - thr) * dt);
      }
    }
    if (brk) { if (vf > 2) vf = Math.max(0, vf - W.vmax * P.brake * brk * dt); else vf = Math.max(-W.vmax * P.reverseMax, vf - S.acc * P.reverseAccel * brk * dt); }
    if ((!thr && !brk) || c.done) vf *= 1 - Math.min(1, (c.done ? 1.4 : S.grass ? P.grassDrag : P.rollDrag) * dt);
    if (vf > S.top) vf -= (vf - S.top) * Math.min(1, P.topPull * dt);
    c.accN = (c.accN || 0) + ((vf - v0) / Math.max(dt, 1e-4) / (W.vmax * P.accel) - (c.accN || 0)) * Math.min(1, 10 * dt);
    return vf;
  }

  // 4. Reifen: Querbewegung begrenzen (Rutschen), Drift und Boost, Verschleiß, Bremsspuren
  function tires(c, inp, dt, S, W, f, r, vf, vl) {
    const latMax = W.vmax * P.latForce * S.grip * dt;
    vl -= sgn(vl) * Math.min(Math.abs(vl), latMax); vl *= Math.exp(-P.latDamp * S.grip * dt);
    c.slip = Math.abs(vl) / W.vmax; c.slipS = vl / W.vmax;
    if (c.boost > 0) c.boost -= dt;
    if (S.s === 2 && c.slip > P.driftSlip && Math.abs(vf) > W.vmax * P.driftMinSpeed) {
      c.drift = (c.drift || 0) + dt; c.driftOff = 0;
      if (c.drift > P.driftEvent && c.drift - dt <= P.driftEvent) W.event('drift', c, 1);
      c.dPuff = (c.dPuff || 0) - dt; if (c.dPuff <= 0) { c.dPuff = 0.05; W.puff(c, c.x - f[0] * W.carL * 0.45, c.y - f[1] * W.carL * 0.45); }
    } else if (c.drift > 0) {
      c.driftOff = (c.driftOff || 0) + dt;
      if (c.driftOff > P.driftEndGap) { if (c.drift > P.driftBoostMin && !c.done) { c.boost = P.boostTime; W.event('boost', c, 1); } c.drift = 0; }
    }
    const v = Math.hypot(vf, vl), dist = v * dt;
    if (W.tireOn && dist > 0) c.tire = Math.max(0, (c.tire != null ? c.tire : 1) - dist * (S.grass ? 3.2 : 1) * (1 + 0.5 * Math.abs(c.st || 0) * clamp(Math.abs(vf) / W.vmax, 0, 1) + 2 * c.slip) / (W.lapLen * 4));
    const skid = S.s === 2 && (c.slip > 0.2 || ((inp.brk || 0) && vf > W.vmax * 0.5));
    const pts = skid ? [[c.x - f[0] * W.carL * 0.3 + r[0] * W.carW * 0.42, c.y - f[1] * W.carL * 0.3 + r[1] * W.carW * 0.42],
                        [c.x - f[0] * W.carL * 0.3 - r[0] * W.carW * 0.42, c.y - f[1] * W.carL * 0.3 - r[1] * W.carW * 0.42]] : null;
    if (pts && c.lastSkid) W.skid(c, c.lastSkid, Math.min(1, c.slip * 2 + 0.25));
    c.lastSkid = pts;
    return vl;
  }

  // Normale der Bande an (x, y): Mittel der Richtungen, in denen es nicht weitergeht (zeigt von der Bande weg)
  function wallNormal(c, x, y, W) {
    let sx = 0, sy = 0; const rr = W.carL * 0.7;
    for (let k = 0; k < 16; k++) { const a = k / 16 * Math.PI * 2, dx = Math.cos(a), dy = Math.sin(a); if (!W.free(c, x + dx * rr * 0.5, y + dy * rr * 0.5, c.a) || W.surf(x + dx * rr, y + dy * rr) === 0) { sx += dx; sy += dy; } }
    const l = Math.hypot(sx, sy); if (l > 0) return [-sx / l, -sy / l];
    const v = Math.hypot(c.vx, c.vy) || 1; return [-c.vx / v, -c.vy / v];
  }

  // 5. Bewegen mit Bande
  function move(c, dt, W) {
    const nx = c.x + c.vx * dt, ny = c.y + c.vy * dt;
    if (W.free(c, nx, ny, c.a)) { c.x = nx; c.y = ny; c.wall = Math.max(0, (c.wall || 0) - dt); return; }
    const n = wallNormal(c, nx, ny, W), vn = c.vx * n[0] + c.vy * n[1], f = [Math.cos(c.a), Math.sin(c.a)];
    if (vn < 0) {
      const imp = -vn / W.vmax, side = sgn(f[0] * n[1] - f[1] * n[0]);
      c.vx -= n[0] * vn * (1 + P.wallRestitution); c.vy -= n[1] * vn * (1 + P.wallRestitution);   // Normalanteil umkehren (gedämpft)
      const k = 1 - P.wallFriction * Math.min(1, imp * 4); c.vx *= k; c.vy *= k;                 // Tangente bleibt fast erhalten
      c.w = (c.w || 0) + side * imp * P.wallSpin;
      if (imp > P.hitFfb) W.ffb(c, side, 0.35 + imp * 1.6);
      if (W.dmgOn && imp > 0.18) c.dmg = Math.min(1, (c.dmg || 0) + (imp - 0.1) * P.wallDamage);
      if (imp > P.hitEvent) W.event('hit', c, imp);
      if (imp > P.hitSparks) W.sparks(nx, ny);
    }
    // an der Bande entlanggleiten: Bewegung ohne den Normalanteil versuchen
    const t = [-n[1], n[0]], vt = c.vx * t[0] + c.vy * t[1];
    const sx = c.x + t[0] * vt * dt, sy = c.y + t[1] * vt * dt;
    if (W.free(c, sx, sy, c.a)) { c.x = sx; c.y = sy; }
    // beim Schrammen die Nase entlang der Bande ausrichten – so fährt man weiter statt hängenzubleiben
    const along = sgn(f[0] * t[0] + f[1] * t[1]), ta = Math.atan2(t[1] * along, t[0] * along);
    let da = ta - c.a; while (da > Math.PI) da -= Math.PI * 2; while (da < -Math.PI) da += Math.PI * 2;
    if (Math.abs(da) < 1.2) { const na = c.a + da * Math.min(1, P.wallAlign * dt); if (W.free(c, c.x, c.y, na)) c.a = na; }
    c.wall = (c.wall || 0) + dt; c.lastSkid = null;
    unstick(c, W, n);
  }

  // steckt das Auto in der Bande (z. B. nach einem Stoß durch ein anderes Auto), schrittweise herausschieben
  function unstick(c, W, n) {
    if (W.free(c, c.x, c.y, c.a)) return;
    n = n || wallNormal(c, c.x, c.y, W);
    for (let k = 1; k <= 12; k++) { const d = k * W.carL * 0.04, x = c.x + n[0] * d, y = c.y + n[1] * d; if (W.free(c, x, y, c.a)) { c.x = x; c.y = y; return; } }
  }

  function stepOnce(c, inp, dt, W) {
    const S = surface(c, inp, W);
    steer(c, inp, dt, S, W);
    const f = [Math.cos(c.a), Math.sin(c.a)], r = [-f[1], f[0]];
    let vf = c.vx * f[0] + c.vy * f[1], vl = c.vx * r[0] + c.vy * r[1];
    vf = drive(c, inp, dt, S, W, vf);
    vl = tires(c, inp, dt, S, W, f, r, vf, vl);
    c.vx = f[0] * vf + r[0] * vl; c.vy = f[1] * vf + r[1] * vl;
    move(c, dt, W);
  }

  function step(c, inp, dt, W) {
    const n = Math.max(1, Math.ceil(dt / P.maxStep - 1e-6)), h = dt / n;
    for (let i = 0; i < n; i++) stepOnce(c, inp, h, W);
  }

  const DRIVE = { P, step, stepOnce, surface, steer, drive, tires, move, unstick, wallNormal };
  root.DRIVE = DRIVE;
  if (typeof module !== 'undefined' && module.exports) module.exports = DRIVE;
})(typeof window !== 'undefined' ? window : globalThis);
