# ObstacleRacer

> Zentrales Projektgedächtnis. Eine neue Session muss allein mit dieser Datei weiterarbeiten können.
> Aufbau: erst **Arbeitsweise** (wie man hier baut, testet, veröffentlicht), dann **was das Spiel kann**, dann **wie es gebaut ist**,
> am Ende **Entscheidungen, Versionen, offene Punkte**. Aktueller Stand: **Version 7.29** (2027-01-02).

- Spielen im Browser: https://flo199213.github.io/ObstacleRacer/ (GitHub Pages, Branch `main`, Wurzelordner)
- Vorschau als Artifact (am Handy testbar): https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe
- Repo: `flo199213/ObstacleRacer` (öffentlich)

---

## 1. Projektziel
Ein Rennspiel für die **Projektion mit einem Beamer** auf einen Tisch oder Boden. Echte Gegenstände liegen als Hindernisse auf der Fläche.
In der App werden sie als Formen nachgebildet, die **schwarz** bleiben (kein Licht auf den Gegenständen). Per Knopfdruck entsteht um sie
herum eine zufällige, spielbare **2D-Rennstrecke von oben im Comic-Stil**. Gefahren wird mit Tastatur, Gamepads, einem selbst gebauten
Bluetooth-Lenkrad oder Handys als Controller (WebRTC). Native App-Hüllen bringen das Spiel auf Android TV (Beamer), Android, Windows,
iOS und Samsung-TV, ohne dass sie je neu installiert werden müssen.

---

## 2. Arbeitsweise (für jede Session)
**Regeln des Nutzers** (stehen auch in `CLAUDE.md`): auf Deutsch antworten; nur auf `main` arbeiten, direkt committen und pushen;
diese README zu Beginn lesen und nach jedem Arbeitsschritt aktualisieren, committen, pushen.

**Nach jeder Änderung an Web-Dateien** (`*.html`, `*.js`, `fonts/…`):
1. `python3 tools/make_manifest.py` (erzeugt `manifest.json` für die App-Updates; `--check` prüft nur).
2. Hüllen neu bauen, damit die mitgelieferte Offline-Kopie aktuell ist (siehe 2.2).
3. Commit + Push auf `main` (Commit-Autor `Claude <noreply@anthropic.com>`).
4. Artifact neu veröffentlichen (siehe 2.3) und die Versionszeile dort in dieser README nachtragen, erneut committen/pushen.

### 2.1 Tests
- **Prüfstand Fahrphysik:** `node tools/drive_test.js [vergleich.js]` – 15 Prüfungen ohne Browser. Vor und nach jeder Änderung an `drive.js`.
- **Browser-Tests** mit Playwright (vorinstalliert; `NODE_PATH=$(npm root -g) node test.js`). Seite über
  `python3 -m http.server 8790` im Repo-Ordner ausliefern. Mehrspieler-Tests brauchen einen lokalen PeerServer
  (`npx peerjs --port 9000 --host 127.0.0.1`, Seite mit `?peer=127.0.0.1:9000`, Chromium mit `--disable-features=WebRtcHideLocalIpsWithMdns`).
  Handys quer emulieren (915×412), sonst deckt der Hinweis „Bitte quer halten“ alles ab.
  **Die Testskripte liegen nicht im Repo** (sie lagen im Session-Scratchpad und sind verloren); bei Bedarf neu schreiben. Bewährte Prüfungen:
  Bot-Rennen bis Ziel ohne Seitenfehler; Überlagerungsprüfung (6 Bildgrößen × 5 Hindernislagen, Bedienelemente/Fenster dürfen sich nicht
  überdecken); Handy-Beitritt + Steuerung + Vibration (Spion auf `navigator.vibrate`); Gamepad-Nachbildung über `navigator.getGamepads`
  + localStorage `obstacleracer.pads`; Lenkrad über nachgebildetes Web-Bluetooth bzw. nachgebildete Hülle (`ObstacleShell.ble*`);
  Boxengasse (Bot mit Schaden > 0,7 muss `pitDone` erreichen).
- `window.ObstacleRacer` stellt für Tests u. a. bereit: `state`, `race`, `generateTrack`, `startRace`, `endRace`, `raceStep(dt)`,
  `renderRace`, `syncPiece`, `passable`, `carFree`, `surfAt`, `save`, `NET`, `REC`, `openCtrlDialog`, `ctrlOptions`.
  Achtung: Ein Teil von `index.html` liegt in einem Block; dort deklarierte `const`/`async function` sind außen unsichtbar
  (deshalb z. B. `window.psRequest`, `window.PSHID`).
- Windows-Updater: `cd apps/windows/tests && dotnet run` (19 Prüfungen). Android-Updater: `bash apps/android-common/test/run-tests.sh` (27).

### 2.2 Bauen der Hüllen
```
export ANDROID_HOME=<Ordner für das Android-SDK>   # build-apk.sh lädt build-tools 36 + Plattform 34 einmalig
apps/android-tv/build.sh; apps/android-phone/build.sh; apps/windows/build.sh; apps/samsung-tv/build.sh
```
- **Android-Signaturschlüssel** `~/.obstacleracer/release.jks` (Passwort `obstacleracer`, Alias `obstacleracer`), **nicht im Repo**.
  Nur mit demselben Schlüssel installiert ein Update über die alte App (sonst deinstallieren → Strecken weg).
- `versionCode`/`versionName` in `apps/android-*/app.properties` nur erhöhen, wenn sich die Hülle selbst ändert.
- iOS lässt sich hier nicht bauen (kein Swift/Xcode); Samsung-`.wgt` muss der Nutzer mit seinem Zertifikat signieren.

### 2.3 Artifact neu veröffentlichen
`publish_files` (Patch-Modus) mit Slug `42a551e6-7b12-4ec1-9488-0230a6b8444d`, `shared_live: "public"`, `artifact_title: "ObstacleRacer"`,
geänderte Dateien (meist `index.html`, `manifest.json`). **Zuletzt Version `1798897673-e553` (v7.29).** Im Artifact sind Downloads
gesperrt; die App-Empfehlung erscheint dort deshalb nicht.

### 2.4 Browser-Kompatibilität (wichtig für Fernseher)
Samsung-Fernseher haben alte Chromium-Versionen (Tizen 5.0 = 63, 5.5 = 69, 6.0 = 76, 6.5 = 85). Bis v7.22 stand ein `??` im Code:
Chromium < 80 verwirft dann das **ganze** Skript → schwarzes Bild mit leerem Vollbild-Knopf. Regeln seit v7.23:
- JavaScript höchstens ES2018: kein `??`, kein `?.`, kein `??=`/`||=`; keine APIs jünger als Chromium 63 (z. B. `.at()`, `replaceAll`,
  `structuredClone`); `flat`/`flatMap` werden am Anfang von `index.html` nachgerüstet.
- CSS: kein `inset` (top/right/bottom/left schreiben); vor jedes `clamp()`/`min()`/`max()` einen festen Ersatzwert
  (`font-size:22px;font-size:clamp(…)`), sonst fällt die Angabe weg. `gap` bei Flexbox fehlt unter Chromium 84 (nur Optik).
  `conic-gradient` erst ab Chromium 69 → Ersatz aus `linear-gradient` davor (Zielflaggen-Streifen des Startmenüs). Unbekannte Pseudoklassen
  wie `:focus-visible` (ab 86) nie mit anderen Selektoren in eine Liste schreiben – sonst fällt die ganze Regel weg (z. B. Hover am TV).
- Fremdbibliotheken einmal herunterrechnen: `npx esbuild datei.js --target=chrome63 --minify --legal-comments=inline` (so bei `peerjs.min.js`, `jsQR.min.js`).
- `python3 tools/make_manifest.py` warnt bei `??`, `?.` und `inset`.
- Test mit alten Chromium-Versionen: Snapshots von `storage.googleapis.com/chromium-browser-snapshots/Linux_x64/<rev>/chrome-linux.zip`
  (r508578 = Chromium 63, braucht `libgconf-2-4` aus Ubuntu 22.04 per `dpkg -x` + `LD_LIBRARY_PATH`; r665006 = Chromium 76).
  Playwright spricht deren Protokoll nicht: über rohes CDP steuern (WebSocket, `Runtime.evaluate`, `Page.captureScreenshot`) oder
  `chrome --headless --screenshot=… --virtual-time-budget=4000 URL`.

### 2.5 Grundsatz App-Hüllen (Vorgabe des Nutzers)
Hüllen werden **einmal** installiert und nie wieder. Alles Verhalten steckt in der Web-App und kommt per Update. Neue Hüllen-Funktionen
nur als **allgemeine, abwärtskompatible Bausteine** (Tasten, Touch, Bluetooth LE, Vibration, Datei speichern …); die Web-App prüft mit
`typeof ObstacleShell.x === 'function'`. Ist ein Hüllen-Update unvermeidbar, dem Nutzer ehrlich sagen, warum.

---

## 3. Funktionsumfang (Stand 7.29)

### 3.1 Einrichten
- **Plattform:** reine Browser-App, Hauptdatei `index.html` (Vanilla JS, Canvas 2D, keine Build-Schritte), läuft offline und am Handy.
- **Start:** Startmenü mit „Neues Spiel starten“ (dieses Gerät ist der Beamer/Host), „Spiel beitreten“ (Handy als Controller) und
  „📖 Anleitung“. Danach ist der Bildschirm **schwarz**; nur wenn gar nichts da ist, erscheint mittig „Jetzt loslegen“.
  Im Browser empfiehlt das Startmenü je Betriebssystem die passende App mit Direkt-Download (siehe 3.8).
- **Menü:** langes Drücken (~550 ms) auf freie Fläche, am Desktop auch Rechtsklick.
- **Hindernisse** (PowerPoint-artig, mit dem Finger): Rechteck, Abgerundet, Kreis, Ellipse, Dreieck, rechtwinkliges Dreieck, Raute, Trapez,
  Parallelogramm, Fünfeck, Sechseck, Stern, Kreuz, L-Form, Halbkreis, Freiform (Punkte tippen oder zeichnen). Antippen wählt, Ziehen
  verschiebt, 8 Griffe skalieren, Drehgriff rastet in 15°-Schritten, zwei Finger skalieren/drehen, Freiform-Punkte verschiebbar.
  Langes Drücken auf eine Form: Duplizieren, Form ändern, Drehung zurücksetzen, Nach vorne, Löschen. Hindernisse werden immer zuletzt
  und schwarz gezeichnet.
- **Feste Streckenteile** (Reiter „Streckenteile“ im Menü „Hinzufügen“), Größe fest in Einheiten der Standardbreite:
  Gerade, Kurze Gerade, Kurve 45°, Kurve 90°, Kehre 180°, S-Kurve (spiegelbar), **Brücke** (Achterschleife mit Überführung, höchstens eine),
  **Kuppe** (nur Optik), **Start/Ziel** (Lage und Fahrtrichtung, höchstens eins), **Boxengasse** (spiegelbar, feste Richtung, Garagen,
  Trennmauer). Teile mit Richtung haben „Fahrtrichtung umkehren“. Teile **rasten ein**, wenn Enden nahe beieinander liegen
  (< 0,8 u, < 40°); fast verbundene werden gemeldet. Jede Teiländerung verwirft die Strecke.
- **Live-Prüfung:** Liegt ein Teil zu nah an Rand/Hindernis, wird schon beim Schieben rot gestrichelt gezeigt, wo die Strecke verliefe
  (Fahrbahnkanten, Verlängerung, ggf. engste 90°-Anschlusskurven). Nach einer gescheiterten Generierung: bester Versuch rot gestrichelt,
  zu enge Stellen dick. Der Rasen fester Teile darf über Rand/Hindernisse ragen (wird beim Generieren je Seite gekürzt).
- **Strecke generieren:** geschlossener, glatter Rundkurs um die Hindernisse und durch alle Teile; Standardbreite, schmaler nur wo nötig;
  keine Knicke (auch Innenkanten, Übergänge); Mindestlänge; nutzt die Fläche. Einstellungen: **Größe** Klein/Mittel/Groß,
  **Schwierigkeit** Leicht/Mittel/Schwer (Kurvenzahl), **Maßstab** 15–160 %. Scheitert die Suche, Fehlermeldung.
- **Wiesen zwischen nahen Abschnitten werden geteilt** (`fixGrass`): Reicht der Rasen in den Bereich eines anderen Abschnitts, endet er
  auf halber Strecke; beide behalten ihren Teil. Ganz weg nur bei Fahrbahn an Fahrbahn (Rest < 0,1 Breite); an Hindernissen kürzt der
  Generator. So fährt man sich auf engen Strecken nicht fest.
- **„Strecke von Hand zeichnen“:** geschlossene Linie = Verlauf und Richtung, offene Linien = Wegstücke. Leiste mit Zurück/Löschen/Fertig
  (wird beim Zeichnen durchlässig). Gespeichert; „Handzeichnung löschen“.
- **„Richtung umkehren“** dreht Strecke, Teile mit Richtung und Handzeichnung.
- **Startaufstellung** nie auf Brücke, Kuppe oder Boxengasse; Autos stehen sauber in ihren Kästchen hinter der Linie (`gridSlot`).
- **Bildgröße:** Objekte/Strecke behalten ihre Bezugsgröße. Passt alles auf den Bildschirm, gilt der ganze Bildschirm als Fläche; sonst
  wird proportional eingepasst (Rand schwarz, im Bearbeiten-Modus weiß gestrichelter Rahmen). Formatwechsel erweitert die Kernfläche.
- **Modi:** Bearbeitungsmodus (Konturen, Griffe) und Projektionsmodus (nur Strecke + schwarze Objekte). Rennstart schaltet in den
  Projektionsmodus. Mauszeiger verschwindet im Browser nach 2,5 s ohne Bewegung (Windows-App: immer sichtbar).
- **Vollbild-Knopf** oben rechts in allen Modi; verweigert der Browser, erklärt ein Fenster warum (iPhone: nur Videos; eingebettet ohne
  Freigabe; sonst allgemein) mit technischer Zeile.
- **Keine Überlagerungen:** Code, QR-Code, Rennen-Knopf, Vollbild-Knopf, Hindernisse, Teile, Fahrbahn und Fenster überdecken sich nicht
  (Fenster suchen sich mit `placePopup()` einen freien Platz; nur das Kontextmenü darf überdecken). Code/QR und Rennen-Knopf weichen
  einzeln an den nächsten freien Rand aus; der Generator lässt sie frei.
- **Sichere Fläche:** nichts hinter Kamera-Aussparung oder runden Ecken (`SA`, `safeArea()`).

### 3.2 Rennen
- **Lobby** (Knopf „🏁 Rennen“): Fahrer (bis 6 lokal, 12 gesamt; Farbe, Name, Steuerung als durchschaltbares Icon), Runden 1–20,
  Bots 0–8, Bot-Stärke Leicht/Mittel/Schwer, Regeln **Schießen & Öl** (an/aus; aus = keine Geschenke, keine Munitionsanzeige, am Handy keine Feuer-/Ablegen-Knöpfe), Schaden, Reifen, Boxenstopp-Dauer 1–20 s (Standard 1 s), Totalschaden-Dauer 1–30 s (Standard 3 s; ältere gespeicherte Standardwerte 4 s/5 s werden einmalig umgestellt, eigene Werte bleiben).
  **Ohne Boxengasse sind Schaden und Reifen aus.** „🎮 Controller verbinden“ (ein Dialog für Lenkräder und Gamepads).
  „Aufzeichnen“ nur im **Diagnosemodus** (3.7).
- **Anzeige:** Zeit, Runden, Platzierung; liegt auf freier Fläche und verkleinert sich stufenweise (voll → kompakt → mini → nur ✕).
  Ton- und ✕-Knopf im Kopf; Escape beendet. Countdown mit Startampel.
- **Fahrbahn:** Autos fahren auf Straße, Rasen und Boxengasse; sonst Bande (auch Boxenmauer). **Korridore** verhindern Abkürzungen über
  den Rasen zu einem anderen Abschnitt und an der Brücke.
- **Fahrgefühl** (Vorbild klassische Top-down-Racer): sofortiges Anfahren, direktes Einlenken, Lenkung erst beim Rollen (Bogen wie ein
  Auto), tempoabhängig ruhiger, leichtes Driften bei Vollgas, federnde Banden ohne Kleben, Zusammenstöße mit Wegdrehen.
  Rasen: langsamer, weniger Haftung, mehr Reifenverschleiß. Höchsttempo wächst mit dem Geradenanteil und der längsten Geraden der Strecke (bis +50 %).
  **Drift-Boost:** > 0,55 s Drift → 0,9 s Boost (+25 % Tempo, Auspuffflamme).
- **Schaden/Reifen:** Dach als Schadensanzeige (gelb/orange/rot), Risse, Rauch ab 60 %. Reifen < 25 %: Auto blinkt; abgefahrene Reifen
  rutschen in Kurven. **Totalschaden:** Auto raucht die eingestellte Zeit, danach ist es wieder ganz heil (Reifen bleiben, wie sie sind).
  **Boxenstopp mit Autopilot:** Am Knick zur Geraden der Boxengasse übernimmt das Spiel: Das Auto rollt zum hintersten freien Platz vor
  einer Garage (4 Plätze; sind alle belegt, wartet es am Knick), wird mit dem Fortschrittsring repariert (Schaden und Reifen), rollt zum
  Knick am Ende der Geraden und wird dort mit 35 % Tempo wieder übergeben. Nur wenn Schaden oder Reifen an sind; sonst ist die Gasse eine normale Fahrspur.
  Schaden entsteht seit v7.19 etwas langsamer (Bande 0,26 statt 0,3, Auto gegen Auto 0,1 statt 0,12).
- **Schießen und Öl** (alle Steuerungen, Belegung in 3.3):
  - 5 Schuss, 1 Schuss je 4 s nachgeladen. Das Geschoss kommt vorne aus dem Auto, prallt bis zu 6-mal an Banden/Hindernissen/Korridoren
    ab (je Abpraller winziger Zufallswinkel ±2°, `WPN.bounceJit`) und schlägt beim 7. Kontakt ein, außer es trifft vorher ein Auto.
  - **Ölflecken** nur mit Vorrat (max. 3) aus **Geschenken**: goldene, leuchtende, hüpfende Pakete, alle 7–14 s zufällig auf der Fahrbahn
    (max. 3, nach 22 s weg). Fleck hält 30 s.
  - **Getroffen oder Öl:** Auto dreht sich 1,6 s schnell um den Mittelpunkt (2 Umdrehungen), behält seine Bewegungsrichtung und endet
    im Ausgangswinkel ± 10°. Keine Eingaben währenddessen.
  - Anzeige am Spielerauto: 5 Punkte Munition (nächster füllt sich), Öltropfen für den Vorrat.
- **Bots:** fahren selbstständig, auch in die Box (Schaden > 0,7 oder Reifen < 0,25), schießen selten, legen Öl, wenn jemand dicht folgt.
  Stärke Leicht/Mittel/Schwer; bei Leicht/Mittel Gummiband, damit es knapp bleibt.
- **Rennende:** wenn alle Menschen im Ziel sind (ohne Menschen: alle Autos), spätestens 25 s nach dem Sieger. Comic-Siegerbild in der
  größten hindernisfreien Fläche, danach „Nochmal!“ / „Fertig“.
- **Sound** (alles synthetisiert): dynamische Musik als Hauptebene (Intensität nach Rennnähe, letzte Runde schneller), Motoren als Textur
  (Vierzylinder mit 4 Gängen, nur 2–3 laut), Ereignis-Sounds im Stereobild (Drift, Kollision, Boost, Überholen, Runde, Ziel, Start,
  Schuss, Abpraller, Einschlag, Dreher, Öl, Geschenk). Jedes Ereignis ist zugleich sichtbar (Partikel, Ringe, Text-Pops).

### 3.3 Steuerungen und Feedback
| Steuerung | Lenken | Gas / Bremse | Schießen / Ablegen | Feedback |
|---|---|---|---|---|
| Tastatur 1 | A / D | W / S | Strg links / Shift links | – |
| Tastatur 2 | ← / → | ↑ / ↓ | Strg rechts / Shift rechts | – |
| Gamepad (PlayStation-Profil) | linker Stick (analog), Steuerkreuz | R2 / L2 stufenlos, Steuerkreuz ↑/↓ | ✕ / ○ | Vibration (zwei Motoren) |
| Lenkrad (Bluetooth, Eigenbau) | max. Winkel des Lenkrads (≤ 90°, Mini-Lenkrad ±50°) = voller Einschlag; eingeschränkt schon bei ±30° | Abzug ziehen / drücken | Taster A / B | Force Feedback |
| Handy – Joysticks (Standard) | linker Joystick | rechter Joystick hoch / runter | Knöpfe Feuer / Ablegen | Vibration |
| Handy – Tasten | ◀ ▶ | Gas / Bremse | Knöpfe Feuer / Ablegen | Vibration |

**Gleiche Voraussetzungen** (geprüft in v7.18; Unterschiede nur, wo die Bedienart sie erzwingt):
- **Lenkwinkel:** Jede Steuerung erreicht vollen Einschlag ±1. Tastatur/Tasten digital (mit Glättung), Stick, Lenkrad und Joystick analog
  (`analog: true`: ohne Tastatur-Glättung, feinere Mitte über `steerExpo`). Totzonen werden umgerechnet statt abgeschnitten (`dzMap`):
  Stick 0,15 innen / 0,95 außen, Lenkrad 1,5° (voll beim max. Winkel ≤ 90°, eingeschränkt bei 30°), Handy-Joystick 12 %.
- **Gas:** überall linear 0…1 (Tasten = voll); das Auto fährt Höchsttempo·Gas^(1/3).
- **Bremse/Rückwärts:** eine Kennlinie für alle Menschen `brkH(v) = 0,65·v^1,7` (halb ≈ 0,2, voll 0,65 ≈ Stopp aus Höchsttempo in 0,5 s).
  Tasten zählen als voll durchgetreten. Bots bremsen unverändert mit 1.
- **Feedback an denselben Stellen:**

| Stelle | Lenkrad | Gamepad | Handy |
|---|---|---|---|
| Fahrbahn (nach Tempo) | Rubbeln 0,04–0,12, 18–60 Hz | schwach 0,012–0,04 | Pulse 14–20 ms alle 420–160 ms |
| Rasen | Rubbeln 0,2–0,55, 14 Hz | schwach 0,25–0,65 | Pulse 20–42 ms alle 45 ms |
| Rutschen/Drift | Gegenlenken + Rubbeln 38 Hz | schwach bis 0,7 | Pulse 17–36 ms alle 50 ms |
| Durchdrehende Räder | Rubbeln 55 Hz | schwach 0,15 | Pulse 14 ms alle 60 ms |
| Bande/Gegner leicht | Stoß (`ffbKick`) | stark, klingt ab | `bump` 14–34 ms |
| Bande/Gegner kräftig | Stoß | stark | `hit` 35–98 ms |
| Getroffen/Öl (Dreher) | Stoß + Rubbeln 22 Hz, leichtes Lenkrad | Stoß + schwach 0,5 | Muster + Pulse während des Drehens |
| Totalschaden | Schlag, dann schlaff + 8 Hz | Stoß + Rütteln | Pulse 42 ms alle 70 ms |
| Schuss, Öl ablegen, Geschenk, Boost, Überholen, Runde, letzte Runde, Ziel, Startampel | Rubbel-Impuls (`HAP`) | Impuls (`HAP`) | Muster (`VIB`) |

- **Gamepad-Vibration:** über `vibrationActuator` (Originale, Xbox) oder direkt per **WebHID** (DualShock 4 / DualSense inkl. Nachbauten,
  USB und Bluetooth). Das HID-Auswahlfenster kommt automatisch beim Verbinden, aber nur, wenn das Pad nicht selbst vibrieren kann.
- **Handy-Vibration:** Android-App (Hülle 4) immer; Android-Browser nur, wenn am Handy „Vibration beim Klingeln“ an ist (Android/Chrome,
  nicht änderbar); iPhone-Browser nie, iOS-App ab Hülle 2. Kein Schalter, keine Hinweise: geht, wo es geht.
- Nur ausdrücklich verbundene Gamepads zählen (Taste 1 s halten oder antippen im Dialog), damit Fernbedienungen nicht als Spieler gelten.
- Strg+W schließt im Rennen nicht den Tab (Keyboard-Lock im Vollbild, sonst Rückfrage).

### 3.4 Mehrspieler mit Handys (WebRTC)
- Host zeigt dauerhaft einen **6-Buchstaben-Code** mit Statuspunkt und einen kleinen **QR-Code** (antippen = groß). Beitreten per Code,
  `?join=CODE` oder „📷 QR-Code scannen“ (BarcodeDetector, sonst `jsQR`). Neuer Code bei jedem „Neues Spiel starten“.
- Handy-Spieler erscheinen in der Fahrerliste (kickbar). Warteraum am Handy: Name, Farbe, Fahrerliste, Steuerwahl Tasten/Joysticks,
  Verbindungsweg (WLAN direkt / Internet direkt / Relay).
- Wer während eines Rennens beitritt, schaut zu und fährt ab dem nächsten Rennen mit.
- **Handy im Rennen:** nur quer (Hinweis bei hochkant); mitfahrende Kamera mit tempoabhängigem Zoom; Anzeige Platz/Runde/Zeit/Schaden/
  Reifen; eigener Motorklang und Sounds (Ton-Knopf), Vibration, Wake Lock. **Falsche Richtung:** nach 1,5 s gegen die Fahrtrichtung
  blinkt ein rotes, durchsichtiges Overlay „⛔ Falsche Richtung!“ (plus Vibration).
- **Verbindungsprotokoll** (`NETLOG`, `netLog()`, `iceWatch()`): Browser/WebRTC des Spielgeräts, Vermittlung, jede Handy-Anfrage mit
  ICE-Zuständen und eigenen Verbindungswegen (host/srflx/relay). Klappt eine Anfrage nach 15 s nicht, meldet das Spielgerät es und zeigt das
  Protokoll im Rennen-Menü (sonst nur im Diagnosemodus); das Handy zeigt ab dem 2. Fehlversuch einen Hinweis mit ICE-Zustand. Auch in der Aufzeichnung (`netLog`).
- **Leichter Ton** (v7.27, Lobby „Ton“: Auto/Voll/Leicht, `state.race.sndQ` 0/1/2; Auto = leicht auf Fernsehern, `TV_UA` bzw.
  Hülle tv/tizen): AudioContext mit `latencyHint: 'balanced'`, 3 einfache Motorstimmen (`engVoiceLite`: Oszillator + Tiefpass) für die
  lautesten Autos, Motorwerte ~15×/s. Musik (v7.28) wird beim Rennstart offline in 3 Intensitätsstufen vorberechnet (`musPrerender`,
  je 4 Takte ≈ 7 s, `MUS_LV`) und als Schleifen überblendet (`musLoopsSet`, letzte Runde playbackRate 152/136) – keine Audio-Nodes
  mehr während des Rennens; bis dahin Sequenzer mit 0,4 s Vorlauf. Pegel leicht: Motoren 0,3, Musik 0,42 (gemessen Motor:Musik-RMS ≈ 0,7;
  voll ≈ 0,5, einfache Stimmen klingen dumpfer).
- **TV-Zeiger** (v7.27): Tizen meldet gehaltene Tasten als neue Drücke → gleiche Richtung setzt die Beschleunigung nicht zurück,
  Loslassen erst nach 120 ms; Tempo zeitbasiert (auch bei wenigen Bildern/s) und mit der Bildbreite skaliert.
  Kurzer Druck = fester Schritt von 12 px (bei 1920 px Breite), Dauerfahrt erst ab 300 ms Halten. Als Fortsetzung (Beschleunigung
  bleibt) gilt ein neuer Druck nur, wenn die Taste schon > 300 ms gehalten war – ein Doppelklick sind also zwei Schritte (v7.29).
  Siegeranimation: Rasterpunkte als ein Pfad (vorher Hunderte Einzel-Fills pro Bild).
- **WebRTC-Ausweichweg für alte Fernseher** (Inline-Skript vor `peerjs.min.js`, v7.26): Lehnt `setRemoteDescription` das Angebot ab
  (Samsung-TV meldete „Vermittlung: Fehler webrtc“, ICE blieb „new“), zweiter Versuch mit alter SDP-Schreibweise
  (`m=application … DTLS/SCTP 5000` + `a=sctpmap`, ohne `max-message-size`/`extmap-allow-mixed`/mDNS-Kandidaten). Die Antwort wird
  intern alt gesetzt, aber modern verschickt (`toJSON` am Antwortobjekt). Abgelehnte mDNS-Kandidaten (`….local`) werden übersprungen.
  Test: `?rtclegacy=1` erzwingt den Weg für Angebote (Chromium 63 + aktuelles Handy, mit und ohne mDNS: verbunden).
  Meldungen landen als „WebRTC: …“ im Verbindungsprotokoll; erste Protokollzeile zeigt Browser + User-Agent des Spielgeräts.
- Host ist die einzige Wahrheit; Handys verbinden sich selbst neu (auch nach Neuladen des Hosts) und bekommen ihr Auto zurück.
- Vermittlung über den öffentlichen PeerJS-Server (Internet nötig); eigener Server per `?peer=host:port`. STUN von Google, Rückfall TURN von PeerJS.

### 3.5 Lenkrad (Eigenbau „Mini-Lenkrad“)
ESP32-C3, Lenk-Poti, Abzug für Gas/Bremse, zwei Daumentaster, FFB-Motor. Verbindung über **Web Bluetooth** (Chrome/Edge; in den Apps über
den Bluetooth-Baustein der Hülle: Android ab 3, Windows ab 2). Mehrere Lenkräder möglich; „Mitte setzen“ und **Lenkung normal/eingeschränkt** je Lenkrad (Rennen-Menü, neben „Mitte setzen“; eingeschränkt = voller Einschlag schon bei ±30° statt beim max. Winkel, darüber passiert nichts mehr; gespeichert je Gerät in `obstacleracer.wsens`,
  auch auf `lenkrad.html` einstellbar; das Gegenlenken im Force Feedback wird im selben Verhältnis verkleinert); automatisches
Wiederverbinden. Gas/Bremse werden nach 300 ms ohne Meldung losgelassen, ein Wächter trennt nach 600 ms Stille und verbindet neu.
**Force Feedback:** Rückstellkraft (mit Tempo härter, leichter auf Rasen/abgefahrenen Reifen/beim Driften), Gegenlenken und feines
Rubbeln beim Rutschen, Rubbeln bei durchdrehenden Rädern und Rasen, Stöße bei Bande/Gegner, harter Schlag + schlaffes Lenkrad bei
Totalschaden, sachtes Fahrbahn-Rubbeln. Protokoll in Abschnitt 5.
Testseite `lenkrad.html` (aus dem Controller-Dialog „📈 Lenkrad-Test“): Kurven für Winkel/Gas/Bremse/Tasten/Meldungsabstand,
markiert Pausen und Sprünge, FFB-Schalter zum Eingrenzen, Speichern als JSON. Seit v7.21 zusätzlich: Auswahl „Lenkung normal/eingeschränkt“
(gleicher Speicher wie das Spiel), Spur „Am Auto“ (Lenkung, die im Spiel ankommt) mit gestrichelten Grenzen im Winkelbild, Tasten A/B als Lampen
mit Zähler und rohem Tasten-Byte, jeder Tastendruck mit Dauer im Protokoll (< 40 ms = „evtl. Störimpuls“), unbekannte Tasten-Bits werden gemeldet.
Spiel und Testseite lesen die Taste gleich (Bit 0 = A, Bit 1 = B). Verdacht bei „Schießen geht im Spiel nur ab und zu, im Test nie“: Die Taste selbst
kommt nicht an, und im Spiel lösen kurze Störimpulse (Force Feedback/Motor, siehe Lenkrad-Aussetzer) gelegentlich einen Schuss aus. Prüfen mit FFB „stark“.

### 3.6 Anleitung
`anleitung.html` (Knopf im Startmenü): Produktseiten-Stil, scrollgesteuerte Canvas-Animationen zu Hindernissen, Teilen, Generator,
Rennen, Handy und Steuerung. Einmaliger Stand (etwa Version 6.5); wird nicht automatisch nachgezogen.

### 3.7 Diagnose
- **Diagnosemodus:** 5× schnell auf die Überschrift „Rennen“ im Rennen-Menü tippen oder `?diag=1` (`?diag=0` aus); gespeichert
  (`obstacleracer.diag`). Nur dann gibt es den Schalter „Aufzeichnen“. Gedacht für Fehlersuche, nicht fürs normale Spielen.
- **Aufzeichnung** (`rec.js`): Lenkrad-Rohdaten, Eingaben, die beim Auto ankommen, Autozustand, Gamepad-Werte, Force Feedback,
  Ereignisse (Verbindungen, Abbrüche, lange Bilder, Handy-Vibrationsdiagnose `clientDiag`), Markierungen (F8, Lenkrad A+B).
  Gespeichert beim Verlassen des Rennens (Windows-App: Ordner `Aufzeichnungen` neben der exe, sonst Download).
  Auswertung: `node tools/rec_analyze.js <datei>` (Lenkrad-Takt/Pausen, Eingaben ohne Wirkung, Fahrverhalten, Umfeld der Markierungen).

### 3.8 Apps
| Gerät | Datei | Hülle |
|---|---|---|
| Android TV / Beamer (XGIMI Halo) | `apps/android-tv/dist/ObstacleRacer-AndroidTV.apk` | 4 (App 4.0, versionCode 6) |
| Android-Handy | `apps/android-phone/dist/ObstacleRacer-Android.apk` | 4 (App 4.0, versionCode 4) |
| Windows 10/11 | `apps/windows/dist/ObstacleRacer.exe` (eine portable Datei) | 2 (Dateiversion 2.1.0) |
| iPhone/iPad | nur auf einem Mac mit Xcode baubar | 2 |
| Samsung Smart TV (Tizen ≥ 5.0, Chromium ≥ 63; läuft beim Nutzer) | `apps/samsung-tv/dist/ObstacleRacer-SamsungTV-unsigniert.wgt` | Lader 1 |

- Leere Hülle im Vollbild; beim Start höchstens 4 s Update-Prüfung gegen GitHub Pages (nur geänderte Dateien), offline mitgelieferte Kopie.
  Dauert ein Update länger, gilt es beim nächsten Start („Update bereit – jetzt neu starten“).
- „⏻ App beenden“ in Startmenü und Menü (nicht iOS). Fernbedienungs-Bedienung am TV komplett in der Web-App (Zeiger, Rand-Scrollen,
  OK halten = langes Drücken, Doppel-OK = Greifen, Zurück, Menü-Taste = Pfeiltasten-Modus).
- **App-Empfehlung** im Browser-Startmenü: Android-Handy → APK, Android TV → TV-APK, Windows → exe (Direkt-Download von GitHub raw,
  neuer Tab, Kurzanleitung); iPhone: Hinweis „Zum Home-Bildschirm“ (keine Direktinstallation); sonst nichts. ✕ blendet dauerhaft aus.
  Nicht in Hüllen und nicht eingebettet (Artifact).
- Installationsanleitungen für den Nutzer: `apps/README.md`.

---

## 4. Aufbau und Technik

### 4.1 Dateien
| Datei | Inhalt |
|---|---|
| `index.html` | die ganze App (~4700 Zeilen), gegliedert mit `/* ---------- … ---------- */` |
| `drive.js` | Fahrphysik (`window.DRIVE`, auch in Node `require`-bar) |
| `rec.js` | Aufzeichnung (`window.REC`) |
| `bleshim.js` | baut `navigator.bluetooth` aus dem Bluetooth-Baustein der Hüllen nach, eigene fernbedienbare Geräteauswahl |
| `lenkrad.html` | Lenkrad-Testseite |
| `anleitung.html` | Anleitung |
| `peerjs.min.js`, `qrcode.min.js`, `jsQR.min.js` | mitgelieferte Bibliotheken (PeerJS, qrcode-generator 2.0.4 MIT, jsQR 1.4.0 Apache-2.0 nur bei Bedarf) |
| `fonts/` | Bangers-Schrift lokal (OFL) |
| `manifest.json` | Update-Manifest der Apps (erzeugt) |
| `tools/` | `make_manifest.py`, `drive_test.js` (Prüfstand), `rec_analyze.js`, `make_icons.py` (App-Symbole: Android adaptiv = `mipmap-anydpi-v26` + Vordergrund 70 % auf #0A0A0C; Samsung-TV volles Quadrat ohne Transparenz; iOS volles Quadrat; Windows abgerundet) |
| `apps/` | Hüllen: `android-common` (Java-Quellen, Build-Skript, Updater-Test), `android-tv`, `android-phone`, `windows` (C#), `ios` (Swift), `samsung-tv` (Tizen) |

**localStorage:** `obstacleracer.v1` (Zustand: Objekte, Strecke, Einstellungen, Rennen), `obstacleracer.pads` (verbundene Gamepads),
`obstacleracer.cmode2` (Handy-Steuerung, Standard Joysticks), `obstacleracer.csnd` (Ton am Handy), `obstacleracer.diag`, `obstacleracer.wsens` (Lenkrad-Empfindlichkeit je Gerät),
`obstacleracer.appHint`, `obstacleracer.code` (Host-Code), `obstacleracer.join` (letzter Beitritt); sessionStorage `obstacleracer.cid`.

### 4.2 Objekte, Teile, Ansicht
- Formen (`SHAPES`) sind intern Polygone: `{id, type, x, y, w, h, rot, pts?}` (Mitte, Radiant, Freiform normiert −0,5…0,5).
- Teile (`PIECES`, `def()` in Einheiten u = 2·hw): `passes` (Fahrlinien; Brücke zwei, `over` oben), `deck`, `hill`,
  Boxengasse `lane`, `laneCore`, `boxes`, `boxLine`, `wall` (±0,95 u bei 0,88 u), `label`. `pieceLocal()` verlängert Fahrlinien um 0,35 u und
  zentriert; Objekt `{id, piece: true, type, x, y, rot, flip, w, h}`, `syncPiece()` rechnet w/h. `pieceGeom()` liefert Weltgeometrie,
  Geisterpunkte, Deko.
- Eingabe über Pointer Events (Gesten `press`, `move`, `resize`, `rotate`, `vertex`, `pinch`, `free`), langes Drücken per Timer.
- Ansicht: Welt `W×H` (`state.view = {w, h, m, cw, ch, ox, oy}`), Bildschirm `SW×SH`, `fitView()` → `VS`, `VX/VY`; Zeichnen über
  `baseT(g)`; `pos(e)` rechnet in Welt um, `toScreen()` zurück. `mref()` = festes Bezugsmaß (Strecke merkt es als `t.m`).
- Bedienelemente: `UIP` (Positionen von Code/QR, Rennen-, Vollbild-Knopf), `uiOcc()`/`uiFind()` zum Ausweichen, `uiWorld()` für Generator/
  Anzeige, `placePopup()` für Fenster.

### 4.3 Streckengenerator (`generateTrack` → `prepare` → wiederholt `attempt`)
1. `prepare()`/`checkPieces()`: höchstens eine Brücke/ein Start; Asphalt+Curb der Teile samt 0,5 u Verlängerung frei; hinter jedem Ende
   geradeaus bis 4 u frei oder eine 90°-Kurve mit Mindestradius (`endExits`, `turnOk`); keine Überlappung der Teile; Verbindungen
   (`passEnds`, `findJoins`: verbunden < 0,12 u / 0,06 rad, `near`, `facing`); Handzeichnung aufbereiten (`prepGuide`).
   Dieselbe Prüfung zeichnet die rote Live-Anzeige (`drawPieceIssues`). `buildField()` baut ein Distanzfeld der Hindernisse
   (Bildschirmrand zählt um `BORD` weiter entfernt).
2. Reihenfolge: `guideItems` (geschlossene Handzeichnung), `tourItems` (Tour-Problem über Ketten verbundener Teile, Zeichnungslinien,
   Füllpunkte; Greedy + 2-opt + Or-opt, 6 Neustarts, Kreuzungen bestraft) oder `legacyItems` (polar; mit Brücke zwei Schleifen = Acht).
   Stützpunkte auf einer Superellipse je Größe (`SIZE[..].sq`), Kurvenziele aus `DIFF`.
3. Segmente: verbundene Teile direkt; freie Verbindungen als Catmull-Rom; Sonderfälle `short` (nur glätten) und S-förmig (enger Modus 68 %).
4. „Elastic Band“ (80 Iterationen): Laplace-Glättung, Abstoßung von Hindernissen/sich selbst/Geisterpunkten, Mindestradius `curvePush`,
   harte Tangentenführung an Teilen (`tangentPull`, 3 Punkte exakt, 8 weich).
5. Ausrunden: Tri-Laplace (Stencil [1, −6, 15, −20, 15, −6, 1]) – klothoidenartige Übergänge.
6. Breite: Standard, gekürzt durch Hindernisabstand, Kurvenradius (`SMOOTH` 0,75), Nähe anderer Abschnitte; `coneLimit` 0,22; Teile
   dürfen am Übergang bis 62 % verjüngen (`PIN_MIN`).
7. Ungültig bei zu schmal, zu eng gekrümmt, zu kurz → `{invalid, viol, fail}`; bester Fehlversuch als `state.failTrack`.
8. Bewertung: verengte Punkte ×25, Kurvenzahl-Abweichung ×1,2, Ausdehnung ×12, Rasen außerhalb des Bildes ×40. Suche bis 2 s; ohne
   Treffer nach 2,5 s eine Stufe leichter, nach 4,5 s „Leicht“, nach 6 s Fehlermeldung.
9. Rasen je Seite (`gw` +Normale, `gw2` −Normale) per Distanzfeld, Innenseite nach Radius; danach `fixGrass` (Teilung, `t.gFix = 2`;
   Strecken mit `gFix 1` aus v7.14 bekommen ihren Rasen über `regrassV1` zurück). Curbs (`kerbFlags`), Start, ggf. zufällige Richtung.

**Parameter** (`params()`, m = Bezugsmaß): halbe Standardbreite `hw` = 0,07·m·Maßstab, min. halbe Breite max(5 px, 0,45·hw),
Curb 0,2·hw, Sicherheitsabstand 0,008·m, Teileabstand 0,28·hw, Rasen max. 0,64·hw, Punktabstand hw/6,3.

**Darstellung** `drawRoad()`: Bänder aus Vierecken je Segment (wegen Brücke), Innenkanten begrenzt (`clampedOffs`). Ebenen: Rasen, Curbs,
Asphalt, Tusche, Mittellinie, Startaufstellung, Pfeile, Deko (Boxengasse, Kuppe, Brücke zuletzt), dann Hindernisse schwarz.

### 4.4 Rennen: Maske, Korridore, Ablauf
- `buildRace()` (gemeinsam für Host und Handy) / `startRace()`: Ebenen `bg` und `br` (Brückendeck), Autos unter der Brücke dazwischen.
- **Maske** `buildMask()`: Offscreen-Render, Rotkanal 0 = Bande, 1 = Rasen, 2 = Asphalt, 3 = Boxengasse, Grün = Hindernis; `surfAt(x,y)`.
  **Lehre aus v7.17:** Flächen aus Einzelvierecken hinterlassen Kantenglättungs-Nähte mit Zwischenwerten. In der Boxengasse zählten sie als
  „Asphalt“ außerhalb des Korridors und wirkten wie unsichtbare Mauern. Deshalb wird die Gasse als **eine** Fläche gefüllt, und jedes
  Viereck von Fahrbahn/Rasen wird zusätzlich gleichfarbig umrandet. Ein-/Ausfahrt der Gasse sind Trichter (bis 2,2-fache Breite).
- **Korridore** `limP`/`limN` je Streckenpunkt und Seite: Fahrbahn + Curb + eigener Rasen, aber nur bis dort, wo ein anderer Abschnitt
  (Indexabstand > K = 2,6·hw0/sp) näher liegt. `passable(c,x,y)` = Maske befahrbar UND (Boxengasse ODER nahe Ein-/Ausfahrt der Gasse
  (Radius 2,6·hw0) ODER im Korridor des nächsten Punkts im Fenster −20…+30 um `c.idx`). `carFree()` prüft 6 Punkte des Autos.
- Fortschritt/Runden über lokale Suche des nächsten Streckenpunkts (`c.idx`, `c.prog`). `race.dmgOn`/`tireOn` = Einstellung UND Boxengasse.
- Boxengasse: `RC.pits` mit `lane` (in Fahrtrichtung), Bogenlänge `cum`/`tot`, Knicke `s1`/`s2` (23 %/77 % der Länge laut Teilgeometrie),
  `spots` (4 Plätze vor den Garagen), `entry`, Mitte `c`, Enden `ends`. `pitTrigger()` startet den Autopilot `c.auto = {p, ph: wait|in|fix|out, s, v, off}`
  (Auto in Untergrund 3, näher als 0,8·hw0 am Knick, in Fahrtrichtung, `!pitDone`); `pitAuto()` setzt Lage/Tempo aus der Bogenlänge (`laneAt`,
  `laneDir`), seitlicher Versatz klingt aus. Während `c.auto`: keine Eingaben, keine Stöße, keine Treffer; `c.pit` zählt die Reparatur herunter.
- Ablauf: `raceLoop()`/`raceStep(dt)` → `raceUpdate()` (Waffen, Eingaben, Physik, Fortschritt, Schaden, Box) → `finishRace()` → `endRace()`.
  Zeichnen `renderRace()` mit `drawCar`, `drawItemsUnder/Over`, `drawAmmo`, `drawHud`, `drawCountdown`, `drawWinner`.
- Anzeige: `occGrid()` + `findFree()` + `hudLayout()` (Stufen `full` → `compact` → `mini` → `btn`). Siegerbild `winnerBox()`.
- **Bots** `botInput()`: Zielpunkt voraus mit Versatz, Zieltempo aus kommenden Radien, Box-Logik (zielen zuerst auf den Gassenanfang),
  rückwärts bei Festfahren; `BOT_LVL` (Tempoanteil Leicht 0,62–0,70, Mittel 0,72–0,80, Schwer 0,86–0,97), Gummiband `botBand()`,
  Waffen `botArms()`.
- **Waffen:** `WPN = {ammo 5, reload 4, shotSpd 1.7, bounces 6, shotLife 5, spinT 1.6, spinTurns 2, oilLife 30, oilMax 3,
  giftEvery [7,14], giftMax 3, giftLife 22, bounceJit ±2°}`; `carActions()` (Flanke) → `carAction(c, 'fire'|'drop')`, `weaponsUpdate()`, `shotFree()`,
  `spinStart()`/`spinStep()` (Physik mit Blick in Fahrtrichtung und `SPIN_INPUT` thr 0,3, dann Dreh-Ease), `impactFx()`.

### 4.5 Fahrphysik `drive.js`
`stepCar(c, inp, dt)` ruft `DRIVE.step(c, inp, dt, driveWorld())`. `driveWorld()`: `vmax`, `carL`, `carW`, `lapLen`, `dmgOn`, `tireOn`,
`surf`, `free` (= `carFree`), Rückrufe `event`, `ffb`, `puff`, `sparks`, `skid`. Stellschrauben in `DRIVE.P`. Teilschritte ≤ 1/120 s:
`surface` → `steer` → `drive` → `tires` → `move`.
- Höchsttempo `vmax = 6,5·hw0·vmaxF`, `vmaxF = clamp(1,04 + 0,35·max(0, Geradenanteil − 0,2) + 0,022·max(0, längste Gerade in Wagenlängen − 5), 1,04, 1,5)`
  (gemessen: kurvig ×1,05, mittel ×1,19, viele lange Geraden ×1,37–1,5; Bots kommen ohne Mehr an Bandenkontakten durch); Zieltempo = vmax·Gas^(1/3).
- Lenkung: Drehrate ∝ Tempo bis zum kleinsten Wendekreis (0,6 WL), tempoabhängig reduziert (`yawHighSpeedCut` 0,5, `yawCutPow` 1,5),
  analog mit `steerExpo` 0,35 und schnellerer Antwort (`steerRespAnalog`).
- Bande: nur der Normalanteil wird zurückgeworfen (0,3), entlang gleiten, Ausrichten, nie in die Bande hineindrehen, `unstick`.
- Auto gegen Auto und Bremsspuren in `index.html` (`collideCars`, `skidMark`).

### 4.6 Haptik (je Gerät)
- `ffbKick(c, Richtung, Stärke)` merkt Stöße am Auto (Bande, Gegner, Totalschaden, Dreher). Leichte Stöße unterhalb von `hit` lösen zusätzlich `bump` aus (fürs Handy).
- `hapEv()` (aus `raceEvent`, nur Host) setzt für Gamepad und Lenkrad einen Impuls `c.hxUntil`/`c.hxS` nach Tabelle `HAP`; Start-Signale gehen an alle Menschen.
- Lenkrad: `wheelFFB(dt)` baut alle ~30 ms das 10-Byte-Paket (Rückstellkraft, Mitte, Dämpfung, Rubbeln, Stoß), Fahrbahn-Rubbeln
  0,04 + 0,08·Tempo bei 18–60 Hz.
- Gamepad: `padFFB` → `padRumble` (WebHID `PSHID`/`psSend` für DS4/DS5 USB 0x05/0x02 und Bluetooth 0x11/0x31 mit CRC32, sonst
  `vibrationActuator`); stark = Stöße, schwach = Rasen/Drift/Räder/Fahrbahn (0,012–0,04). `psAuto` beim Verbinden, außer
  `padVibSelf(g)` (Xbox oder Original-Sony `PS_ORIG` 05c4/09cc/0ba0/0ce6/0df2).
- Handy: `clientHaptics` (Pulse: Stärke = Länge, Dichte = Abstand; Fahrbahn, Räder, Rasen, Rutschen aus Querschlupf, Dreher, Totalschaden) und Ereignis-Muster `VIB` (inkl. `bump`, `oil`);
  alle an-Zeiten ×`VIB_GAIN` 1,4; Aufruf `vibrateC()` → `ObstacleShell.vibrate(JSON)` falls vorhanden, sonst `navigator.vibrate`.
  Ergebnis einmal als `{t:'diag', k:'vib'}` an den Host (Aufzeichnung `clientDiag`).

### 4.7 Netzwerk (`NET`, Rolle `host` | `client`)
- PeerJS-ID `obstacleracer-` + Code; `serialization: 'raw'`; lange Nachrichten in 15-kB-Stücken (`sendCtl`/`recvCtl`).
- Zweiter Kanal `rt` (`negotiated`, id 1000, ungeordnet, keine Wiederholung) für Eingaben und Zustandsbilder.
- ctl Handy → Host: `join`, `name`, `color`, `diag`. Host → Handy: `hello`, `lobby`, `race`, `ev`, `end`, `kick`, `full`.
- rt Handy → Host `['i', seq, gas, bremse, lenkung, …]` (älter als 600 ms = losgelassen). Host → Handy Zustandsbild
  `['s', seq, zeit, uhr, phase, endT, firstT, …]` mit `SNAP_G` 7 Kopf- und `SNAP_C` 18 Werten je Auto
  (x, y, a, vx, vy, prog, idx, dmg, tire, broken, pit, pitT, Flags done|boost, finishT, accN, st, ammo, oil + 8·spin), bis 60/s.
  Gegenstände `['it', Geschosse, Öl, Geschenke]` ~30/s.
- Handy: `clientInterp()` rendert ~35 ms hinter dem Host; Kamera `clientCam()`; `clientWrongWay()`; Streckenbild in `worldLayer`.

### 4.8 Hüllen-Schnittstelle `window.ObstacleShell`
In `index.html` ist `SHELL` nur das geparste `info()`-JSON (im Browser `null`); Methoden immer über `window.ObstacleShell` aufrufen.
| Baustein | Android | Windows | iOS | Samsung |
|---|---|---|---|---|
| `info()`, `restart()`, `setOrientation()`, `setUpdateUrl()`, `exit()` | ab 1 | ab 1 | ab 1 (ohne exit) | Lader |
| `keys(claim)` → `window.ObstacleKeys(name, action, repeat)`, `touch(action, x, y)` | ab 2 | – | – | `keys`, `openPage` |
| Bluetooth LE `bleState/bleScan/bleStopScan/bleConnect/bleDisconnect/bleRead/bleWrite/bleNotify` → `window.ObstacleBLE` | ab 3 (`Ble.java`) | ab 2 (`BleBridge.cs`) | – | – |
| `saveFile(name, text)` | – | ab 2 | – | – |
| `vibrate(JSON-Muster)` | ab 4 (`VibrationEffect`, Stärke 70 + 2·ms) | – | ab 2 (Core Haptics) | – |

- Updater (gleich aufgebaut: `WebUpdater.java`, `WebUpdater.cs`, `WebUpdater.swift`, Samsung `loader.js`): `manifest.json?t=…` laden;
  unveränderte Dateien lokal kopieren, übrige laden (`?v=<sha12>`), alles prüfen, Ordner umbenennen, `current.txt` atomar ersetzen;
  Fehler lassen den alten Stand. `minShell` (in `make_manifest.py` `MIN_SHELL`, derzeit 1) schützt alte Hüllen; `updateBase` erlaubt Umzug.
  Standard-Adresse `https://flo199213.github.io/ObstacleRacer/`.
- Android: Java ohne Bibliotheken, WebView unter `https://appassets.androidplatform.net/`, minSdk 24, targetSdk 34; Build ohne Android
  Studio über `android-common/build-apk.sh` (aapt2, javac `--release 11`, d8 aus build-tools 36, apksigner v2+v3).
- Windows: WinForms + WebView2 auf .NET Framework 4.8, **eine portable exe** (Bibliotheken und Web-Kopie eingebettet), Daten in
  `ObstacleRacer-Daten` neben der exe. Kein `System.Runtime.WindowsRuntime` verwenden (eigene Hilfen `W()`, `DataWriter/Reader`).
  Schneller Bluetooth-Takt ab Windows 11 22H2 (`RequestFast`).
- iOS: WKWebView mit lokalem Server `http://127.0.0.1:38217`, XcodeGen (`project.yml`).
- Samsung: Lader schreibt die Seite per `document.write` ins eigene Dokument (gleicher localStorage online/offline).
- TV-Bedienung komplett in der Web-App (`TVC`, `tvInit()` …), aktiv bei `android-tv` (mit `keys`) und `tizen`.

---

## 5. Lenkrad-Protokoll (Bluetooth LE)
BLE-Peripherie mit eigenem GATT-Dienst, Little Endian. Gerätename beginnt mit `OR-Lenkrad` (Scan-Antwort), Dienst-UUID im Advertising.
**Dienst:** `4f520001-1e1d-4c3a-9d6b-4c656e6b7261`

| Characteristic | UUID | Eigenschaften | Inhalt |
|---|---|---|---|
| Eingabe | `4f520002-1e1d-4c3a-9d6b-4c656e6b7261` | Read, Notify | 8 Byte, 100 Hz (mindestens alle 50 ms) |
| Info | `4f520003-1e1d-4c3a-9d6b-4c656e6b7261` | Read | `u8 Version (1)`, `u8 max. Lenkwinkel °`, `u8 Funktionen (Bit 0 = FFB)`, 5 Byte 0 |
| Befehl | `4f520004-1e1d-4c3a-9d6b-4c656e6b7261` | Write (ohne Antwort) | `0x01` = Mitte speichern, `0x02` = kurz wackeln |
| Force Feedback | `4f520005-1e1d-4c3a-9d6b-4c656e6b7261` | Write without response | 10 Byte, ~alle 30 ms, Stöße sofort |

**Eingabe (8 Byte):** 0 `u8` Version 1 · 1 `u8` laufende Nummer · 2–3 `i16` Lenkwinkel in 1/100° (rechts +) · 4 `u8` Gas ·
5 `u8` Bremse · 6 `u8` Tasten (Bit 0 = A Schießen, Bit 1 = B Ablegen) · 7 `u8` Status (Bit 0 = Mitte kalibriert).
Spiel: `steer = (Winkel − Totzone) / (min(LOCK, max. Winkel) − Totzone)` auf −1…1 (`WHEEL.LOCK` 90°, Totzone 1,5°), `thr = Gas/255`, `brk = Bremse/255`.

**Force Feedback (10 Byte):** 0 Version 1 · 1 laufende Nummer · 2 Rückstellkraft 0–255 · 3 `i8` Mitte (Anteil des max. Winkels) ·
4 Dämpfung · 5 Rubbeln Stärke · 6 Rubbeln Frequenz Hz · 7 `i8` Stoß · 8 Stoß-Nummer (Änderung = Stoß ~70 ms) · 9 Bit 0 aktiv, Bit 1 Totalschaden.
ESP: `Kraft·(Mitte − Winkel/max) − Dämpfung·Lenkgeschwindigkeit + Rubbeln·Rechteck(f) + Stoß`, Regelung mit 1 kHz.

---

## 6. Entscheidungen
| Datum | Entscheidung | Begründung |
|---|---|---|
| 2026-12-10 | Eine `index.html`, Vanilla JS, Canvas 2D, keine Bibliotheken für die Kernlogik | läuft überall, offline, am Handy |
| 2026-12-10 | Formen intern als Polygone | einheitliche Treffer, Darstellung, Streckenberechnung |
| 2026-12-10 | Bearbeitungs- und Projektionsmodus | Konturen helfen beim Ausrichten, stören bei der Projektion |
| 2026-12-10 | Zustand in `localStorage` (`obstacleracer.v1`) | bleibt nach Neuladen erhalten |
| 2026-12-10 | Generator: Distanzfeld + Elastic Band + Tri-Laplace; feste Teile gepinnt; Reihenfolge als Tour-Problem | findet Wege durch Lücken, glatte Übergänge, robust bei vielen Teilen |
| 2026-12-10 | Glattheitsregel `SMOOTH` 0,75, Breitenkegel 0,22, Strecke darf bis 45 % (Teile 62 %) schmaler werden | keine Knicke; dichte Handy-Layouts gehen |
| 2026-12-10 | Höchstens eine Brücke und ein Start/Ziel | eine Brücke = genau eine Acht |
| 2026-12-10 | Befahrbarkeit über eine Oberflächenmaske aus Offscreen-Render | pixelgenau wie das Bild, auch bei Brücke/Teilen |
| 2026-12-10 | Arcade-Physik mit festen Teilschritten; Runden über Streckenfortschritt | gut steuerbar, bildratenunabhängig, robust an der Brücke |
| 2026-12-14 | GitHub Pages als Hosting | Vollbild ohne Rahmen, kein eigener Server |
| 2026-12-14 | Mehrspieler host-autoritativ über PeerJS, zwei Datenkanäle (zuverlässig + ungeordnet ohne Wiederholung) | alle sehen denselben Stand; kein Stau durch verlorene Pakete |
| 2026-12-14 | Kein eigener TURN-Server (PeerJS-Standard) | kostenlos; Alternative Metered Open Relay über `peerOpts()` |
| 2026-12-15 | Lenkrad mit eigenem GATT-Dienst statt BLE-HID; FFB als Zustand + nummerierte Stöße, im ESP gerechnet | feine Werte, Rückkanal; verlorene Pakete stören nicht |
| 2027-01-01 | App-Updates über `manifest.json` (sha256 je Datei, `minShell`, `updateBase`) | nur Geändertes laden, geprüft, alte Hüllen geschützt |
| 2027-01-01 | Hüllen ohne Bedienlogik; TV-Zeiger in der Web-App; neue Hüllen-Funktionen nur als allgemeine Bausteine | Hüllen nie neu installieren (Vorgabe des Nutzers) |
| 2027-01-01 | Android/iOS/Windows jeweils sicherer Kontext mit fester Herkunft | WebRTC/Kamera gehen, localStorage bleibt über Updates |
| 2027-01-01 | Windows als eine portable exe auf .NET Framework 4.8 + WebView2 | nichts installieren; läuft vom USB-Stick |
| 2027-01-01 | Bangers-Schrift lokal | Apps sehen offline gleich aus |
| 2027-01-01 | Motorklang rein synthetisch mit virtuellem Getriebe | keine Dateien/Lizenzen, lebendig |
| 2027-01-01 | Fahrphysik als Modul mit Prüfstand | gezielt und messbar verbessern |
| 2027-01-01 | Ein Dialog für alle Controller; nur ausdrücklich verbundene Gamepads zählen | Fernbedienungen werden keine Spieler |
| 2027-01-01 | Gamepad im PlayStation-Profil; PS-Vibration per WebHID, Auswahl automatisch beim Verbinden, übersprungen wenn das Pad selbst vibriert | Nachbauten vibrieren sonst nicht; keine Extra-Knöpfe (Wunsch des Nutzers) |
| 2027-01-01 | Handy-Standard Joysticks (`cmode2`); Vibration ohne Schalter und ohne Hinweise | Wunsch des Nutzers: übersichtlich, „geht, wo es geht“ |
| 2027-01-01 | Wiesen zwischen nahen Abschnitten teilen statt entfernen | Wunsch des Nutzers; kein Festfahren, trotzdem Rasen |
| 2027-01-01 | Alle Steuerungen mit gleichen Voraussetzungen: eine Bremskennlinie, umgerechnete Totzonen, Feedback an denselben Stellen (Tabelle 3.3) | Wunsch des Nutzers; Unterschiede nur, wo die Bedienart sie erzwingt |
| 2027-01-02 | Boxengasse per Autopilot (Knick → Platz → Reparatur → Knick) | Wunsch des Nutzers; kein Rangieren in der engen Gasse |
| 2027-01-01 | Aufzeichnen nur im Diagnosemodus (5× „Rennen“ oder `?diag=1`) | Diagnose gehört nicht ins normale Menü (Wunsch des Nutzers) |
| 2027-01-01 | Magnet-Idee (Zug zur Streckenmitte): nicht umgesetzt; falls, dann nur schwach, nur am Rand/auf Rasen, beim aktiven Lenken ausgeblendet, als zuschaltbare Fahrhilfe | ein starker Magnet nimmt Können aus dem Spiel |

---

## 7. Offene Punkte
**Als Nächstes**
- [ ] Gleichstellung der Steuerungen (v7.18) mit echten Geräten nachfühlen: Stärken in der Feedback-Tabelle (3.3) ggf. angleichen.
- [ ] Die Browser-Testskripte ins Repo holen (z. B. `tools/tests/`), damit sie Sessions überleben.

**Mit echter Hardware testen**
- [ ] Android-App 4.0 (Vibration) und TV-App 4.0 auf dem XGIMI Halo; Lenkrad am Beamer wurde dort noch nicht gefunden (Diagnose der
  Geräteauswahl nennt die Ursache; ggf. Hüllen-Baustein für Standort-Einstellungen).
- [ ] iOS-Hülle 2 einmal auf einem Mac bauen und testen (Vibration über Core Haptics ist ungetestet).
- [ ] Samsung-TV (läuft seit v7.24): Handys verbinden nicht, obwohl die Vermittlung grün ist (2027-01-02). Im Labor (Chromium 63 als Spielgerät)
  klappt es; Protokoll am TV: „Vermittlung: Fehler webrtc“ ×5, ICE „new“ (gleiches WLAN) → das TV lehnt das Angebot des Handys ab. v7.26 versucht es
  mit alter SDP-Schreibweise; Rückmeldung vom echten TV steht aus (Fehlertext jetzt vollständig im Protokoll).
- [ ] **Lenkrad-Tasten A/B kommen unregelmäßig an** (auch auf `lenkrad.html`, also im Lenkrad, nicht im Spiel; 2027-01-02). Verdacht: fehlender
  Pull-up/Pull-down (Eingang schwebt) oder Tasten werden nur selten/ohne Entprellung abgefragt. Abhilfe in der Firmware (nicht in diesem Repo):
  `pinMode(PIN, INPUT_PULLUP)`, Taster gegen GND (gedrückt = LOW); Tasten in der 1-kHz-Regelschleife abfragen, ~5 ms entprellen und Drücke bis zur
  nächsten Meldung festhalten (ODER), damit kein Druck verloren geht; keine Strapping-/USB-Pins des ESP32-C3 (GPIO 2, 8, 9, 18, 19), ggf. 100 nF am Taster.
- [ ] Lenkrad-Aussetzer: Ursache im Lenkrad (elektrischer Einbruch: Winkel- und Gassprung ~45 ms vor dem Verstummen). Mit `lenkrad.html`
  eingrenzen (FFB aus ↔ stark), Reset-Grund des ESP (`esp_reset_reason()`), Verkabelung/Versorgung prüfen.
- [ ] Force Feedback und Lenkgefühl (`WHEEL.LOCK`, Stärken in `wheelFFB`) mit echten Fahrern abstimmen; Fahrgefühl der tempoabhängigen
  Lenkung per Aufzeichnung prüfen.
- [ ] Rennen mit echten Spielern: Bot-Stärke (`BOT_LVL`), Waffen-Balance (`WPN`), Sound-Pegel, Vibrationsstärken.
- [ ] Mehrspieler mit echten Handys im WLAN (Verzögerung, Bildrate, QR-Scan mit BarcodeDetector/jsQR).
- [ ] Gamepad am Android-TV (Gamepad-API der WebView); in Android-WebView gibt es weder WebHID noch Gamepad-Vibration; ob WebView2
  (Windows-App) WebHID freigibt, ist ungeprüft.

**Ideen / optional**
- [ ] Kreativere Strecken bei „Schwer“: Generator baut von sich aus Brücke oder Haarnadeln ein (Boxengasse nur, wenn selbst gesetzt).
- [ ] Vorhersage des eigenen Autos am Handy, falls ~50 ms Verzögerung stören.
- [ ] Anleitung auf den aktuellen Stand bringen (Waffen, Lenkrad, Apps).
- [ ] Hindernisse per Kamera erkennen (Kalibrierung über projizierte Muster, Homographie, Differenzbild).
- [ ] Undo/Redo; Länge/Radius von Teilen einstellbar; Layout als Text exportieren/importieren.
- [ ] Mehrspieler ohne Internet: eigener PeerServer im LAN (`?peer=IP:9000`, bei https mit TLS).

**Bekannte Einschränkungen**
- Bei kleiner Runde mit „Schwer“ passen nur wenige Kurven. Die rote Linie eines Fehlversuchs kann verschlungen aussehen.
- iPhone: kein Vollbild im Browser, keine Vibration im Browser, kein Web Bluetooth.
- Android-Browser vibriert nur mit eingeschalteter Klingelton-Vibration.
- Vermittlung braucht Internet (öffentlicher PeerJS-Server).

---

## 8. Versionsgeschichte (kurz)
| Version | Inhalt |
|---|---|
| 1–3 | Formen, Generator, feste Teile, Maßstab, Live-Prüfung, knickfreie Strecken |
| 4 | Tour-Reihenfolge, Einrasten, Handzeichnung, Richtung umkehren |
| 5.x | Rennmodus (Lobby, Bots, Schaden, Reifen, Box, Sieg), Korridore, Sound, Einpassen an Bildgrößen |
| 6.x | Mehrspieler per WebRTC, QR-Code, Anleitung, Handy-Joysticks, Schießen/Ablegen-Tasten, Lenkrad-Taster |
| 7.0 | App-Hüllen mit Web-Updates (Android TV, Android, Windows, iOS) |
| 7.1–7.4 | App beenden, große Strecken, TV-Bedienung in der Web-App, keine Überlagerungen, Motorklang, Samsung-TV |
| 7.5 | `drive.js` mit Prüfstand, Lenkrad am Android-TV (Hülle 3), portable exe |
| 7.6 | Lenkrad-Suchdiagnose, sichere Fläche, Bot-Stärke |
| 7.7–7.9.2 | Aufzeichnung, ein Controller-Dialog, Lenkrad in der Windows-App; drei Aufzeichnungen ausgewertet: Wächter, Antrieb hält Höchsttempo ein |
| 7.10 | `lenkrad.html`, tempoabhängige Lenkung gegen Schlangenlinien |
| 7.11–7.11.2 | PlayStation-Profil, Gamepad-Vibration, Höchsttempo nach Geradenanteil, saubere Startaufstellung, feine L2 |
| 7.12–7.13.1 | Lenkeinschlag an den Rädern, PS-Vibration per WebHID (automatisch), Joysticks als Handy-Standard, Handy-Vibration, sachtes Fahrbahn-Feedback |
| 7.14 | Schießen/Öl/Geschenke/Dreher, App-Empfehlung, iOS-Hülle 2 (Vibration) |
| 7.15 | Joysticks wirklich Standard (`cmode2`), Android-Hülle 4 (Vibration), Wiesen teilen statt entfernen |
| 7.16–7.16.1 | „Falsche Richtung“ am Handy, Handy-Vibration stärker, Vibrationsschalter wieder entfernt |
| 7.29 | TV-Zeiger: Doppelklick = zwei Schritte statt Losfahren, Schritt 12 px |
| 7.28 | Leichter Ton: Musik vorberechnet als Schleifen, Motoren lauter; TV-Zeiger: kurzer Druck = kleiner Schritt |
| 7.27 | Leichter Ton für Fernseher, TV-Zeiger beschleunigt richtig, schnellere Siegeranimation; neue App-Symbole (adaptiv für Android, eckige TV-Kachel) |
| 7.26 | WebRTC-Ausweichweg (alte SDP-Schreibweise) für Samsung-TV, vollständige Fehlermeldungen im Protokoll |
| 7.25 | Verbindungsprotokoll für „Handy verbindet nicht“ (Spielgerät und Handy) |
| 7.24 | Zielflaggen-Streifen und Hover auf älteren Fernsehern (Ersatz für conic-gradient, :focus-visible getrennt) |
| 7.23 | Läuft auf älteren Fernsehern (Samsung Tizen 5/6, Chromium 63–79): kein `??`, CSS-Ersatzwerte, PeerJS/jsQR herabgerechnet, Warnung in `make_manifest.py` |
| 7.22 | Zufallswinkel ±2° beim Abprallen, Standardwerte Boxenstopp 1 s / Totalschaden 3 s |
| 7.21 | Eingeschränkt = ±30°, normal = max. Winkel des Lenkrads; `lenkrad.html` zeigt/stellt die Lenkung ein und protokolliert jeden Tastendruck |
| 7.20 | Lenkrad-Empfindlichkeit normal/eingeschränkt (voller Einschlag bei 90° bzw. 45°) |
| 7.19 | Boxenstopp mit Autopilot, Totalschaden danach heil, Schaden etwas langsamer, Schalter „Schießen & Öl“, deutlich schneller bei langen Geraden |
| 7.18 | Steuerungen gleichgestellt (Bremse, Totzonen, Ereignis- und Dreher-Feedback an Gamepad/Lenkrad, Rutschen/Dreher/leichte Stöße am Handy) |
| 7.17 | Boxengasse wieder befahrbar (Kantenglättungs-Nähte in der Maske, Trichter, kürzere Mauer, Einfahrtszone), Aufzeichnen nur im Diagnosemodus, README neu gegliedert |
