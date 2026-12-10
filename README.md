# ObstacleRacer

> Diese Datei ist das zentrale Projektgedächtnis. Alles, was erarbeitet wird, steht hier,
> damit jederzeit darauf aufgesetzt werden kann.

## Projektziel
Ein vollständig im Browser laufendes Spiel für die **Projektion mit einem Beamer**:
Echte Gegenstände (Hindernisse) liegen auf der Projektionsfläche. In der App werden sie
als Formen nachgebildet, die bei der Projektion **schwarz bleiben** (kein Licht auf den Gegenständen).
Um diese Hindernisse herum wird per Knopfdruck eine zufällige, spielbare **2D-Rennstrecke
von oben im Comic-Stil** generiert.

## Anforderungen
1. **Plattform:** reine Browser-Anwendung, eine einzige Datei `index.html`, ohne Build und ohne Server. Muss am Handy testbar sein.
2. **Startzustand:** Der Bildschirm ist komplett schwarz, damit der Beamer kein Licht projiziert. Es gibt keine sichtbaren Bedienelemente.
3. **Menü:** Langes Tippen bzw. Klicken (ca. 550 ms) auf eine freie Fläche öffnet das Menü. Am Desktop geht auch ein Rechtsklick.
4. **Objekte anlegen und bearbeiten:** PowerPoint-ähnlich, mit dem Finger bedienbar, jederzeit änderbar.
   - Formen: Rechteck, Abgerundet, Kreis, Ellipse, Dreieck, rechtwinkliges Dreieck, Raute, Trapez,
     Parallelogramm, Fünfeck, Sechseck, Stern, Kreuz, L-Form, Halbkreis und Freiform (Punkte tippen oder mit dem Finger zeichnen).
   - Antippen wählt eine Form aus, Ziehen verschiebt sie.
   - 8 Griffe zum Skalieren (Ecken und Kanten), 1 Griff zum Drehen. Beim Drehen rastet die Form in 15°-Schritten ein.
   - Zwei Finger skalieren und drehen eine ausgewählte Form.
   - Bei Freiform lassen sich die einzelnen Punkte verschieben.
   - Langes Tippen auf eine Form öffnet das Objektmenü: Duplizieren, Form ändern, Drehung zurücksetzen, Nach vorne, Löschen.
5. **Rennstrecke generieren:** Menüpunkt, der bei jedem Aufruf eine neue, zufällige Strecke um die Objekte legt.
   - Die Strecke ist ein geschlossener Rundkurs, 2D von oben, im Comic-Stil.
   - Die Breite variiert, damit die Strecke auch durch enge Lücken zwischen Objekten passt. Sie bleibt dabei immer spielbar:
     Mindestbreite, keine Selbstüberschneidung, keine zu engen Kurven, Mindestlänge, Nutzung der ganzen Fläche.
   - Wenn keine Strecke möglich ist, erscheint eine Fehlermeldung.
6. **Objekte bleiben schwarz:** Sie werden immer zuletzt und in Schwarz gezeichnet.

## Entscheidungen
| Datum | Entscheidung | Begründung |
|---|---|---|
| 2026-12-10 | Eine einzige `index.html` mit Vanilla JS und Canvas 2D, ohne Bibliotheken | Läuft überall, auch offline und direkt am Handy |
| 2026-12-10 | Alle Formen werden intern als Polygone geführt | Einheitliche Treffererkennung, Darstellung und Streckenberechnung |
| 2026-12-10 | Zwei Modi: **Bearbeitungsmodus** (Objekte mit gestrichelten Konturen und Griffen) und **Projektionsmodus** (nur Strecke und schwarze Objekte, kein Cursor) | Die Konturen helfen beim Ausrichten auf die echten Gegenstände. Bei der Projektion stören sie. |
| 2026-12-10 | Zustand wird im `localStorage` gespeichert (Schlüssel `obstacleracer.v1`) | Objekte und Strecke bleiben nach dem Neuladen erhalten |
| 2026-12-10 | Objektkoordinaten in CSS-Pixeln des Viewports | Einfach. Ändert sich die Auflösung, verschieben sich die Objekte relativ zum Bild (siehe offene Punkte). |
| 2026-12-10 | Streckengenerator über Distanzfeld und „Elastic Band“ (siehe Architektur) | Findet Wege durch Lücken und um Objekte herum, robust und schnell (ca. 20 ms pro Versuch) |
| 2026-12-10 | Testbar am Handy über ein claude.ai-Artifact: https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe | Das Repo ist privat, daher ist GitHub Pages nicht ohne Weiteres möglich. Das Artifact ist für den Eigentümer eingeloggt abrufbar. |

## Architektur / Technik
Alles steht in `index.html`, gegliedert in Abschnitte mit `/* ---------- … ---------- */`:

- **Formen** (`SHAPES`): Jede Form hat `name`, Seitenverhältnis `ar` und `poly(w, h)`. Die Funktion liefert ein lokales Polygon, zentriert auf (0, 0).
  Ein Objekt sieht so aus: `{id, type, x, y, w, h, rot, pts?}`. `x`/`y` ist der Mittelpunkt, `rot` der Winkel in Radiant.
  Freiform-Objekte speichern zusätzlich `pts`, normiert auf −0,5 … 0,5 der Box.
- **Eingabe:** Pointer Events für Maus und Touch. Gesten: `press`, `move`, `resize`, `rotate`, `vertex`, `pinch` und `free`.
  Langes Tippen per Timer, eine Bewegung über 10 px bricht es ab.
- **Menüs:** HTML-Overlays mit Backdrop (`showMenu`). Dialoge über `showBox`.
- **Streckengenerator** (`generateTrack` → `attempt`):
  1. `buildField()` erzeugt ein vorzeichenbehaftetes Distanzfeld auf einem Raster (Zelle ≈ min(W,H)/110).
     Es misst den Abstand zum nächsten Objekt (innerhalb eines Objekts negativ) bzw. zum Bildschirmrand.
  2. Startform: 6 bis 14 Kontrollpunkte polar um eine zufällig verschobene Mitte, verbunden mit einem geschlossenen Catmull-Rom-Spline.
     Die Punkte werden gleichmäßig neu abgetastet (Abstand ≈ min(W,H)/90).
  3. „Elastic Band“ mit 80 Iterationen. Dabei wirken drei Kräfte:
     - Glättung: Laplace-Glättung
     - Abstoßung von Objekten und Rand: entlang des Gradienten. Abschnitte, die in einem Objekt liegen, werden gemeinsam in eine Richtung geschoben.
     - Selbstabstoßung: weit entfernte Streckenteile, die sich räumlich zu nahe kommen.
  4. Halbe Breite je Punkt: das Minimum aus Wunschbreite (leicht sinusförmig variiert), Platz zum Hindernis,
     Kurvenradius und Abstand zu anderen Streckenteilen. Danach Min-Filter und Mittelung (nie breiter als erlaubt).
  5. Gültig ist die Strecke, wenn die halbe Breite überall ≥ `minHW` ist, die Länge ≥ 2,2·min(W,H) und die Ausdehnung
     ≥ 45 % von Breite und Höhe. Das Programm macht wiederholte Versuche, bis zu 5 s lang, sonst erscheint die Fehlermeldung.
  6. Zusätzlich werden berechnet:
     - Rasenstreifen (begrenzt durch den Platz)
     - Curbs in Kurven
     - Start/Ziel an der geradesten Stelle
     - zufällige Fahrtrichtung
- **Parameter** (`params()`), relativ zu m = min(W,H):

  | Parameter | Wert |
  |---|---|
  | max. halbe Breite | 0,07·m |
  | min. halbe Breite | 0,026·m (mind. 9 px) |
  | Curb | 0,014·m |
  | Sicherheitsabstand | 0,008·m |
  | Abstand zwischen Streckenteilen | 0,02·m |
  | Rasen max. | 0,045·m |
- **Darstellung** (`drawTrack`): Die Ebenen werden in dieser Reihenfolge gezeichnet:
  1. Rasen (grün mit Rasterpunkten)
  2. Curbs (rot-weiß in Kurven, sonst weiß)
  3. Asphalt (grau mit Rasterpunkten)
  4. schwarze Tusche-Konturen
  5. gelbe gestrichelte Mittellinie
  6. Startaufstellung
  7. karierte Start/Ziel-Linie
  8. Richtungspfeile

  Ganz zum Schluss kommen die Objekte in Schwarz.
- **Debug/Test:** `window.ObstacleRacer` stellt `state`, `generateTrack`, `attempt`, `params`, `buildField`, `draw` und `save` bereit.

## Aktueller Stand
- Erste lauffähige Version mit allen oben genannten Anforderungen in `index.html`.
- Mit Chromium/Playwright getestet:
  - Beamer-Format 1280×720 mit 4 Objekten: 23 von 40 Versuchen gültig.
  - Handy-Format 390×780: 34 von 40 Versuchen gültig.
  - Bildschirm voll belegt: Die Fehlermeldung erscheint korrekt.
  - Langes Tippen, Menü, Form anlegen und Verschieben funktionieren auf einem simulierten iPhone.
- Am Handy aufrufbar unter https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe. Nach Änderungen an `index.html` muss das Artifact neu veröffentlicht werden (Slug `42a551e6-7b12-4ec1-9488-0230a6b8444d`).

## Offene Punkte / Nächste Schritte
- [ ] Test am echten Handy und mit dem Beamer, Feedback zu Bedienung und Optik einholen
- [ ] Eigentliches Spielprinzip festlegen: Wer fährt wie auf der Strecke? Steuerung, Runden, Zeit, Mehrspieler?
- [ ] Verhalten bei geänderter Bildschirmgröße bzw. Auflösung (Objekte und Strecke skalieren?)
- [ ] Optional: Undo/Redo für Objektänderungen
- [ ] Optional: Hosting außerhalb von claude.ai (z. B. GitHub Pages, falls das Repo öffentlich wird)
