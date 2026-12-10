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
5. **Rennstrecke generieren:** Menüpunkt, der bei jedem Aufruf eine neue, zufällige Strecke um die Hindernisse und durch die festen Streckenteile legt.
   - Die Strecke ist ein geschlossener Rundkurs, 2D von oben, im Comic-Stil.
   - Die Breite variiert, damit die Strecke auch durch enge Lücken zwischen Objekten passt. Sie bleibt dabei immer spielbar:
     Mindestbreite, keine Selbstüberschneidung, keine zu engen Kurven, Mindestlänge, Nutzung der ganzen Fläche.
   - Wenn keine Strecke möglich ist, erscheint eine Fehlermeldung.
6. **Objekte bleiben schwarz:** Sie werden immer zuletzt und in Schwarz gezeichnet.
7. **Standardbreite:** Die Strecke hat grundsätzlich die Standardbreite. Schmaler wird sie nur, wenn sie anders nicht
   zwischen Objekten hindurchpasst, ohne eine schöne Runde zu bilden. Strecken ohne Verengung werden bevorzugt.
8. **Strecken-Einstellungen** (im Menü, gespeichert):
   - Größe der Runde: Klein, Mittel, Groß
   - Schwierigkeit: Leicht, Mittel, Schwer. Sie steuert, wie viele Kurven erzeugt werden.
9. **Feste Streckenteile:** zweiter Reiter „Streckenteile“ im Menü „Hinzufügen“, neben dem Reiter „Hindernisse“.
   Die Teile werden platziert, verschoben und gedreht. Ihre Größe ist fest, sie entspricht der Standardbreite.
   Die Streckenfindung muss durch alle Teile führen. Es gibt diese Teile:
   - Gerade, Kurze Gerade, Kurve 45°, Kurve 90°, Kehre 180°, S-Kurve (spiegelbar)
   - **Brücke mit Durchfahrt:** Die Strecke kreuzt sich selbst, es entsteht eine Achterschleife mit Überführung.
   - **Kuppe (optisch):** gerade Strecke mit anderer Grafik (Erhebung hoch/runter). Sie ist spielerisch eine Gerade.
   - **Start/Ziel:** legt die Position und die Fahrtrichtung fest.
   - **Boxengasse:** Gerade mit paralleler Boxengasse, Boxenmauer und Garagen. Sie ist spiegelbar und hat eine feste Fahrtrichtung.
     Im späteren Spiel sollen die Fahrzeuge hier herausfahren und einen Boxenstopp machen können.
   - Teile mit Fahrtrichtung (Start/Ziel, Boxengasse) haben im Objektmenü „Fahrtrichtung umkehren“.
   - Wird ein Teil verändert, wird die bisherige Strecke verworfen und muss neu generiert werden.

## Entscheidungen
| Datum | Entscheidung | Begründung |
|---|---|---|
| 2026-12-10 | Eine einzige `index.html` mit Vanilla JS und Canvas 2D, ohne Bibliotheken | Läuft überall, auch offline und direkt am Handy |
| 2026-12-10 | Alle Formen werden intern als Polygone geführt | Einheitliche Treffererkennung, Darstellung und Streckenberechnung |
| 2026-12-10 | Zwei Modi: **Bearbeitungsmodus** (Objekte mit gestrichelten Konturen und Griffen) und **Projektionsmodus** (nur Strecke und schwarze Objekte, kein Cursor) | Die Konturen helfen beim Ausrichten auf die echten Gegenstände. Bei der Projektion stören sie. |
| 2026-12-10 | Zustand wird im `localStorage` gespeichert (Schlüssel `obstacleracer.v1`) | Objekte und Strecke bleiben nach dem Neuladen erhalten |
| 2026-12-10 | Objektkoordinaten in CSS-Pixeln des Viewports | Einfach. Ändert sich die Auflösung, verschieben sich die Objekte relativ zum Bild (siehe offene Punkte). |
| 2026-12-10 | Streckengenerator über Distanzfeld und „Elastic Band“ (siehe Architektur) | Findet Wege durch Lücken und um Objekte herum, robust und schnell (ca. 20 ms pro Versuch) |
| 2026-12-10 | Feste Streckenteile werden im Generator „gepinnt“; nur die Verbindungen dazwischen werden generiert | Die Teile behalten ihre Lage und die Strecke führt garantiert durch sie hindurch |
| 2026-12-10 | Höchstens eine Brücke mit Durchfahrt und ein Start/Ziel pro Strecke | Mit einer Brücke ergibt sich genau eine Achterschleife. Mehr Brücken bräuchten eine andere Topologie. |
| 2026-12-10 | Teile werden in Einheiten der Standardbreite definiert (u = 0,14·min(W,H)) | Sie passen immer zur Strecke, unabhängig von der Auflösung |
| 2026-12-10 | Testbar am Handy über ein claude.ai-Artifact: https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe | Das Repo ist privat, daher ist GitHub Pages nicht ohne Weiteres möglich. Das Artifact ist für den Eigentümer eingeloggt abrufbar. |

## Architektur / Technik
Alles steht in `index.html`, gegliedert in Abschnitte mit `/* ---------- … ---------- */`:

- **Formen** (`SHAPES`): Jede Form hat `name`, Seitenverhältnis `ar` und `poly(w, h)`. Die Funktion liefert ein lokales Polygon, zentriert auf (0, 0).
  Ein Objekt sieht so aus: `{id, type, x, y, w, h, rot, pts?}`. `x`/`y` ist der Mittelpunkt, `rot` der Winkel in Radiant.
  Freiform-Objekte speichern zusätzlich `pts`, normiert auf −0,5 … 0,5 der Box.
- **Eingabe:** Pointer Events für Maus und Touch. Gesten: `press`, `move`, `resize`, `rotate`, `vertex`, `pinch` und `free`.
  Langes Tippen per Timer, eine Bewegung über 10 px bricht es ab.
- **Menüs:** HTML-Overlays mit Backdrop (`showMenu`). Dialoge über `showBox`.
- **Feste Streckenteile** (`PIECES`): Jedes Teil hat `name`, optional `fixed` (feste Fahrtrichtung) und `mirror` (spiegelbar).
  `def()` liefert eine lokale Geometrie in Einheiten u (Standardbreite):
  - `passes`: Fahrlinien. Die Brücke hat zwei davon, `over` markiert die obere.
  - `deck` (Brücke), `hill` (Kuppe)
  - `lane`, `laneCore`, `boxes`, `wall` (Boxengasse)

  `pieceLocal()` verlängert jede Fahrlinie an beiden Enden um 0,35 u (Stummel) und zentriert das Teil auf seine Bounding Box.
  Ein Objekt sieht so aus: `{id, piece: true, type, x, y, rot, flip, w, h}`. `w` und `h` werden von `syncPiece()` aus u berechnet.
  `pieceGeom()` liefert die Weltkoordinaten der Fahrlinien sowie Geisterpunkte (Boxengasse und Garagen, von denen sich die Strecke fernhalten muss) und die Deko-Daten.
- **Streckengenerator** (`generateTrack` → `prepare` → wiederholt `attempt`):
  1. `prepare()` prüft:
     - höchstens eine Brücke und ein Start/Ziel
     - Abstand der Teile zu Hindernissen und zum Rand
     - keine Überlappung zwischen Teilen

     Danach baut `buildField()` ein vorzeichenbehaftetes Distanzfeld (nur Hindernisse) auf einem Raster (Zelle ≈ min(W,H)/110).
  2. Grobe Reihenfolge der Runde:
     - **Ohne Brücke:** Kontrollpunkte polar um eine zufällige Mitte, zusammen mit den Teilen nach Winkel sortiert.
       Der Umlaufsinn folgt den Teilen mit fester Fahrtrichtung. Andere Teile werden in Umlaufrichtung ausgerichtet.
     - **Mit Brücke:** eine Achterschleife aus zwei Schleifen. Schleife 1 führt vom Ausgang der oberen Fahrlinie A zum Eingang der unteren Fahrlinie B,
       Schleife 2 von B zurück zu A. Die Schleifen-Mittelpunkte liegen auf der Achse (Richtung A − Richtung B) ± durch den Brückenmittelpunkt.
       Die übrigen Teile werden der Schleife auf ihrer Seite zugeordnet.
     - Wie viele Kontrollpunkte es gibt und wie weit sie nach innen gezogen werden, bestimmen Größe (`SIZE`) und Schwierigkeit (`DIFF`).
  3. Segmente: Teile sind gepinnt, die Verbindungen dazwischen sind frei. Eine Verbindung startet als Catmull-Rom-Kurve mit Führungspunkten in Verlängerung der Teile (0,5 u).
  4. „Elastic Band“ mit 80 Iterationen. Es bewegt nur freie Punkte. Dabei wirken diese Kräfte:
     - Laplace-Glättung, an engen Kurven verstärkt mit größerem Abstand
     - Abstoßung von Hindernissen auf 1,15-fache Standardbreite
     - Selbstabstoßung, wobei Paare innerhalb der Brücke ausgenommen sind
     - Abstoßung von Geisterpunkten
     - Tangenten-Zug: Die ersten bzw. letzten 6 Punkte einer Verbindung werden in die Verlängerung des angrenzenden Teils gezogen, damit es keine Knicke gibt.
  5. Breite: Standardbreite, nur gekürzt durch Hindernisabstand, Kurvenradius, Nähe zu anderen Streckenteilen oder Geisterpunkte.
     Danach Min-Filter und Mittelung (R = 4). Gepinnte Teile haben immer die Standardbreite.
  6. Verworfen wird eine Strecke, wenn:
     - die halbe Breite unter `minHW` fällt
     - sie kürzer als 1,2·min(W,H) ist
     - sie mehr als 2 echte Knicke hat (Radius < 0,6·(halbe Breite + Curb))
  7. **Bewertung** (kleiner ist besser), aus diesen Anteilen:

     | Anteil | Gewicht |
     |---|---|
     | Anteil verengter Punkte | ×25 |
     | zu enge Kurven | ×0,3 |
     | Knicke | ×2 |
     | Abweichung der Kurvenzahl (`countCurves`) vom Zielbereich | ×1,2 |
     | Abweichung der Ausdehnung vom Zielbereich der Größe | ×12 |

     Der Generator sucht bis zu 2 s die beste Strecke und bricht früher ab, wenn eine fast perfekte gefunden ist. Findet er nach 6 s keine gültige, erscheint die Fehlermeldung.
  8. Zusätzlich werden berechnet:
     - Rasen
     - Curbs
     - Start: Start/Ziel-Teil, sonst die geradeste Stelle
     - zufällige Fahrtrichtung, nur wenn kein Teil eine feste Richtung hat
  9. Kurvenzahl-Ziele `DIFF[*].curves[size]`:

     | | Klein | Mittel | Groß |
     |---|---|---|---|
     | Leicht | 1–2 | 2–3 | 2–4 |
     | Mittel | 3–4 | 4–5 | 5–7 |
     | Schwer | ≥4 | ≥6 | ≥8 |

     Eine Kurve ist ein zusammenhängender Abschnitt gleicher Drehrichtung mit mehr als 26° Gesamtdrehung.
- **Parameter** (`params()`), relativ zu m = min(W,H):

  | Parameter | Wert |
  |---|---|
  | halbe Standardbreite `hw` | 0,07·m (u = 2·hw) |
  | min. halbe Breite | 0,026·m |
  | Curb | 0,014·m |
  | Sicherheitsabstand | 0,008·m |
  | Abstand zwischen Streckenteilen | 0,02·m |
  | Rasen max. | 0,045·m |
  | Punktabstand | m/90 |
- **Darstellung**: `drawRoad()` zeichnet offene und geschlossene Straßen. Die Bänder bestehen aus Vierecken pro Segment, damit sich kreuzende Abschnitte bei der Brücke korrekt gefüllt werden.
  Innenkanten werden in engen Kurven auf den Kurvenradius begrenzt (`clampedOffs`).
  Die Ebenen werden in dieser Reihenfolge gezeichnet:
  1. Rasen
  2. Curbs (rot-weiß in Kurven)
  3. Asphalt
  4. Tusche-Konturen
  5. Mittellinie
  6. Startaufstellung und karierte Linie
  7. Richtungspfeile
  8. Deko: Boxengasse, Kuppe, Brücke. Die Brücke kommt zuletzt mit Schatten, Geländer und Fugen.

  Ganz zum Schluss kommen die Hindernisse in Schwarz. Ohne generierte Strecke werden die Teile einzeln gezeichnet (`drawPieceAlone`).
- **Debug/Test:** `window.ObstacleRacer` stellt `state`, `generateTrack`, `attempt`, `params`, `prepare`, `syncPiece`, `countCurves`, `draw`, `save` und `FAIL` (Zähler der Ablehnungsgründe) bereit.

## Aktueller Stand
- Version 2 mit Strecken-Einstellungen, Standardbreite als Regel und festen Streckenteilen inkl. Achterschleife mit Brücke.
- Mit Chromium/Playwright getestet:
  - **Beamer-Format 1280×720 mit 2 Hindernissen:** Für alle 9 Kombinationen aus Größe und Schwierigkeit werden Strecken gefunden.
    Bei Mittel und Groß sind fast alle Strecken auf Standardbreite.
  - **Szenarien mit Teilen:** Start/Ziel, Boxengasse, Kuppe und Kurve 90° funktionieren zusammen. Die Brücke funktioniert allein und zusammen mit Start/Ziel.
  - **Fehlermeldungen:** Liegt ein Teil zu nah an einem Hindernis oder am Rand, nennt die Meldung das betroffene Teil. Ist gar keine Runde möglich, erscheint die allgemeine Fehlermeldung.
  - **iPhone-Simulation:** Die Reiter, die Einstellungen und das Platzieren eines Teils funktionieren.
- **Bekannte Einschränkungen:**
  - Liegt ein festes Teil direkt am Rand oder in einer Ecke, muss die Strecke direkt danach eng abbiegen. Dann können an der Innenkante kleine Kerben sichtbar sein.
  - Bei kleiner Runde mit Schwierigkeit „Schwer“ passen nur wenige Kurven auf die Fläche.
- Am Handy aufrufbar unter https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe. Nach Änderungen an `index.html` muss das Artifact neu veröffentlicht werden (Slug `42a551e6-7b12-4ec1-9488-0230a6b8444d`).

## Offene Punkte / Nächste Schritte
- [ ] Test am echten Handy und mit dem Beamer, Feedback zu Bedienung und Optik einholen
- [ ] Eigentliches Spielprinzip festlegen: Wer fährt wie auf der Strecke? Steuerung, Runden, Zeit, Mehrspieler?
- [ ] Verhalten bei geänderter Bildschirmgröße bzw. Auflösung (Objekte und Strecke skalieren?)
- [ ] Optional: Undo/Redo für Objektänderungen
- [ ] Optional: Länge von Geraden bzw. Radius von Kurven einstellbar machen
- [ ] Boxengasse im Spiel nutzbar machen (Boxenstopp-Logik)
- [ ] Optional: Hosting außerhalb von claude.ai (z. B. GitHub Pages, falls das Repo öffentlich wird)
