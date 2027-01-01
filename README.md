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
2. **Startzustand:** Der Bildschirm ist komplett schwarz, damit der Beamer kein Licht projiziert. Nur wenn gar nichts angezeigt wird (keine Objekte, keine Strecke, kein Menü), erscheint mittig der Button „Jetzt loslegen“. Er öffnet direkt das Hauptmenü.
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
10. **Live-Prüfung der Teile:** Liegt ein festes Teil zu nah am Rand oder an einem Hindernis, wird schon beim Verschieben rot gestrichelt eingezeichnet, wo die Strecke verlaufen würde.
    Dazu gehören die Fahrbahnkanten samt Verlängerung. Passt hinter einem Ende weder eine glatte Kurve noch ein Stück geradeaus mit anschließender Kurve, werden zusätzlich die engstmöglichen 90°-Anschlusskurven nach links und rechts gezeigt.
    Geradeaus weiterfahren ist immer eine gültige Möglichkeit.
    So lassen sich Fehler direkt beim Einrichten finden.
11. **Rasen darf überlappen:** Der Rasen fester Teile darf über den Bildschirmrand oder über Hindernisse ragen. Frei liegen müssen nur Asphalt und Curbs. Beim Generieren wird der Rasen dort gekürzt.
    Das geschieht **je Seite getrennt**: Liegt nur auf einer Seite ein Hindernis, bleibt der Rasen auf der anderen Seite voll.
12. **Maßstab:** In den Strecken-Einstellungen gibt es einen Regler von 50 bis 160 %. Er skaliert Streckenbreite und Streckenteile relativ zur Bildschirmgröße. Der Regler geht bis 15 % herunter, damit die Strecke auch bei wandfüllender Beamer-Projektion nicht zu groß wird.
13. **Keine Knicke:** Die Strecke muss überall glatt aussehen, auch an der Innenkante, an den Übergängen zu festen Teilen und wo sich die Breite ändert.
14. **Unmöglich = rot gestrichelt:** Ist es irgendwo zu eng oder nicht machbar, wird das immer rot gestrichelt angezeigt:
    - live bei den Teilen (Punkt 10)
    - nach einer gescheiterten Generierung: der beste Versuch gestrichelt, die zu engen Stellen dick markiert
15. **Dichte Layouts mit vielen Teilen** müssen funktionieren, z. B. etwa 11 Teile und 3 Hindernisse auf dem Handy-Hochformat. Teile dürfen direkt aneinanderstoßen.
16. **Einrasten:** Ein Teil, dessen Ende nahe am Ende eines anderen Teils liegt (Abstand < 0,8 u, Winkel < 40°), rastet beim Loslassen ein: Es wird passend gedreht und verschoben.
    Verbundene Enden gelten als fester Übergang. Dort gibt es keine Anschlussprüfung und keine Zufahrt. Fast, aber nicht sauber verbundene Teile werden gemeldet („Tippe eines der beiden Teile kurz an“).
17. **„Strecke von Hand zeichnen“** (Menüpunkt): Im Zeichenmodus zieht man mit dem Finger Linien. Leiste mit Zurück, Löschen und Fertig. Die Linien sind cyan und zeigen Start und Richtung.
    - **Geschlossene Linie** (Ende nahe am Anfang): Sie gibt Verlauf und Umlaufrichtung der Strecke vor.
    - **Offene Linien:** Sie sind Wegstücke, durch die die Strecke führen soll.
    - Sobald ein Strich beginnt, wird die Leiste fast durchsichtig und lässt Berührungen durch. Nach dem Loslassen erscheint sie wieder. Das gilt auch für die Freiform-Leiste. Außerhalb der Knöpfe ist die Leiste immer durchlässig, man kann also auch auf ihr einen Strich beginnen.
    - Die Zeichnung wird gespeichert. „Handzeichnung löschen“ entfernt sie. Im Bearbeitungsmodus ist sie sichtbar, solange keine Strecke generiert ist.
18. **„Richtung umkehren“** (Menüpunkt, wenn eine Strecke existiert): Die Fahrtrichtung der Strecke dreht sich, und Teile mit fester Fahrtrichtung drehen mit. Auch die Handzeichnung wird umgedreht.
19. Die Startaufstellung liegt nie auf Brücke, Kuppe oder Boxengasse.
20. **Rennen** (Button „🏁 Rennen“ oben links, sobald eine Strecke existiert; auch im Menü „🏎 Rennen“):
    - Vor dem Rennen gibt es eine Lobby mit drei Bereichen:
      - **Fahrer:** Spielerliste (hinzufügen bis 6, löschen). Jeder Fahrer hat:
        - eine Farbe (antippen schaltet durch, nur freie „nice colors“)
        - einen Namen
        - eine Steuerung als Icon zum Durchschalten: Tastatur 1 (WASD), Tastatur 2 (Pfeiltasten), jedes über „🎮 Controller verbinden“ verbundene Gamepad (PlayStation-Profil: R2 Gas, L2 Bremse, linker Stick, ✕ Schießen, ○ Ablegen) oder Lenkrad. Belegte Steuerungen werden übersprungen.
      - **Rennen:** Runden (1–20), Bots (0–8), Bot-Stärke (Leicht / Mittel / Schwer)
      - **Regeln:** Schaden an/aus, Reifen an/aus, Boxenstopp-Dauer (1–20 s), Totalschaden-Dauer (1–30 s). **Ohne Boxengasse auf der Strecke sind Schaden und Reifen immer aus** (die Lobby zeigt das an).
    - Beim Start erscheint die Anzeige (Zeit, Gesamtrunden, Platzierung mit Fahrer und Runde x/N) mit dem ✕-Knopf zum Beenden. Sie liegt auf einer Fläche ohne Hindernis und ohne Strecke; Anzeige und Knopf dürfen nichts von der Strecke überdecken. Passt sie nicht, wird sie schrittweise reduziert: kleinere Schrift → ohne Namen (Farbe + Runde, in Spalten) → nur Zeit und Runde des Führenden → nur der ✕-Knopf. Danach kommt ein Countdown mit Startampel.
    - Autos fahren nur auf Straße und Rasen. Sonst prallen sie an der Bande ab, ebenso an der Mauer der Boxengasse.
    - Liegen Streckenabschnitte nah beieinander, kann man **nicht über den Rasen auf den anderen Abschnitt** wechseln: Zwischen ihnen steht eine unsichtbare Bande. An der **Brücke** kann man weder von oben auf die untere Strecke noch von unten auf die Brücke abkürzen.
    - Fahrgefühl im Stil klassischer Top-down-Racer (Vorbild „Micro Machines“ und „Corner Cutters“): sofortiges Anfahren, direktes Einlenken, leichtes Driften bei Vollgas mit Bremsspuren, federnde Banden und Zusammenstöße, bei denen sich die Autos wegdrehen.
    - Auf dem Rasen sind die Autos langsamer, haben weniger Haftung, und die Reifen nutzen sich schneller ab.
    - Mit guten Reifen liegen die Autos satt auf der Straße und driften nur bei Vollgas mit vollem Einschlag leicht. Abgefahrene Reifen machen nicht langsamer, sondern lassen das Auto in Kurven stark rutschen.
    - Zustand am Auto selbst:
      - Abgefahrene Reifen (< 25 %): das ganze Auto blinkt (schneller unter 10 %).
      - Schaden: Das Dach ist eine Schadensanzeige (gelb, orange, rot), dazu Risse und eine dunklere Karosserie. Rauch gibt es nur bei Schaden (leicht ab 60 %, dicht bei Totalschaden).
    - **Totalschaden:** Das Auto bleibt stehen und raucht für die eingestellte Zeit. Danach fährt es mit 60 % Schaden weiter.
    - **Boxenstopp:** Anhalten in der Boxengasse setzt Schaden und Reifen zurück und dauert die eingestellte Zeit. Ein Fortschrittsring wird angezeigt.
    - **Bots** fahren selbstständig, auch an die Box, wenn Schaden oder Reifen schlecht sind.
    - **Rennende:** wenn alle menschlichen Fahrer im Ziel sind (ohne Menschen: alle Autos), spätestens 25 s nach dem Sieger. Der Sieger wird mit einer Comic-Animation gezeigt: Strahlen, Starburst, „SIEG!“, Zeit, Plätze 2/3, Konfetti. Danach folgen die Buttons „Nochmal!“ und „Fertig“. Das Siegerbild ist ein Comic-Feld in der größten Fläche **ohne Hindernisse** (über der Strecke ist erlaubt); nichts davon liegt auf einem Hindernis. Überdeckt es die Rennanzeige, wird diese ausgeblendet.
    - Während des Rennens sitzen zwei Knöpfe im Kopf der Anzeige: **Ton an/aus** (wird gespeichert) und **✕ Beenden**. Escape beendet das Rennen ebenfalls.
    - **Drift-Boost:** Wer länger als ca. 0,55 s driftet, bekommt danach 0,9 s Boost (+25 % Höchsttempo, +50 % Beschleunigung, Auspuffflamme in Autofarbe).
23. **Anpassung an die Bildschirmgröße:** Objekte und Strecke behalten ihre Bezugsgröße (die Fenstergröße, in der sie angelegt wurden). Ändert sich der Bildschirm, wird das ganze Bild proportional und zentriert eingepasst; der Rand bleibt schwarz. Das betrifft Vollbild, Drehen des Geräts, ein anderes Gerät oder die Desktop-Ansicht der Artifact-Vorschau. Nichts ragt mehr über den Rand hinaus. Ist alles gelöscht, folgt die Bezugsgröße wieder dem aktuellen Bildschirm. **Passen alle Objekte, Bauteile und die Fahrbahn auf den aktuellen Bildschirm, wird nicht verkleinert:** Dann gilt der ganze Bildschirm als Fläche (Maßstab 1, links oben verankert). Nur wenn etwas hinausragen würde, wird eingepasst; im Bearbeiten-Modus zeigt dann ein weiß gestrichelter Rahmen den Rand der Fläche. Hintergrund: Mit einer gestreckten Fläche lag der Flächenrand unsichtbar im Bild, und Bauteile am sichtbaren Rand wurden fälschlich rot („zu nah am Rand“).
24. **Mehrspieler per WebRTC (Handy als Controller):**
    - **Startmenü** beim Laden: „Neues Spiel starten“ (alles wie bisher, dieses Gerät zeigt das Spiel = Host) oder „Spiel beitreten“ (Handy als Controller). Comic-Stil mit Logo und Zielflaggen-Streifen. Mit `?join=CODE` in der Adresse öffnet sich gleich das Beitreten-Formular.
    - **Code:** 6 Großbuchstaben (ohne I und O), bei jedem Wechsel vom Startmenü ins Spiel („Neues Spiel starten“) neu erzeugt (auch nach Neuladen des Hosts; Handys müssen dann neu beitreten). Er steht beim Host dauerhaft klein in einer Ecke, klein, weiß auf Schwarz, mit Statuspunkt (grün = erreichbar, grau = verbindet, rot = kein Vermittlungsserver) und Anzahl verbundener Handys. Rennanzeige und Siegerbild halten die Ecke frei. Ist der Code belegt (z. B. zweiter Tab), wird nach einigen Versuchen ein neuer gewählt.
    - **Beitreten:** Code und Name eingeben. Die Spieler erscheinen automatisch in der Fahrerliste des Hosts (Handy-Symbol, Name kommt vom Handy) und können dort mit ✕ **gekickt** werden; das Handy zeigt dann „Raus!“ und verbindet sich nicht von selbst neu. Am Handy: Wartebildschirm mit Fahrerliste, eigenem Namen (änderbar) und eigener Farbe (antippen wechselt), Runden und Bots.
    - **Während eines Rennens** Beitretende sind „pending“: Beim Host steht unten links ganz klein „⏳ Name · nächstes Rennen“. Am Handy läuft das Rennen als Zuschauer (Kamera folgt dem Führenden). Beim nächsten Start (auch „Nochmal!“) oder nach „Fertig“ kommen sie in die Fahrerliste.
    - **Handy im Rennen:** Steuerung am Rand, wählbar in der Lobby („Steuerung am Handy“: 🔘 Tasten / 🕹️ Joysticks, gespeichert in `obstacleracer.cmode`) und im Rennen über den Knopf neben Ton/✕:
      - **Tasten:** links ◀ ▶, rechts Bremse/Gas; mehrere Finger gleichzeitig, Wischen zwischen Tasten wechselt sofort.
      - **Joysticks:** zwei analoge Joysticks, die unter dem Finger erscheinen: links lenken (x-Achse), rechts Gas (hoch) / Bremse (runter); Totzone 12 %.
      - In beiden Ansichten oben links **Ablegen** und oben rechts **Feuer**.
      - **Querformat wird eingefordert:** Auf Smartphones (grober Zeiger, kurze Bildschirmseite < 600 px) deckt hochkant ein Hinweis „Bitte das Handy quer halten“ alles ab; wo möglich mit Knopf „Vollbild & quer“ (Vollbild + `screen.orientation.lock`). Tablets dürfen hochkant bleiben. In der Mitte eine mitfahrende Ansicht, die auf dem eigenen Auto bleibt (gestrichelter Ring). Der Zoom folgt dem Tempo: langsam nah, schnell weiter heraus mit Blick nach vorn. Anzeige: Platz, Runde, Zeit, Schaden/Reifen (wenn aktiv). Countdown groß, am Ende Platz und Ergebnisliste.
    - Vollwertiger Controller: Vibration bei eigenen Ereignissen (Stoß, Drift, Boost, Überholen, Runde, Ziel, Startampel), eigener Motorklang und eigene Ereignis-Sounds (Ton-Knopf am Handy), Bildschirm bleibt an (Wake Lock). Tastatur am Handy/Laptop geht auch (Pfeile/WASD/Leertaste).
    - **Immer auf dem aktuellen Stand:** Der Host ist die einzige Wahrheit; Handys zeigen nur seinen Zustand. Bricht die Verbindung ab, verbindet sich das Handy selbst neu (auch nach Neuladen des Hosts) und bekommt sein Auto zurück. Ein Handy, das 20 s weg ist, verschwindet aus der Lobby-Liste.
    - Höchstens 12 Fahrer (Farben), davon höchstens 6 lokale.
    - **QR-Code:** Unter dem Code steht beim Host ein kleiner QR-Code (≈ 74 px, Fehlerkorrektur L). Er enthält nur den Beitrittslink `…/index.html?join=CODE` (und `&peer=…`, falls der Host einen eigenen Vermittlungsserver nutzt). Antippen vergrößert ihn; erneutes Antippen schließt.
    - **Ausweichen:** Code+QR-Code und der „Rennen“-Knopf weichen **einzeln** aus. Start: oben links, Knopf rechts daneben. Beide sitzen immer am Bildschirmrand. Überdeckt beim Bearbeiten (schon während des Schiebens) irgendein Teil eines Hindernisses oder Streckenteils (ganze Fläche + 8 px), eine Handzeichnung oder die Fahrbahn einer vorhandenen Strecke ihren Platz, rücken sie zur nächstgelegenen freien Stelle am Rand; sie überlappen sich nicht und meiden den Vollbild-Knopf. Der **Streckengenerator lässt beide aus** (je ein rechteckiges Hindernis, das an anliegenden Rändern über den Bildschirm hinausreicht). Rennanzeige und Siegerbild halten sie ebenfalls frei. Während Rennen und Generierung bleiben sie stehen.
    - **Scannen am Handy:** Im Beitreten-Formular gibt es „📷 QR-Code scannen“: Kamera (Rückseite) im Vollbild mit gelbem Rahmen, erkannt wird ein Beitrittslink oder ein reiner 6-Buchstaben-Code. Erkennung mit der eingebauten `BarcodeDetector`-API (Android/Chrome); fehlt sie (z. B. iPhone), wird `jsQR.min.js` erst dann nachgeladen. Ist ein Name eingetragen, tritt das Handy sofort bei, sonst springt der Fokus ins Namensfeld. Nennt der Link einen anderen Vermittlungsserver, wird die Seite mit diesem Link neu geladen. Der Scan über die normale Handy-Kamera-App öffnet den Link ebenfalls direkt. Fehlermeldungen auf Deutsch: Kamera abgelehnt, keine Kamera, kein https.
    - **Verbindungsweg** steht am Handy im Wartebildschirm: „direkt im WLAN“, „direkt über das Internet“ oder „über Relay-Server (Internet)“ (aus `getStats`, ausgewähltes ICE-Kandidatenpaar).
    - **Nicht im selben WLAN:** PeerJS nutzt standardmäßig Google-STUN (`stun.l.google.com:19302`, direkte Verbindung durch die meisten Router) und als Rückfall die kostenlosen TURN-Relays von PeerJS (`eu-0`/`us-0.turn.peerjs.com:3478`). Das funktioniert ohne weitere Einstellungen, aber mit mehr Verzögerung; die Interpolation passt sich an.
22. **Vollbild-Knopf** dauerhaft ganz oben rechts (`#fsBtn`), in allen Modi: Bearbeitung, Projektion und Rennen. Er schaltet hin und her, das Symbol zeigt den Zustand. In der Projektion ist er fast durchsichtig (28 %) und wird bei Hover/Fokus voll sichtbar. Rennanzeige und Siegerbild halten die Ecke frei.
    - Verweigert der Browser das Vollbild, erscheint eine Erklärung mit Grund und Ausweg statt stiller Untätigkeit:
      - **iPhone:** Apple erlaubt Vollbild nur für Videos, in allen iPhone-Browsern und auch in der Desktop-Ansicht.
      - **Eingebettet:** Ein Rahmen ohne Vollbild-Freigabe, z. B. in der Claude-App oder der Artifact-Ansicht (fremde Domain). Ausweg: Browser-Vollbild mit F11 bzw. Ctrl+Cmd+F.
      - Sonst: allgemeine Ablehnung.
      - Dazu eine Zeile „Technisch: …“ zur Diagnose.
21. **Sound-Konzept** (alles per Web Audio synthetisiert, keine Audiodateien):
    - **Musik ist die Hauptebene:** dynamische Musik (Am–F–C–G, 136 BPM). Mit der Intensität kommen Schichten dazu: Kick und Bass immer, dann Hi-Hats, Snare, Arpeggio, Stabs. Die Intensität steigt, je enger das Feld beieinander liegt; in der letzten Runde (des Führenden) steigt sie stark, und das Tempo geht auf 152 BPM.
    - **Motoren nur als Textur darunter:** Alle Autos nutzen denselben Motorklang. Die Tonhöhe folgt dem Tempo, die Lautstärke dem Betrag der Tempoänderung (Gas geben und Bremsen laut, konstantes Fahren fast still). Alle Motoren zusammen laufen über einen Bus mit fester Obergrenze.
    - **Priorisierung:** Höchstens 2–3 Motoren sind laut, nämlich Zweikämpfe (geringer Abstand), Überholer und der Führende, menschliche Fahrer leicht bevorzugt. Alle anderen werden geduckt (12 %).
    - **Ereignis-Sounds** (kurz, prägnant, im Stereobild an der Position des Autos): Drift, Kollision, Boost, Überholen, Rundenabschluss, letzte Runde, Zieleinlauf, Sieger-Fanfare, Startampel-Töne.
    - **Jedes Ereignis ist gleichzeitig am Auto sichtbar:** Drift → Partikel in Autofarbe + Bremsspuren; Kollision → Funken + Splitter in Autofarbe; Boost → Auspuffflamme + Ring; Überholen → Ring + „▲“; Runde → Ring + „R x/N“; letzte Runde → „LETZTE RUNDE!“; Ziel → Konfetti-Explosion + 🏁. Kräftiges Beschleunigen zeigt eine kleine Auspuffflamme.
    - **Persönliches Feedback** über die Vibration des eigenen Gamepads (Gas, Driften/Grip-Verlust, Rasen, Stöße), unabhängig vom Ton-Knopf. Den Controller-Lautsprecher (z. B. DualSense) können Browser nicht ansprechen, das geht daher nicht.


25. **Anleitung** als eigene Seite `anleitung.html`, erreichbar über den Knopf „📖 Anleitung – so funktioniert's“ im Startmenü (unter den beiden großen Knöpfen). Stil einer modernen Produkt-Infoseite: schwarz, große Systemschrift, Verlaufstexte, Glas-Navigation oben mit Sprungmarken und „Spielen ▸“. Inhalt (Stand Version 6.3), beim Scrollen animiert bzw. interaktiv:
    - **Hero** (Sticky, scrollgesteuert): Fläche mit Beamerlicht → echte Gegenstände fallen ein → werden schwarz mit gestrichelter Kontur → Strecke zeichnet sich → Autos fahren.
    - **Vier Schritte** zum Start (Karten), **Hindernisse** mit interaktiver Form (ziehen, Ecken skalieren, Drehgriff mit 15°-Einrasten, Formwechsel), **Streckenteile** als Kacheln (alle 10 Teile gezeichnet, antippen/hover zeigt ein fahrendes Auto) plus Einrasten, Rot-gestrichelt, Fahrtrichtung.
    - **Streckengenerator** (Sticky): Strecke zeichnet sich um Hindernisse; danach Bedienleiste mit Größe, Kurven, „🎲 Neu generieren“ (Strecke morpht) und „⇄ Richtung“. Karten zu Handzeichnung, Maßstab, Einpassen.
    - **Rennen**: Live-Rennen mit 4 Autos, Bremsspuren und Anzeige im Spielstil; Zähler 12 Fahrer / 8 Bots / 20 Runden; Kacheln mit Animationen zu Drift-Boost, Schaden, Reifen, Boxenstopp.
    - **Handy** (Sticky): Handy-Mockup in drei Schritten (Startmenü → QR-Scan → Controller mit mitfahrender Kamera).
    - **Steuerung**: Tastatur 1/2 (Tasten leuchten bei echtem Tastendruck, sonst kleine Demo), Gamepad, Handy; **Tipps & Antworten** (Aufklapp-Liste); Abschluss mit „Jetzt spielen“ und „Mit dem Handy beitreten“ (`index.html?join=` öffnet direkt das Beitreten-Formular).
    - Alles mit Canvas 2D ohne Bibliotheken; nur sichtbare Szenen werden gezeichnet; `prefers-reduced-motion` wird beachtet. Die Anleitung ist ein einmaliger Stand und wird nicht automatisch mit neuen Funktionen aktualisiert.

26. **Lenkrad als Steuerung** (eigener Controller „Mini-Lenkrad“: ESP32-C3, Lenk-Poti, Abzug für Gas/Bremse, Motor für Force Feedback):
    - Verbindung per **Web Bluetooth** (Chrome/Edge auf Windows, macOS, Android; nicht Safari/iPhone; nur über https oder localhost). In der Lobby gibt es „🛞 Lenkrad verbinden“, danach steht das Lenkrad als eigene Steuerung neben Tastatur, Gamepad und Handy (Icon Lenkrad mit Nummer, durchschaltbar wie alle anderen).
    - Beim Verbinden bekommt der erste Fahrer mit Tastatur das Lenkrad, sonst wird ein neuer Fahrer „Lenkrad N“ angelegt. Das Lenkrad wackelt kurz zur Bestätigung.
    - Je Lenkrad eine Zeile in der Lobby: Name, Status, Knopf „Mitte setzen“ (speichert die aktuelle Lenkrad- und Abzugstellung im ESP als Mitte).
    - Lenkwinkel ±90° (`WHEEL.LOCK`) entspricht vollem Einschlag, ±1,5° Totzone. Gas und Bremse sind stufenlos.
    - Bricht die Verbindung ab, verbindet sich das Spiel selbst neu, ohne erneute Geräteauswahl. Ohne frische Daten (> 0,5 s) gilt das Lenkrad als losgelassen.
    - Mehrere Lenkräder gleichzeitig sind möglich. Das genaue Protokoll steht im Abschnitt „Lenkrad-Protokoll“.

27. **Force Feedback am Lenkrad** (nur Lenkräder mit Funktion „Force Feedback“, siehe Protokoll):
    - **Rückstellkraft:** zieht zur Mitte, wird mit dem Tempo härter. Auf Rasen, mit abgefahrenen Reifen und beim Driften wird das Lenkrad leichter.
    - **Drift / Traktion:** Beim Rutschen zieht das Lenkrad in die Gegenlenkung (Heck bricht nach links aus → Zug nach rechts) und rubbelt fein (38 Hz). Durchdrehende Räder beim Anfahren rubbeln leicht (55 Hz). Rasen rubbelt grob (14 Hz).
    - **Aufprall an der Bande:** Stoß in Drehrichtung des Autos, Stärke nach Aufprallwucht.
    - **Gegnerkontakt:** Stoß bei Zusammenstößen mit anderen Autos, gleiche Richtung wie der Drehimpuls des Autos.
    - **Absturz / Totalschaden:** harter Schlag, danach ist das Lenkrad schlaff und rubbelt langsam (8 Hz), solange das Auto raucht.
    - Vor dem Start, in der Box und im Ziel nur Rückstellkraft. Nach dem Rennen und ohne Daten (> 0,5 s) schaltet der ESP auf seine eigene leichte Rückstellung zurück.

28. **Schießen und Ablegen** an allen Steuerungen (seit v7.14 mit Wirkung, siehe Anforderung 37):
    - Tastatur 1: **Strg links** schießen, **Shift links** ablegen. Tastatur 2: **Strg rechts** / **Shift rechts**.
    - Gamepad (seit v7.11 PlayStation-Profil): **✕** schießen, **○** ablegen; R2/L2 sind Gas/Bremse.
    - Handy: eigene Knöpfe Feuer/Ablegen (Tasten- und Joystick-Ansicht); Handy mit Tastatur: Strg/Shift.
    - Lenkrad: zwei Daumentaster hinten am Kopf, **A** schießen, **B** ablegen (Byte 6 der Eingabe, Bit 0/1). Im Windows-Gamepad-Modus des ESP sind es Knopf 1 (A) und 2 (B).
    - Ausgelöst wird beim Drücken (Flanke) über `carActions()` → `carAction(c, 'fire' | 'drop')` (Zähler `c.acts` bleibt für Tests).
    - Damit Strg+W den Tab nicht schließt: im Vollbild Keyboard-Lock (Chromium), sonst fragt der Browser während eines Rennens vor dem Verlassen nach (`beforeunload`). Strg+S/D usw. werden im Rennen abgefangen.

29. **Native App-Hüllen** (Ordner `apps/`): Android TV (XGIMI Halo), Android-Smartphone, iPhone, Windows, Samsung Smart TV (Tizen).
    - Nur eine leere Hülle, die die Web-App im Vollbild ausführt. Die App wird **einmal** gebaut; Web-Änderungen kommen als Update ohne Neubau.
    - Beim Start kurze Online-Prüfung (höchstens 4 s, der Bildschirm bleibt schwarz). Geladen werden nur geänderte Dateien. Ohne Netz startet sie sofort mit dem lokalen Stand.
    - Offline voll spielbar: Die Web-App liegt in jeder App als mitgelieferte Kopie bei. Für Mehrspieler braucht es weiterhin Internet (PeerJS-Vermittlung).
    - Was länger dauert, lädt im Hintergrund fertig und gilt beim nächsten Start. Im Startmenü erscheint dann „Update bereit – jetzt neu starten“.

30. **Nachbesserungen 2027-01-01:**
    - **App beenden:** In den Apps (Android TV, Android, Windows) gibt es „⏻ App beenden“ im Startmenü und im Menü (langes Drücken). iOS erlaubt Apps kein eigenes Beenden, dort fehlt der Eintrag.
    - **Streckengröße „Groß“ nutzt die ganze Fläche:** Die Runde reicht bis an die Ränder und in die Ecken.
    - **Mauszeiger im Projektionsmodus:** In der Windows-App bleibt er immer sichtbar. Im Browser verschwindet er erst nach 2,5 s ohne Bewegung (vorher sofort), damit „Rennen“ und ✕ erreichbar bleiben.
    - **Rennstart schaltet in den Projektionsmodus**, falls man noch im Bearbeitungsmodus ist.

31. **Nachbesserungen 2027-01-01 (2):**
    - **Scrollen mit der TV-Fernbedienung:** Zeiger an den Rand einer scrollbaren Liste (oder des Bildes) schieben und weiterdrücken, dann scrollt die Liste. Kanal/Seite ± blättert seitenweise. „OK zweimal“ = Greifen (Ziehen ohne OK festzuhalten, denn OK und Steuerkreuz lassen sich nicht gleichzeitig drücken).
    - **Keine Überlagerungen:** Code, QR-Code, Rennen-Knopf, Vollbild-Knopf, Hindernisse, Streckenteile, Fahrbahn und alle Fenster (Rennen-Menü, Einstellungen, Hinweise) dürfen sich nicht überdecken. Nur das Kontextmenü zum Streckenbau darf als Überlagerung aufgehen.
    - **Ton-Knopf am Handy:** Der Ton-Knopf des Beamers erschien am Handy im Rennen (besonders nach Vollbild) riesig über allem. Am Handy gibt es nur die eigenen Knöpfe.
    - **Wiese im Bild:** Bei „Groß“ liegen Fahrbahn, Curbs und Wiese innerhalb des Bildes. Nur wenn der Generator sonst keine gültige Runde findet, darf die Wiese hinausragen.

32. **Nachbesserungen 2027-01-01 (3):**
    - **Symbol „App beenden“:** Das Zeichen ⏻ fehlt in den Android-TV-Schriften (erschien als Kästchen mit X). Es ist jetzt eine kleine SVG-Grafik (`POW_SVG`).
    - **Greifen am TV ohne Menüs:** Beim Greifen (Doppel-OK) darf die Seite kein langes Drücken erkennen. Die Hülle setzt dafür `window.__tvGrab`, `startLP()` löst dann nicht aus.
    - **Lenkung wie ein Auto:** Die Lenkeingabe ist ein Lenkwinkel. Im Stand dreht sich das Auto nicht; erst wenn es rollt, fährt es einen Bogen (seit Version 7.5: kleinster Wendekreis 0,6 Wagenlängen, volle Drehrate schon bei geringem Tempo).
    - **Besserer Motorklang:** nachgebildeter Vierzylinder mit 4-Gang-Getriebe (Drehzahl steigt, beim Hochschalten Abfall mit kurzer Zugkraftpause), Klangfarbe nach Last (unter Gas kräftig und rau, ohne Gas gedämpft). Gleiche Klangerzeugung am Beamer und am Handy.

33. **Hüllen ohne Logik, Samsung-TV (2027-01-01):** Keine App-Hülle darf Bedienlogik enthalten, die sich ändern könnte; sie werden einmal installiert und nie wieder. Die Fernbedienungs-Bedienung liegt deshalb komplett in der Web-App. Zusätzlich gibt es eine Hülle für Samsung Smart TV (Tizen).

34. **Fahrgefühl, Lenkrad am TV, portable exe (2027-01-01):**
    - **Mehr Kontrolle, kein Kleben an der Bande.** Die Fahrphysik ist ein eigenes Modul (`drive.js`) mit Stellschrauben-Tabelle und Prüfstand (`tools/drive_test.js`), damit man das Fahren gezielt und messbar verbessern kann, ohne den Rest anzufassen.
    - **Bluetooth-Lenkrad am Beamer (Android TV).** Die Android-WebView hat kein Web Bluetooth. Die Android-Hülle bekommt deshalb einen allgemeinen Bluetooth-LE-Baustein (Hülle 3). Die Web-App baut daraus `navigator.bluetooth` nach, mit eigener, fernbedienbarer Geräteauswahl. Dafür ist einmalig die App-Version 3.0 nötig.
    - **Keine Kontextmenüs beim Greifen am Beamer.** Die Android-WebView meldet langes Halten des Fingers zusätzlich als `contextmenu`. Das wird jetzt ignoriert; bei Touch öffnet nur das eigene lange Drücken ein Menü, beim Greifen gar keins.
    - **Windows als eine einzige portable exe.** `ObstacleRacer.exe` allein reicht, ohne ZIP und ohne Installation. Daten liegen neben der exe.

35. **Lenkrad-Suche am Beamer, sichere Fläche am Handy, Bot-Stärke (2027-01-01):**
    - **Lenkrad am Beamer nicht gefunden** (am PC und am Handy schon): Die Geräteauswahl erkennt jetzt die Ursache und sagt, was zu tun ist. Werden gar keine Geräte gefunden, blockiert Android (bis Version 11) die Suche wegen ausgeschaltetem Standort. Werden andere Geräte gefunden, aber kein Lenkrad, ist es meist noch mit Handy oder PC verbunden und dadurch unsichtbar. „Alle Geräte zeigen“ listet alles Gefundene.
    - **Kamera-Loch und runde Ecken:** QR-Code, Code, Knöpfe, Menüs, Renn-Anzeige und Handy-Controller dürfen nicht hinter der Kamera oder in abgerundeten Ecken liegen.
    - **Bots zu stark:** einstellbare Bot-Stärke Leicht / Mittel (Standard) / Schwer; bei Leicht und Mittel ein Gummiband, damit Rennen knapp bleiben.

36. **Aufzeichnung, ein Dialog für alle Controller, Lenkrad in der Windows-App (2027-01-01):**
    - **Fahrtenschreiber:** Weil das Lenkrad manchmal keine Eingaben mehr annimmt, lässt sich jedes Rennen aufzeichnen (Lobby: „Aufzeichnen“). Aufgezeichnet werden Lenkrad-Rohdaten, die Eingaben, die beim Auto ankommen, der Fahrzustand und Ereignisse wie Verbindungsabbrüche. Markierungen setzt man mit F8 oder A+B am Lenkrad. Die Datei wird beim Verlassen des Rennens gespeichert und mit `tools/rec_analyze.js` ausgewertet, um Steuerung und Fahrgefühl zu verbessern.
    - **Ein Dialog für alle Controller** (Entscheidung des Nutzers: „Ein Dialog für alles“): „🎮 Controller verbinden“ sucht Bluetooth-Lenkräder und zeigt gekoppelte Gamepads. Was mit dem Renngerät gekoppelt ist (Gamepads, Fernbedienungen), wird ignoriert, bis man es dort auswählt (Taste 1 s halten oder antippen). Verbundene Geräte lassen sich in der Lobby trennen.
    - **Erste Aufzeichnung ausgewertet (v7.8):**
      - **Befund 1, Funkstille:** Mitten in der Fahrt (78° Einschlag, Vollgas, schnelle Lenkbewegung) hörte das Lenkrad auf zu senden. Windows führte die Verbindung noch 9,6 s als „verbunden“, bis ein Force-Feedback-Schreiben scheiterte (0x800704C7). Danach dauerte das Wiederverbinden 2,6 s, also 12,2 s ohne Steuerung. In den 1,5 s dazwischen hielt das Spiel Vollgas und vollen Einschlag, das Auto traf dreimal die Bande.
      - **Befund 2, langsamer Takt:** Windows liefert die Meldungen durchgehend alle 60 ms gebündelt (6 Stück je Lieferung), also nur 17× pro Sekunde. Die Eingabe ruckelt und kommt bis zu 60 ms verspätet an.
      - **Maßnahmen:** Gas und Bremse werden nach 300 ms Stille losgelassen, die Lenkung bleibt (`WHEEL.HOLD`). Ein Wächter trennt nach 1,5 s Stille selbst und verbindet neu (`WHEEL.KICK`, Ereignis `wheelWatchdog`). Die Windows-Hülle 2.1 fordert ab Windows 11 22H2 den schnellen Takt an (`RequestPreferredConnectionParameters(ThroughputOptimized)`). Das Force Feedback wird mit aufgezeichnet (Tabelle `x`).
      - **Offen:** die Ursache der Funkstille. Verdacht: Der Motorstrom bei großem Einschlag und schneller Bewegung bringt den ESP zum Absturz (Brownout), oder die Funkverbindung bricht ab. Die nächste Aufzeichnung zeigt, welches Force Feedback unmittelbar vorher gesendet wurde. Nach einem Neustart des ESP müsste die laufende Nummer neu beginnen, falls die Firmware sie beim Start auf 0 setzt.
    - **Zweite Aufzeichnung, Aussetzer und Fahrverhalten (v7.9):**
      - Der schnelle Takt greift: 15 ms statt 60 ms (`link: "schnell:Success"`). Der Wächter verkürzte die Aussetzer auf ~3 s.
      - **Muster der Aussetzer:** Alle drei (in beiden Aufzeichnungen) kamen im selben Moment, in dem das Gas mit einem Ruck von niedrig (47/57/103) auf 255 sprang. Sie kamen nicht bei großem Einschlag und nicht bei starkem Force Feedback (vorher z. B. nur Feder 77). Übergänge auf 255 von einem hohen Wert (> 170) gab es über 90-mal ohne Aussetzer. Verdacht: Hardware im Lenkrad (Wackelkontakt/Spannungseinbruch beim schnellen Durchziehen des Abzugs) oder ein Firmware-Fehler bei Vollausschlag. Die laufende Nummer beginnt nach jedem Wiederverbinden neu. Vorschlag an den Nutzer: im Stand den Abzug mehrmals ruckartig durchziehen; Reset-Grund des ESP auslesen (`esp_reset_reason()`, Brownout?).
      - **Fahrverhalten** (beide Aufzeichnungen): 25–28 % der Zeit auf dem Rasen, 12 % mit Lenkung am Anschlag (das Lenkrad steht dann bis 118° weit, ab ~88° ohne Wirkung), Bremse nie benutzt, in engen Kurven 82–85 % Tempo (Bot 53–60 %). Verzögerung Eingabe → Drehung ~135 ms.
      - **Ursache gefunden:** Das Höchsttempo wurde nicht eingehalten. Der Motor schob mit voller Kraft gegen eine schwache Abregelung (`topPull` 3/s); im Gleichgewicht ergab Vollgas bis 157 %, 30 % Gas noch 120 %. Dadurch war der Gas-Abzug fast ohne Einfluss aufs Tempo, und das Auto kam zu schnell in die Kurven. Der Prüfstand hatte es gemessen („Tempo 155 %“), die Grenze prüfte aber nur „> 60 %“.
      - **Maßnahmen:**
        - Antrieb neu: Der Schub fällt zum Zieltempo ab, Zieltempo = Höchsttempo · Gas^(1/3) (Halbgas ≈ 80 %).
        - Analoge Eingaben (Lenkrad, Stick, Handy-Joystick) ohne Tastatur-Glättung: Einlenken 83 statt 133 ms.
        - Wächter nach 1,0 s, erster neuer Versuch sofort.
        - Bot-Stärken neu eingestellt auf die Zeiten aus v7.6.
        - Die Fahrauswertung ist fest in `rec_analyze.js`.
    - **Dritte Aufzeichnung (v7.9.2), erste mit dem neuen Antrieb:**
      - Rasen 17 % (vorher 27 %), über Höchsttempo 0 % (vorher 36 %), Drift 4 % (vorher 13 %), Vollgas 42 % (vorher 18 %).
      - Kein Rasen-Ausflug mehr mit der Lenkung am Anschlag: Das Auto schafft jetzt jede Kurve. Die übrigen Ausflüge kommen an Kurvenausgängen und in S-Kurven mit Vollgas bei 90 %+ Tempo (Lenkung zu spät umgelegt, Strecke nur 2,1 Wagenlängen breit). Das ist Fahrlinie, keine Physikgrenze.
      - Verzögerung Eingabe → Drehung 83 ms (vorher ~135 ms). Beste Runde 8,9 s, schneller als der Bot auf Mittel (~11 s).
      - **Aussetzer:** Auch der vierte kam 45 ms nach dem Sprung des Gases auf 255. Über alle drei Aufzeichnungen (166 Sprünge auf 255 in 127 s): Von 42 schnellen Durchzügen (≥ 70 in 30 ms) endeten 3 im Aussetzer, von 124 langsamen 1. Zufällig läge ein Sprung nur mit ~9 % Wahrscheinlichkeit so kurz vor einer Pause, bei 4 von 4 Pausen also praktisch ausgeschlossen. **Die Ursache liegt im Lenkrad:** Der Abzug schlägt an den Anschlag → Wackelkontakt/Spannungseinbruch oder Firmware-Fehler bei Vollausschlag.
      - Wächter jetzt nach 0,6 s (Prüfung alle 100 ms). In keiner Aufzeichnung gab es eine normale Pause über 150 ms. `rec_analyze.js` zeigt das Gas vor jeder Pause.
    - **Vierte Aufzeichnung, Lenkrad-Testseite, tempoabhängige Lenkung (v7.10):**
      - **Aussetzer:** Der Nutzer vermutet, dass das Vollgas eine Folge des Abbruchs ist, nicht die Ursache. Die Daten stützen das: Im selben Moment, in dem das Gas auf 255 springt, springt auch der Lenkwinkel um 12–16° in einer einzigen Meldung (15 ms). Das sind in jeder Aufzeichnung die größten Winkelsprünge überhaupt; normal sind höchstens ~8° (99,9 %). Beide Sensoren spinnen also gleichzeitig, ~45 ms bevor das Lenkrad verstummt: ein elektrischer Einbruch (Versorgung/Masse, evtl. durch den FFB-Motor), kein Bedienfehler.
      - **Testseite `lenkrad.html`** (Wunsch des Nutzers: „die Werte als fortlaufende Kurven, um die Aussetzer grafisch zu sehen und das Problem zu isolieren“). Erreichbar im Dialog „Controller verbinden“ → „📈 Lenkrad-Test“.
        - Kurven für Winkel, Gas, Bremse, Tasten und Meldungsabstand; Fenster 5–60 s; anhalten und zurückblättern.
        - Automatisch markiert: Pausen > 100 ms (rot), Sprünge > 10° bzw. Pedal > 120 in einer Meldung (orange), Nummernlücken, Abbrüche.
        - Vergrößerung des letzten Aussetzers (1 s davor, jede Meldung ein Punkt).
        - Force-Feedback-Schalter (aus / Kraft 0 / Feder leicht–stark / Rubbeln / Stoß je Sekunde / wie im Rennen), um die Motorlast als Ursache zu prüfen.
        - Wächter wie im Spiel (0,6 s, Schonfrist 1,5 s nach dem Verbinden), Markierung mit der Leertaste.
        - Speichern als `obstacleracer-lenkradtest-….json` (Tabellen `w`, `e`, `x`).
        - Nutzt `bleshim.js` und läuft damit auch in den Apps (Windows 2.x, Android 3.x) und in Chrome/Edge.
      - **Schlangenlinien:** Auf Geraden (Radius > 15 WL, > 60 % Tempo) drehte das Auto im Mittel mit 1,23 rad/s hin und her (nötig ≈ 0); die Lenkung lag im Mittel bei 0,36. Bei Höchsttempo ergaben 18° Lenkrad 0,69 rad/s, voller Einschlag einen Radius von 2,0 WL, also viel zu scharf. Maßnahme, wie in Arcade-Rennspielen üblich (tempoabhängige Lenkung):
        - `yawHighSpeedCut` 0,18 → 0,5 mit Verlauf `yawCutPow` 1,5: bei mittlerem Tempo fast volle Lenkung, bei Höchsttempo halbe.
        - Für analoge Eingaben `steerExpo` 0,35 · Tempo: um die Mitte feinfühliger, voller Einschlag bleibt voll.
        - Ergebnis bei Höchsttempo: 18° Lenkrad → 0,28 rad/s (2,5-mal ruhiger), voller Einschlag → Radius 3,2 WL. Enge Kurven (1,8–2,3 WL) gehen bis ~85 % Tempo. Einlenken analog 67 ms.
      - Bots sind dadurch ~12 % langsamer (Mittel 36–39 s statt 33 s). Bewusst so gelassen: Der Nutzer ist deutlich schneller als der Mittel-Bot (8,9 gegen ~11 s pro Runde).
    - **Gamepad im PlayStation-Profil, Vibration, Höchsttempo nach Strecke (v7.11):**
      - Wunsch des Nutzers: R2 = Gas stufenlos, L2 = Bremse stufenlos, linker Stick lenkt, ✕ (Taste 0) = Schießen, ○ (Taste 1) = Ablegen. Steuerkreuz links/rechts lenkt, hoch/runter als Ersatz für Gas/Bremse; Abzüge mit Totzone 0,04.
      - Force Feedback am Gamepad über `vibrationActuator.playEffect('dual-rumble')` (DualShock/DualSense/Xbox in Chrome/Edge/WebView2), alle ~80 ms 120 ms lang (`padFFB`):
        - stark: Stöße aus `ffbKick` (Bande, Gegner, Totalschaden), klingen ab;
        - schwach: Rasen, Drift, durchdrehende Räder;
        - Totalschaden rüttelt.
        - Beim Rennende `reset()` (`padFFBOff`).
      - Höchsttempo: `vmax = hw0 · 6,5 · vmaxF`, `vmaxF = clamp(1,04 + 0,18 · (Geradenanteil − 0,2), 1,04, 1,2)`. Geradenanteil = Anteil der Streckenpunkte mit Radius > 8 Wagenlängen (gemessen über ~1,5 Wagenlängen). Typisch: kurvig (20 %) ×1,04, gemischt (30 %) ×1,06, Oval (60–66 %) ×1,11–1,12. Die Bots fahren relativ zu `vmax` und werden mit schneller. `straight` und `vmaxF` stehen in der Aufzeichnung unter `meta.track`.
    - **Lenkrad in der Windows-App:** WebView2 hat kein Web Bluetooth. Die Windows-Hülle bekommt deshalb denselben allgemeinen Bluetooth-Baustein wie Android (Hülle 2). Einmal die exe ersetzen; sie bleibt eine einzige portable Datei.

37. **Waffen, Wiesen, App-Empfehlung, Vibration überall (v7.14, 2027-01-01):**
    - **Schießen** (`WPN`, `carAction`, `weaponsUpdate`): 5 Schuss, lädt nach (1 Schuss je 4 s). Das Geschoss kommt vorne aus dem Auto (1,7 · vmax plus halbes Eigentempo), fliegt in kleinen Schritten (kein Tunneln), prallt bis zu 6-mal an Banden, Hindernissen und Korridorgrenzen ab (Normale aus 8 Nachbarpunkten geschätzt, Spiegelung) und schlägt beim 7. Kontakt ein (`impactFx`). Trifft es vorher ein Auto (Abstand < 0,42 WL; der Schütze ist 0,35 s sicher), dreht sich dieses. Lebensdauer höchstens 5 s.
    - **Ölflecken:** Ablegen nur mit Vorrat (höchstens 3) aus **Geschenken**: goldene, leuchtende, hüpfende Pakete, tauchen alle 7–14 s an zufälliger Stelle der Fahrbahn auf (höchstens 3, nicht nahe Start/Autos/Öl, nicht unter Brücken), verschwinden nach 22 s (blinken vorher). Der Fleck liegt 0,75 WL hinter dem Auto, hält 30 s (verblasst am Ende), der Leger ist 1,2 s sicher.
    - **Dreher** (`spinStart`, `spinStep`): 1,6 s, 2 Umdrehungen, schnell los und auslaufend; Endwinkel = Ausgangswinkel ± 10° (zufällig). Die Physik läuft mit Blick in Fahrtrichtung und leichtem Schub (`SPIN_INPUT` 0,3), deshalb bleibt die Bewegungsrichtung erhalten (gemessen 0,2–1,4° Abweichung auf der Geraden, ~80 % Tempo danach). Während des Drehens keine Eingaben. Lenkrad/Gamepad bekommen einen Stoß, das Handy ein Muster.
    - Anzeige am Auto (nur Spieler, `drawAmmo`): 5 Punkte (der nächste Schuss füllt sich als Tortenstück), dahinter Öltropfen für den Vorrat. Klänge: shoot, bounce, impact, spin, oil, gift.
    - Bots (`botArms`): schießen selten auf ein Auto knapp vor sich (Winkel < 8°, < 7 WL, je nach Stärke 8–25 % je Gelegenheit, danach 2,5–5 s Pause), legen Öl, wenn jemand dicht folgt.
    - Netz: Host rechnet alles. Schnappschuss hat je Auto zusätzlich Munition und Öl-Vorrat (+8 = dreht sich), `SNAP_C` 18. Gegenstände als eigene Nachricht `['it', Geschosse, Öl, Geschenke]` über den schnellen Kanal (~30/s, nur wenn es welche gibt).
    - **Saubere Bande statt überlappender Wiesen** (`fixGrass`): Reicht der Rasen einer Seite in den Bereich eines anderen Abschnitts oder bleibt nur ein dünner Streifen (< 0,25 Fahrbahnbreite, typisch Kurven-Innenseite), entfällt er; Übergänge weich (Minimum ±3 Punkte + Glättung, Reste < 0,2 Breite → 0). Einmal je Strecke (`t.gFix`), im Generator und beim Rennstart älterer Strecken. Geprüft an einer Haarnadel (innen 0, außen voll) und auf kleinen, schweren Strecken (Bots kommen durch).
    - **App-Empfehlung auf der Startseite** (`appHint`, nur im Browser): Android-Handy → APK, Android TV/Beamer → TV-APK, Windows → exe, jeweils als direkter Download von GitHub (raw, neuer Tab) mit kurzer Installationshilfe. iPhone/iPad: Hinweis, dass es keine Direktinstallation gibt, dafür „Zum Home-Bildschirm“. Mac/Linux: nichts. Nicht in eingebetteter Ansicht (Artifact: dort sind Downloads gesperrt) – die Empfehlung erscheint auf GitHub Pages. „✕“ blendet dauerhaft aus (`obstacleracer.appHint`).
    - **Vibration:** Gamepad-Fahrbahn leiser (schwacher Motor 0,012–0,04). Handy: Fahrbahnpulse 10–14 ms alle 420–160 ms (kürzere spüren viele Handys nicht); Aufruf über `vibrateC`, der die iOS-Hülle (`ObstacleShell.vibrate`) oder die Vibration API nimmt. Lehnt der Browser ab, einmal ein Hinweis; das Ergebnis (`ok`, API vorhanden, Browserkennung) geht als `diag` an den Host und steht in dessen Aufzeichnung (`clientDiag`). Ursache „Android-Browser vibriert nicht“ noch unbestätigt.
    - **iOS-Hülle 2:** allgemeiner Baustein `ObstacleShell.vibrate(JSON-Muster)` über Core Haptics (kurze Pulse als Tipp, längere als Dauer-Vibration, Stärke nach Länge), sonst `UIImpactFeedbackGenerator`. Nicht gebaut/getestet (kein Mac in der Session).

38. **Rückmeldung zu v7.14 (v7.15):**
    - „Am Handy sind immer noch die Tasten Standard“: Ursache war eine früher gespeicherte Wahl „Tasten“ (`obstacleracer.cmode`). Neuer Schlüssel `obstacleracer.cmode2`; alle starten jetzt mit Joysticks, eine neue Wahl wird wieder gemerkt.
    - „Keine Vibration, weder in der App noch im Browser“:
      - App: Die Android-WebView setzt `navigator.vibrate` nicht um. **Android-Hülle 4** (App 4.0, TV- und Handy-APK) hat deshalb den allgemeinen Baustein `ObstacleShell.vibrate(JSON-Muster)`: `VibrationEffect.createWaveform` mit Stärke nach Pulslänge (70 + 2·ms, höchstens 255), ab Android 13 als Medien-Vibration (`USAGE_MEDIA`), sonst klassisch. Einmal die neue APK über die alte installieren (gleiche Signatur).
      - Browser: Ursache unbekannt. Chrome vibriert nur nach einem Antippen der Seite und hält sich an die System-Einstellungen (Vibration/Haptik, Lautlos, Energiesparen). Neu am Handy im Warteraum: Schalter **„📳 Vibration an / aus“** (gespeichert als `obstacleracer.vib`). Antippen vibriert sofort 180 ms (mit Nutzergeste) und zeigt: abgelehnt / Browser kann nicht / „spürst du es nicht? Einstellungen prüfen“.
    - „Wiesen nicht entfernen, sondern aufteilen“: `fixGrass` v2 (`t.gFix = 2`): Reicht der Rasen in den Bereich eines anderen Abschnitts, endet er an der Mitte dazwischen; beide Seiten behalten ihren Teil. Nur wenn der Rest unter 0,1 Fahrbahnbreite liegt (Fahrbahn an Fahrbahn), entfällt er; an Hindernissen kürzt wie bisher der Generator. Strecken mit `gFix 1` (v7.14 hatte Rasen entfernt) bekommen ihren Rasen über `regrassV1` aus den Hindernissen neu berechnet (gleiche Formel wie der Generator), dann Teilung. Geprüft: Haarnadel mit 34 px Lücke → je Seite 17,7 px; mit 8 px Lücke → 0; Reparatur einer v7.14-Strecke bringt den Rasen zurück.

39. **Rückmeldung zu v7.15 (v7.16):**
    - Vibration geht in der App (Hülle 4) immer; im Browser nur, wenn am Handy „Vibration beim Klingeln“ an ist. Das ist Android/Chrome-Verhalten (die Vibration API hängt an der Klingel-Vibration), aus der Webseite nicht änderbar; der Vibrationsschalter im Warteraum sagt das jetzt und empfiehlt die App.
    - **Handy-Vibration stärker:** `VIB_GAIN` 1,4 – alle an-Zeiten (Fahrbahn, Rasen, Ereignisse) 40 % länger; in der Android-App steigt damit auch die Amplitude (70 + 2·ms). Fahrbahn jetzt 14–20 ms.
    - **Falsche Richtung** (`clientWrongWay`, nur Handy): Läuft die Geschwindigkeit länger als 1,5 s mit mehr als 12 % vmax gegen die Streckenrichtung (Tangente aus Punkt idx ± 3, Anteil < −0,5), blinkt ein rotes, durchsichtiges Overlay „⛔ Falsche Richtung!“ (`#cwrong`, 0,8-s-Takt, durchklickbar), dazu einmal Vibration 80/80/80. Richtig herum fahren baut den Zähler 4-mal so schnell ab; nach ~0,4 s ist es weg. Nicht während Dreher, Box, Totalschaden, Ziel.

40. **Kein Vibrationsschalter (v7.16.1, Wunsch des Nutzers):** Schalter „📳 Vibration an/aus“ und der Toast „einmal tippen“ sind wieder weg – macht die Oberfläche unübersichtlich. Vibration ist überall an, wo das Gerät/der Browser es kann; sonst geht sie eben nicht. Die Diagnose (`clientDiag` in der Host-Aufzeichnung) bleibt.

## Entscheidungen
| Datum | Entscheidung | Begründung |
|---|---|---|
| 2027-01-01 | Stützpunkte der Runde auf einer Superellipse (`SIZE[..].sq`: Klein 2 = Ellipse, Mittel 2,5, Groß 4) mit Radialanteil; bei „Groß“ ohne Versatz der Mitte, jeder zweite Punkt bei 93–100 % (`out`), Zielausdehnung 90–101 % | Eine Ellipse berührt ein 16:9-Bild nur an vier Stellen, und bei Mittel/Schwer zogen die nach innen gesetzten Punkte die Runde zusammen. Gemessen (1280×720, leer, je 6 Strecken) stieg die umschlossene Fläche bei Leicht/Mittel/Schwer von 41/32/22 % auf 65/57/50 %; Leicht und Mittel reichen meist bis auf 0–40 px an jeden Rand |
| 2027-01-01 | Web-Updates der Apps über `manifest.json` (Pfad, sha256, Größe je Datei; `version` = Hash über alles; `minShell`; optional `updateBase`) von GitHub Pages | Kein eigener Server. Nur geänderte Dateien werden geladen und vor der Übernahme geprüft; ein veraltetes Manifest kann nichts kaputt machen. `minShell` schützt alte Hüllen vor Web-Versionen, die neue Hüllen-Funktionen brauchen; `updateBase` erlaubt einen späteren Umzug ohne Neubau |
| 2027-01-01 | Android: Java ohne Bibliotheken, WebView mit `shouldInterceptRequest` unter `https://appassets.androidplatform.net/`; iOS: WKWebView mit eigenem Mini-Server auf `http://127.0.0.1:38217`; Windows: WinForms + WebView2 auf .NET Framework 4.8 mit Ordner-Zuordnung auf `https://appassets.obstacleracer/` | Jeweils ein sicherer Kontext (WebRTC, Kamera) mit fester Herkunft, damit `localStorage` (Strecken) über Updates erhalten bleibt. .NET Framework 4.8 und die WebView2-Laufzeit sind auf Windows 10/11 vorinstalliert, es muss also nichts zusätzlich installiert werden |
| 2027-01-01 | Bangers-Schrift liegt jetzt lokal in `fonts/` (OFL) statt bei Google Fonts | Die Apps sollen offline genauso aussehen |
| 2027-01-01 | Android-TV-Bedienung über einen Zeiger: Steuerkreuz bewegt ihn, OK tippt, OK halten = langes Drücken/Ziehen, Zurück = Escape (2× = beenden), Menü-Taste schaltet auf Pfeiltasten | Die Web-App ist für Maus/Touch gebaut; so geht alles ohne Maus. Gamepads und echte Tastaturen werden nicht abgefangen |
| 2026-12-15 | Lenkrad über Web Bluetooth mit eigenem GATT-Dienst statt als BLE-HID-Gamepad | Ein Eigenbau-Gamepad bekommt im Browser keine Vibration und landet je nach System nicht im Standard-Mapping. Der eigene Dienst liefert feine Werte und erlaubt den Rückkanal für Force Feedback. ESP32-C3 kann nur BLE, kein klassisches Bluetooth |
| 2026-12-15 | Force Feedback als Zustand (Kraft, Mitte, Dämpfung, Rubbeln) plus nummerierte Stöße, gerechnet im ESP | Der ESP regelt mit 1 kHz am Poti; das Spiel schickt nur alle 30 ms Ziele. Ein verlorenes Paket stört nicht, Stöße gehen über die Nummer nicht doppelt oder verloren |
| 2026-12-10 | Eine einzige `index.html` mit Vanilla JS und Canvas 2D, ohne Bibliotheken | Läuft überall, auch offline und direkt am Handy |
| 2026-12-10 | Alle Formen werden intern als Polygone geführt | Einheitliche Treffererkennung, Darstellung und Streckenberechnung |
| 2026-12-10 | Zwei Modi: **Bearbeitungsmodus** (Objekte mit gestrichelten Konturen und Griffen) und **Projektionsmodus** (nur Strecke und schwarze Objekte, kein Cursor) | Die Konturen helfen beim Ausrichten auf die echten Gegenstände. Bei der Projektion stören sie. |
| 2026-12-10 | Zustand wird im `localStorage` gespeichert (Schlüssel `obstacleracer.v1`) | Objekte und Strecke bleiben nach dem Neuladen erhalten |
| 2026-12-10 | Objektkoordinaten in CSS-Pixeln des Viewports | Einfach. Ändert sich die Auflösung, verschieben sich die Objekte relativ zum Bild (siehe offene Punkte). |
| 2026-12-10 | Streckengenerator über Distanzfeld und „Elastic Band“ (siehe Architektur) | Findet Wege durch Lücken und um Objekte herum, robust und schnell (ca. 20 ms pro Versuch) |
| 2026-12-10 | Feste Streckenteile werden im Generator „gepinnt“; nur die Verbindungen dazwischen werden generiert | Die Teile behalten ihre Lage und die Strecke führt garantiert durch sie hindurch |
| 2026-12-10 | Höchstens eine Brücke mit Durchfahrt und ein Start/Ziel pro Strecke | Mit einer Brücke ergibt sich genau eine Achterschleife. Mehr Brücken bräuchten eine andere Topologie. |
| 2026-12-10 | Teile werden in Einheiten der Standardbreite definiert (u = 0,14·min(W,H)) | Sie passen immer zur Strecke, unabhängig von der Auflösung |
| 2026-12-10 | Glattheitsregel: Die Innenkante darf höchstens 75 % des Kurvenradius der Mittellinie erreichen (`SMOOTH`) und muss mindestens 0,45·hw Radius behalten. Die Breite ändert sich höchstens um 0,22 Punktabstand pro Punkt (`coneLimit`). | Keine sichtbaren Knicke an Innenkanten und an Breitenwechseln |
| 2026-12-10 | An festen Teilen geht die Strecke zuerst 3 Punkte exakt geradeaus weiter. Danach folgt eine Tri-Laplace-Glättung, die die Krümmungsänderung minimiert. | Laplace- und Bilaplace-Glättung legen die stärkste Krümmung an das eingespannte Ende (wie bei einem eingespannten Balken). Tri-Laplace ergibt klothoidenartige Übergänge mit Krümmung 0 am Teil. |
| 2026-12-10 | Teil-Enden: Geradeaus weiter (bis 4 u), danach eine 90°-Kurve nach links oder rechts. Ist die Gerade 4 u lang frei, gilt das Ende als in Ordnung. | Nach einer Geraden kann die Strecke auch einfach gerade weitergehen |
| 2026-12-10 | Findet der Generator bei „Schwer“ oder „Mittel“ nichts, versucht er es nach 2,5 s eine Stufe leichter und nach 4,5 s mit „Leicht“ | Besonders mit Brücke (Acht) passen sonst oft keine glatten Strecken |
| 2026-12-10 | Reihenfolge der Runde als Tour-Problem (Knoten = Teile bzw. Ketten verbundener Teile, mit Richtung), gelöst mit Greedy + 2-opt + Or-opt | Die polare Sortierung scheitert bei vielen Teilen. Die Tour berücksichtigt Abstand, Wendewinkel und Kreuzungen. |
| 2026-12-10 | Die Strecke darf schmaler werden, wenn es sonst nicht geht: Freie Stücke bis 45 % der Standardbreite (mind. 5 px halbe Breite, früher fest 9 px), feste Teile am Übergang bis 62 % (`PIN_MIN`) | Dichte Layouts auf dem Handy mit kleinem Maßstab scheiterten an der festen Pixelgrenze |
| 2026-12-10 | Direkte Verbindungen zwischen zwei Teilen werden anders behandelt als lange freie Stücke (kurz: nur ausrunden; S-förmig: im „engen Modus“ engere Radien) | Das elastische Band blähte kurze Verbindungen zwischen dicht liegenden Teilen zu Spiralen auf |
| 2026-12-10 | Handzeichnung: geschlossen = Reihenfolge nach Linienparameter, offen = zusätzliche Kettenknoten der Tour | Einfache, robuste Nutzung der Vorgabe, ohne die Glättung zu verlieren |
| 2026-12-10 | Rennen: Befahrbarkeit über eine Oberflächenmaske aus einem Offscreen-Render statt über Geometrie | Bande, Rasen, Boxengasse und Mauer stimmen dadurch pixelgenau mit dem Bild überein, auch bei Brücke und Teilen |
| 2026-12-10 | Arcade-Fahrphysik (Längs- und Quergeschwindigkeit getrennt, Haftung dämpft das Rutschen) mit festen 1/120-s-Teilschritten | Gut steuerbar mit Tastatur und Gamepad, unabhängig von der Bildrate |
| 2026-12-10 | Rundenzählung über den Fortschritt entlang der Streckenpunkte (lokale Suche um den letzten Index) | Robust bei Abkürzungen über Rasen und an der Brücke (Kreuzung) |
| 2027-01-01 | Fernbedienungs-Zeiger in der Web-App statt in der Android-Hülle; Hülle 2 bietet nur `keys()` und `touch()` | Vorher brauchte jede Bedienungsänderung eine neue APK. Jetzt kommt alles per Web-Update, und Samsung nutzt denselben Code |
| 2027-01-01 | Samsung-Hülle lädt die Seite per `document.write` ins eigene Dokument statt hinzunavigieren | Sonst hätte die Online-Fassung (github.io) einen anderen localStorage als die Offline-Kopie; so bleiben Strecken und Einstellungen in jedem Fall erhalten |
| 2027-01-01 | Motorklang rein synthetisch (Web Audio), keine Aufnahmen: PeriodicWave-Zündpuls + halbe Ordnung + im Zündtakt moduliertes Rauschen → Sättigung → Auspuff-Resonanz → Tiefpass; virtuelles 4-Gang-Getriebe (`GEARS`, `engGear`), Steuerung in `engDrive()` | Keine Dateien und Lizenzen nötig, klingt mit Drehzahl, Last und Schalten lebendig; Obergrenze über den Motor-Bus bleibt |
| 2027-01-01 | Lenkung: Drehrate = Lenkwinkel × min(1, Tempo / (4,2 · 1,2 Wagenlängen)); keine Mindestdrehung mehr bei Gas/Bremse im Stand | Vorher drehte sich ein stehendes Auto mit Gas auf der Stelle; jetzt fährt es wie ein Auto einen Bogen |
| 2027-01-01 | Fenster (Rennen-Menü, Einstellungen, Hinweise) suchen sich mit `placePopup()` die nächste Stelle, an der sie kein Bedienelement (`uiKeep()`: Code, QR, Rennen, Vollbild, Ton, Start, Leisten) verdecken. Passt keine volle Höhe, werden sie niedriger und scrollen. Das Kontextmenü (`soft`) darf zur Not überdecken | Einfacher und robuster als feste Ecken: funktioniert bei jeder Bildgröße und jeder Lage von QR-Code und Knopf |
| 2027-01-01 | Der Vollbild-Knopf weicht jetzt wie QR-Code und Rennen-Knopf aus (`UIP.fs`): Hindernisse, Strecke und Renn-Anzeige halten Abstand zu ihm, auch ohne Mehrspieler | Vorher war nur eine feste Ecke oben rechts gesperrt; im Hochformat kollidierte die Renn-Anzeige damit |
| 2027-01-01 | TV-Scrollen über den Rand: Die Hülle ruft je Bild per `evaluateJavascript` ein kleines Skript auf (`SCROLL_JS`). Es sucht das scrollbare Element unter dem Zeiger und scrollt, wenn der Zeiger in dessen 44-px-Randstreifen liegt; solange es scrollt, bleibt der Zeiger stehen. Greifen per Doppel-OK | Funktioniert ohne Änderung an der Web-App für jede Liste; Fernbedienungen haben kein Mausrad, und OK + Steuerkreuz gleichzeitig geht nicht |
| 2027-01-01 | Generator: äußere Stützpunkte halten Abstand `Fahrbahn/2 + Curb + Rand + größte Wiesenbreite` (bei „Groß“), die Rundenmitte mindestens diesen Abstand plus eine Einheit; jeder Punkt, dessen Wiese aus dem Bild ragt, kostet in der Bewertung stark | So liegt die Wiese im Bild, wenn es irgendwie geht; ist nur eine Runde mit überstehender Wiese gültig, wird sie trotzdem genommen |
| 2026-12-14 | Die App soll über GitHub Pages ladbar sein (Branch `main`, Wurzelordner, `index.html` ist die Startseite; `.nojekyll` verhindert die Jekyll-Verarbeitung) | Top-Level-Seite ohne einbettenden Rahmen: Vollbild funktioniert (außer auf dem iPhone), Speichern über localStorage pro Domain, keine externen Abhängigkeiten |
| 2026-12-14 | Mehrspieler: Host-autoritativ, Handys senden nur Eingaben und interpolieren Zustandsbilder | Alle Geräte zeigen jederzeit denselben Spielstand; keine abweichenden Simulationen, kein Abgleich nötig |
| 2026-12-14 | Vermittlung über PeerJS (Bibliothek als `peerjs.min.js` im Repo, öffentlicher PeerJS-Server; eigener Server per `?peer=host:port`) | Kein eigener Server nötig, funktioniert mit GitHub Pages. Nach dem Verbindungsaufbau laufen die Daten direkt im WLAN (WebRTC) |
| 2026-12-14 | Zwei Datenkanäle je Handy: zuverlässig (Lobby, Start, Ereignisse) und eigener Kanal ohne Wiederholung/Reihenfolge (Eingaben, Zustandsbilder) | Ein verlorenes Paket hält nichts auf (kein Stau); das nächste Bild ersetzt es sowieso. PeerJS selbst kann das nicht (sein „unreliable“ wiederholt trotzdem) |
| 2026-12-14 | QR-Code mit `qrcode-generator` 2.0.4 (MIT, `qrcode.min.js`, sofort geladen, 20 KB) und Scanner mit `BarcodeDetector` bzw. `jsQR` 1.4.0 (Apache-2.0, `jsQR.min.js`, 130 KB, nur bei Bedarf geladen) | Klein, ohne Abhängigkeiten, offline; das große jsQR braucht nur ein Handy ohne eingebaute Erkennung |
| 2026-12-14 | Fläche bei Formatwechsel: Passt der Inhalt nicht auf den Bildschirm, wird die gespeicherte Kernfläche eingepasst und auf das Bildschirmformat **erweitert**; der Inhalt wird dazu in Weltkoordinaten in die Mitte verschoben (`ox/oy`) und beim Zurückwechseln wieder zurück. Das Bezugsmaß `m` (Streckenbreite, Teilegröße, Linien) bleibt dabei fest | Vorher blieb nach Quer → Hoch nur der alte Querrahmen klein in der Mitte; jetzt ist wieder der ganze Bildschirm Fläche, und Teile behalten ihre Größe zur Strecke |
| 2026-12-14 | Kein eigener TURN-Server: Rückfall über die Standard-STUN/TURN-Server von PeerJS | Kostenlos und schon eingebaut. Alternative bei Bedarf: Metered „Open Relay“ (kostenloses Kontingent, eigener API-Schlüssel nötig) über `config.iceServers` in `peerOpts()` |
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
  1. `prepare()` prüft über `checkPieces()` mit direktem Polygon-Abstand (`clearanceFn`):
     - höchstens eine Brücke und ein Start/Ziel
     - Asphalt und Curbs der Teile samt Verlängerung um 0,5 u (`leadPts`) frei von Hindernissen und Rand. Der Rasen zählt nicht.
     - hinter jedem Ende geht es weiter (`endExits`, `turnOk`): erst in Schritten von 0,25 u geradeaus, solange frei, bis 4 u. Von einem dieser Punkte aus muss eine 90°-Kurve mit Mindestradius nach links oder rechts passen, oder die ganzen 4 u sind frei.
     - keine Überlappung zwischen Teilen. Ausgenommen sind Punkte nahe verbundener oder sich gegenüberliegender Enden.
     - Verbindungen: `passEnds` liefert alle Enden mit Richtung nach außen. `findJoins` findet exakte Verbindungen (Abstand < 0,12 u, Winkel < 0,06), fast verbundene Paare (`near`, wird gemeldet) und gegenüberliegende Enden (`facing`).
       Verbundene Enden werden bei Zufahrt und Kurvenprüfung übersprungen. `snapPiece` lässt beim Loslassen einer Geste ein Teil einrasten.
     - Handzeichnung: `prepGuide` fügt Striche mit Lücke < 2 u zusammen. Eine Linie ist geschlossen, wenn Ende und Anfang < max(2,5 u, 20 % der Länge) auseinanderliegen. Die Linien werden mit 1,1 u Punktabstand neu abgetastet.

     Dieselbe Prüfung zeichnet ohne Strecke bei jedem `draw()` die rote Live-Anzeige (`drawPieceIssues`).

     Danach baut `buildField()` ein vorzeichenbehaftetes Distanzfeld (nur Hindernisse) auf einem Raster (Zelle ≈ min(W,H)/110).
  2. Grobe Reihenfolge der Runde. Es gibt drei Verfahren:
     - **`guideItems`** bei geschlossener Handzeichnung: Teile und Kontrollpunkte werden nach ihrem Parameter entlang der Zeichnung sortiert.
       Die Laufrichtung der Zeichnung wird an Teilen mit fester Richtung ausgerichtet.
     - **`tourItems`** bei Verbindungen, offenen Zeichnungslinien oder ab 4 Teilen, sonst zufällig in 50 % der Fälle:
       - Knoten sind Ketten verbundener Teile (`chainNodes`), Zeichnungslinien und Füllpunkte (`fillers`).
       - Kantenkosten (`edgeCost`, richtungsabhängig): Abstand, Wendewinkel × Radius × 1,5, Strafe für sehr kurze Verbindungen, Hindernisse auf der Strecke, Kreuzung von Teilen.
       - `solveTour`: Greedy, dann 2-opt mit Umdrehen der Knoten, dann Or-opt. Gegen eine feste Fahrtrichtung gibt es 40 u Strafe.
       - 6 Neustarts, bewertet nach Kreuzungen der Verbindungen. Jede Verbindung zählt dabei als Linienzug mit kurzer Aus- und Einfahrt in Teilrichtung, so werden auch Kreuzungen an Teil-Enden erkannt.
       - Ab 8 Knoten (viele Teile) gibt es kaum noch Füllpunkte, höchstens 1 in 30 % der Versuche.
       - Eine einzelne geschlossene Kette wird direkt als komplette gepinnte Runde übernommen.
     - **`legacyItems`** (polare Sortierung) sonst:
     - **Ohne Brücke:** Kontrollpunkte polar um eine zufällige Mitte, zusammen mit den Teilen nach Winkel sortiert.
       Der Umlaufsinn folgt den Teilen mit fester Fahrtrichtung. Andere Teile werden in Umlaufrichtung ausgerichtet.
     - **Mit Brücke:** eine Achterschleife aus zwei Schleifen. Schleife 1 führt vom Ausgang der oberen Fahrlinie A zum Eingang der unteren Fahrlinie B,
       Schleife 2 von B zurück zu A. Die Schleifen-Mittelpunkte liegen auf der Achse (Richtung A − Richtung B) ± durch den Brückenmittelpunkt.
       Die übrigen Teile werden der Schleife auf ihrer Seite zugeordnet.
     - Wie viele Kontrollpunkte es gibt und wie weit sie nach innen gezogen werden, bestimmen Größe (`SIZE`) und Schwierigkeit (`DIFF`).
       In den Brückenschleifen liegen die Punkte auf mindestens 65 % des Schleifenradius.
     - Kontrollpunkte, die von einem Teil-Ende aus nur mit zu engem Wendekreis erreichbar wären (im Umkreis von 2,2 u), werden verworfen (`badTurn`).
  3. Segmente: Verbundene Teile werden direkt aneinandergehängt, ohne freie Verbindung.
     Freie Verbindungen ohne Kontrollpunkte heißen `direct`. Zwei Sonderfälle:
     - **`short`** (`isShort`): Abstand < 3,5 u, Ziel liegt vorn, Richtungen ähnlich. Diese Verbindungen werden im Band nicht bewegt (keine Abstoßung) und beim Ausrunden nicht von Hindernissen weggedrückt, nur geglättet. Enge wird über die Breite gelöst.
     - **S-förmig** (`isS`): Richtungsänderung ≤ ca. 100°, Ziel nicht hinten, also keine Kehre. Nur für diese gilt der **enge Modus**: In 50 % der Versuche (`tight`) dürfen sie mit 68 % des Mindestradius kurven (`TIGHT`). Das gilt nicht in den ersten 9 Punkten an den Teil-Enden. Die Breite wird dort entsprechend schmaler.

     Gegen Aufblähen:
     - Eine freie Verbindung, die über 2,2× ihre Ausgangslänge (bzw. +3 u) wächst, wird per Laplace zusammengezogen (`resampleSegs(true)`).
     - Wächst sie beim Ausrunden um mehr als 15 %, wirkt dort die Mindestradius-Kraft nicht mehr.

     Teile sind gepinnt, die Verbindungen dazwischen sind frei. Eine Verbindung startet als Catmull-Rom-Kurve mit Führungspunkten in Verlängerung der Teile (0,5 u).
  4. „Elastic Band“ mit 80 Iterationen. Es bewegt nur freie Punkte. Dabei wirken diese Kräfte:
     - Laplace-Glättung, an engen Kurven verstärkt mit größerem Abstand
     - Abstoßung von Hindernissen auf 1,15-fache Standardbreite (+ Curb + Sicherheitsabstand). Zwei Ausnahmen, damit der Bau zur Teile-Prüfung passt (die verlangt nur „Fahrbahn + Curb frei“):
       - **Bildschirmrand:** Im Distanzfeld (`buildField`) zählt der Rand um `BORD` = 0,15·hw + Sicherheitsabstand weiter entfernt. Die Fahrbahn darf also bis an den Rand heran. Die Breite wird zusätzlich auf den echten Randabstand − Curb begrenzt.
       - **An Enden fester Teile:** `relaxF`/`wantAt` lassen den Zusatzabstand (0,15·hw + Sicherheitsabstand) über `RELAX_N` Punkte (Länge einer 90°-Kurve + `LEAD`) von 0 auf den vollen Wert wachsen. Dasselbe gilt für den Sicherheitsabstand in der Breitenberechnung.
       - Vorher scheiterte jeder Versuch („eng“), wenn ein Teil so dicht an Rand oder Hindernis lag, wie die Prüfung erlaubt.
     - Selbstabstoßung, wobei Paare innerhalb der Brücke ausgenommen sind
     - Abstoßung von Geisterpunkten
     - ab Iteration 40 (bei direkten Verbindungen ab Iteration 4) Mindestradius-Kraft `curvePush`: Punkte im Bogenabstand k müssen mindestens die Sehne eines Kreises mit `Rmin` = (hw + Curb)/`SMOOTH`·1,08 auseinander liegen
     - `tangentPull`: Die ersten bzw. letzten 3 Punkte einer Verbindung liegen exakt in der Verlängerung des angrenzenden Teils (`HARD`). Die nächsten 8 (`LEAD`) werden weich dorthin gezogen, damit die Zufahrt früh auf die Teilachse einschwenkt.
  5. **Ausrunden** (bis 90 Iterationen): Tri-Laplace-Glättung 6. Ordnung mit Stencil [1, −6, 15, −20, 15, −6, 1] und Gewicht ≤ 0,028 (Stabilitätsgrenze 1/32).
     Sie minimiert die Krümmungsänderung. Der Nachbarabstand ist mehrstufig: 4, dann 2, dann 1.
     An Stellen mit Radius < `rFair` wird stärker geglättet und zusätzlich `curvePush` angewandt. Dabei wirken weiter Hindernis-Abstoßung und die harte Tangentenführung.
  6. Breite: Standardbreite, nur gekürzt durch
     - Hindernisabstand
     - Kurvenradius: hw ≤ min(Radius·`SMOOTH`, Radius − 0,45·hw₀) − Curb
     - Nähe zu anderen Streckenabschnitten oder festen Teilen
     - Geisterpunkte (nur freie Punkte)

     Danach `coneLimit` (Steigung ≤ 0,22 Punktabstand pro Punkt) sowie Min-Filter und Mittelung (R = 3).
     Feste Teile dürfen dabei sanft auf bis zu 88 % mitverjüngt werden, damit keine Stufe entsteht.
  7. Verworfen (ungültig) wird eine Strecke, wenn:
     - eine freie halbe Breite unter `minHW` fällt
     - ein fester Punkt zu eng gekrümmt ist (gemessen an seiner tatsächlichen, ggf. verjüngten Breite) oder unter 62 % verjüngt werden müsste
     - sie kürzer als 1,2·min(W,H) ist

     Ungültige Versuche liefern `{invalid, viol, fail}`. Der Versuch mit den wenigsten Verstößen wird bei einem Fehlschlag als `state.failTrack` rot gestrichelt gezeigt (`drawFail`), die zu engen Stellen dick.
  8. **Bewertung** (kleiner ist besser), aus diesen Anteilen:

     | Anteil | Gewicht |
     |---|---|
     | Anteil verengter Punkte | ×25 |
     | Abweichung der Kurvenzahl (`countCurves`) vom Zielbereich | ×1,2 |
     | Abweichung der Ausdehnung vom Zielbereich der Größe | ×12 |

     Der Generator sucht bis zu 2 s die beste Strecke und bricht früher ab, wenn eine fast perfekte gefunden ist.
     Ohne Treffer versucht er es nach 2,5 s eine Schwierigkeitsstufe leichter und nach 4,5 s mit „Leicht“. Findet er nach 6 s keine gültige, erscheint die Fehlermeldung.
  9. Zusätzlich werden berechnet:
     - Rasen je Seite getrennt (`gw` auf der +Normalen-Seite, `gw2` auf der −Normalen-Seite): gemessen per Distanzfeld an der Außenkante des Curbs, die Kurven-Innenseite zusätzlich nach Radius begrenzt.
       Beim Umkehren der Richtung werden beide Seiten getauscht. Alte gespeicherte Strecken ohne `gw2` nutzen `gw` für beide Seiten.
     - Curbs
     - Start: Start/Ziel-Teil, sonst die geradeste Stelle, aber nicht auf Brücke, Kuppe oder Boxengasse
     - zufällige Fahrtrichtung, nur wenn kein Teil eine feste Richtung hat und keine Handzeichnung existiert
  10. Kurvenzahl-Ziele `DIFF[*].curves[size]`:

     | | Klein | Mittel | Groß |
     |---|---|---|---|
     | Leicht | 1–2 | 2–3 | 2–4 |
     | Mittel | 3–4 | 4–5 | 5–7 |
     | Schwer | ≥4 | ≥6 | ≥8 |

     Eine Kurve ist ein zusammenhängender Abschnitt gleicher Drehrichtung mit mehr als 26° Gesamtdrehung.
- **Parameter** (`params()`), relativ zu m = min(W,H):

  | Parameter | Wert |
  |---|---|
  | halbe Standardbreite `hw` | 0,07·m·Maßstab (u = 2·hw) |
  | min. halbe Breite | max(5 px, 0,45·hw) |
  | Curb | 0,2·hw |
  | Sicherheitsabstand | 0,008·m |
  | Abstand zwischen Streckenteilen | 0,28·hw |
  | Rasen max. | 0,64·hw |
  | Punktabstand | hw/6,3 |

  Der Maßstab steht in `state.settings.scale` (Standard 1).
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
  8. Deko: Boxengasse, Kuppe, Brücke. Die Brücke kommt zuletzt.
     - Außenmaße bleiben gleich: Decklänge ±0,85 u, Breite hw + Geländer.
     - Fahrbahn und weiße Randstreifen laufen durch, ohne schwarze Querbalken.
     - Das Geländer rundet an den Enden auf die Curb-Kante der Straße aus.
     - Dazu kommen feine Dehnungsfugen und ein Schatten nur im Deckbereich.

  Ganz zum Schluss kommen die Hindernisse in Schwarz. Ohne generierte Strecke werden die Teile einzeln gezeichnet (`drawPieceAlone`), dazu die rote Live-Prüfung (`drawPieceIssues`).
  Rot ist `#ff3b30`. Der Button „Jetzt loslegen“ (`#startBtn`) wird über `updateStartBtn()` ein- und ausgeblendet.
- **Handzeichnung und Umkehren:**
  - Gespeichert wird in `state.guide` als Liste von Strichen. `state.drawGuide` ist der Zeichenmodus mit der Leiste `#guidebar`.
  - Funktionen: `startGuide`, `endGuide`, `drawGuideLines`.
  - `reverseRace()` dreht die Streckenarrays um und setzt start = n−1−start. Teile mit fester Richtung bekommen rot += π (bei spiegelbaren wird flip umgeschaltet). Die Zeichnung wird ebenfalls umgedreht.
- **Rennen** (Abschnitt `/* ---------- Rennen ---------- */`):
  - Einstellungen in `state.race` (Standard `RACE_DEF`: laps, bots, damage, tires, pitTime, smokeTime, players[{name,color,ctrl}]). Sie werden mitgespeichert. Laufzustand in `race` (nicht gespeichert).
  - `openLobby()` baut die Lobby als Menü-Panel (`.lobby`, Bereiche `.sec`). `ctrlIcon()` zeichnet die Steuerungs-Icons als SVG.
  - Ebenen: `buildLayers()` rendert die Strecke offscreen in zwei Bilder, `bg` ohne Brückendeck und `br` nur das Deck. Dafür wird das globale `ctx` kurz umgehängt (`raceBuilding`). Autos unter der Brücke (`under[idx]`) werden zwischen beiden Ebenen gezeichnet. Autos auf verschiedenen Ebenen stoßen nicht zusammen.
  - Maske `buildMask()`: Rotkanal 0 = Bande, 1 = Rasen, 2 = Asphalt, 3 = Boxengasse; die Boxenmauer ist ein schwarzer Strich. Der Grünkanal markiert Hindernisse. `surfAt(x,y)` liest sie aus.
  - Anzeige: `occGrid()` baut ein 6-px-Belegungsraster aus Maske (Strecke, Rasen, Hindernisse) und allen sichtbaren Pixeln der Streckenebenen (Garagen, Schilder, Brücke). `findFree()` sucht darüber eine freie Fläche, bevorzugt am Rand. `hudLayout()` probiert die Stufen `full` → `compact` → `mini` (je Schrift 100–60 %) → `btn`. Nur wenn selbst der Knopf nicht passt, wird `mini` an die Stelle mit der geringsten Überdeckung gelegt (halbtransparent). `placeRaceBtn()` legt den DOM-Knopf `#raceBtn` rechts in den Kopf der Anzeige.
  - **Korridore** (gegen Abkürzungen): `startRace()` berechnet je Streckenpunkt und Seite `limP`/`limN`. Das ist die erlaubte seitliche Entfernung: Fahrbahn + Curb + eigener Rasen, aber nur bis zu der Stelle, an der ein anderer Streckenabschnitt näher liegt. Als „anderer Abschnitt“ gilt ein Punkt, dessen Index um mehr als `K = 2,6·hw0/sp` entfernt ist; gesucht wird über ein Raster. Mindestens bleibt die Fahrbahnbreite. An der Brücke ergibt das genau die Fahrbahnbreite für beide Ebenen. `passable(c,x,y)` = Maske befahrbar UND (Boxengasse ODER innerhalb des Korridors des nächsten Punkts im Fenster −20…+30 um `c.idx`). `carFree` und die Bandennormale nutzen `passable`.
  - **Fahrphysik `drive.js`** (eigene Datei, `window.DRIVE`, auch `require`-bar in Node). `stepCar(c, inp, dt)` in `index.html` ruft nur `DRIVE.step(c, inp, dt, driveWorld())`:
    - `driveWorld()` ist die Schnittstelle zur Spielwelt (einmal je Rennen in `race.W`): Maße und Regeln (`vmax`, `carL`, `carW`, `lapLen`, `dmgOn`, `tireOn`), `surf` (= `surfAt`), `free` (= `carFree`, nutzt `passable` mit Korridoren), Rückrufe `event` (→ `raceEvent`), `ffb` (→ `ffbKick`), `puff`, `sparks`, `skid` (→ `skidMark`).
    - Alle Stellschrauben stehen in der Tabelle `DRIVE.P` (Kommentar je Wert). Ablauf je Teilschritt (höchstens 1/120 s): `surface` → `steer` → `drive` → `tires` → `move`.
    - Werte: Höchsttempo `vmax = 6,5·hw0`/s, Rasen 55 %, Schaden bis −35 %. Beschleunigung 1,7 vmax/s, Bremse 3, rückwärts bis 0,4. Drehrate bis 4,2 rad/s, proportional zum Tempo bis zum kleinsten Wendekreis 0,6 Wagenlängen, bei Höchsttempo −18 %. Seitenführung 2,9·vmax·Haftung/s (Drift ab etwa 83 % mit vollem Einschlag). Reifen volle Haftung bis 35 % Restprofil, dann bis 0,22. Drift ab Schlupf 0,14 und 35 % Tempo, Boost nach Drift > 0,55 s.
    - **Bande** (Grund für das frühere „Kleben“): Früher blieb das Auto bei einem Treffer stehen, prallte mit 1,55 zurück und konnte sich in die Bande hineindrehen. Jetzt: Die Lenkung dreht nie in eine Bande hinein. Beim Treffer wird nur der Anteil senkrecht zur Bande zurückgeworfen (Rückprall 0,3), entlang der Bande gleitet das Auto weiter (−8 %). Beim Schrammen richtet es sich an der Bande aus (6/s), und eine Überlappung wird entlang der Normalen herausgeschoben. `c.wall` zählt die Zeit in Kontakt.
    - Auto gegen Auto bleibt in `index.html` (Impuls 0,85·Relativgeschwindigkeit, Drehimpuls 4·Aufprall, Schaden ab 30 % vmax), ebenso die Bremsspuren-Ebene `race.marks`.
    - **Prüfstand** `node tools/drive_test.js [anderes-modul.js]`: Korridor und Oval ohne Browser; prüft Stand-Lenkung, Beschleunigung, Höchsttempo bei Vollgas (97–103 %), Dauertempo bei Halbgas (60–90 %), Einlenkzeit Tastatur gegen analog (bis 63 % der erreichten Drehrate), Drehrate bei Höchsttempo mit vollem Einschlag (1,6–2,6 rad/s) und mit 18° Lenkrad (< 0,35 rad/s), Wendekreis, Drehung nach 1 s, Freikommen nach Bandentreffer (35°, 70 %), Kontaktzeit, Tempo danach, Schrammen, Oval-Runden und Bandenzeit. Mit einem zweiten Modul als Argument lassen sich zwei Stände vergleichen. Vor jeder Änderung an `drive.js` und danach laufen lassen.
  - Siegerbild: `winnerBox()` sucht per Binärsuche das größte Feld (Breite 1,15·q, Höhe 1,05·q + Knopfzeile) ohne Hindernispixel, möglichst mittig. `drawWinner()` zeichnet alles in dieses Feld (Clip), Konfetti in Feldkoordinaten. Die Knöpfe `.endrow` werden unten im Feld platziert und mitskaliert.
  - **Sound** (`SND`, `MUS`): `sndInit()` erzeugt den AudioContext beim Klick auf „Rennen starten!“ (Browser verlangen eine Nutzergeste). Kette: Quellen → Busse `music` 0,5 / `sfx` 0,55 / `eng` 0,16 (Motor-Obergrenze) → `master` (0 bei Ton aus) → Kompressor.
    - `raceEvent(type, c, mag)` ist der zentrale Ereignispunkt. Er erzeugt sofort die sichtbaren Effekte (`RC.parts`, `RC.fx` mit Ringen und Pops), legt das Ereignis in `RC.ev` ab und zählt es in `RC.stats`. Abklingzeiten je Auto: Drift 0,8 s, Treffer 0,15 s, Überholen 0,8 s.
    - `sndUpdate(dt)` läuft je Bild in `raceLoop` (nicht in `raceStep`, daher still in Tests). Es spielt die Ereignisse (`playEvent`), stellt die Musikintensität (`MUS.I`, Nähe aufeinanderfolgender Autos im Fortschritt + letzte Runde) und die Motorstimmen ein (`engVoice`: Sägezahn + Sub, Tiefpass, Panner). Fehler im Ton werden abgefangen und halten das Rennen nicht an.
    - Motorlautstärke: geglättete tatsächliche Tempoänderung (`c.sndAc`), Attack schnell, Release langsam; Summe auf 1,3 normiert.
    - `haptics(dt)`: alle 0,1 s `vibrationActuator.playEffect('dual-rumble')` je Gamepad-Spieler; schwach = Gas + Schlupf + Rasen, stark = Stöße (`c.hitR`).
    - Musik-Sequenzer `musStart/musTick/musStep`: setInterval 25 ms mit 0,12 s Vorlauf. Start bei „LOS“, Stopp bei Rennende.
  - **Ansicht/Welt:** `W×H` ist die Welt (gespeichert als `state.view`), `SW×SH` der Bildschirm (`documentElement.clientWidth/Height`). `fitView()` setzt `VS = min(SW/W, SH/H)` sowie den zentrierten Versatz `VX/VY`. Ist der Zustand leer oder liegt `contentBox()` (Objekt-Polygone, Fahrbahn `pts ± (hw0+kerbW)`, Handzeichnung) ganz im Bildschirm, gilt Welt = Bildschirm (VS 1). `drawViewFrame()` zeichnet im Bearbeiten-Modus den Weltrand, wenn VX oder VY > 1.
    - Zeichnen über `baseT(g)` = `setTransform(DPR·VS, …, DPR·VX, DPR·VY)`; `draw()` löscht vorher die ganze Fläche.
    - Zeiger: `pos(e)` rechnet in Weltkoordinaten um. DOM-Elemente (Menüs, Renn-Knöpfe, Endknöpfe) werden mit `toScreen()` platziert; die Lobby nutzt feste Bildschirmkoordinaten (`scr: true`).
    - Generator, Maske, Anzeige und Siegerbild arbeiten in Weltkoordinaten. Die Ecke des Vollbild-Knopfs wird in Weltkoordinaten umgerechnet freigehalten.
    - Nach `fullscreenchange` wird nach 60/250/600 ms nachgemessen, außerdem bei `visualViewport`-Änderungen.
    - Alte Speicherstände ohne `view` übernehmen die aktuelle Bildschirmgröße.
  - Vollbild: `toggleFS()` ruft `requestFullscreen({navigationUI:'hide'})` bzw. die webkit-Variante auf; Fehler oder `fullscreenEnabled = false` → `fsHelp(why)`. Getestet: oberste Ebene wechselt hin und zurück; ein fremd eingebetteter Rahmen ohne `allow="fullscreen"` zeigt die Erklärung (gleiche Herkunft ist in Chromium automatisch erlaubt).
  - Effekte: `drawFx()` (Ringe, Text-Pops über dem Auto), Auspuffflamme in `drawCar` (`c.boost`, `c.accN`). Bremsspuren verblassen alle 0,5 s um 4 %.
  - `botInput()`: Zielpunkt voraus auf der Mittellinie mit seitlichem Versatz, Zieltempo aus den kommenden Kurvenradien, Box bei Schaden > 0,7 oder Reifen < 0,25, rückwärts bei Festfahren.
    - Bot-Stärke `state.race.botLvl` (0–2, Standard 1) → `BOT_LVL`: Tempoanteil `c.skill` zufällig je Bot (Leicht 0,62–0,70, Mittel 0,72–0,80, Schwer 0,86–0,97 = früheres Verhalten), Schwanken um die Mittellinie (`wob` × Fahrbahnbreite: 0,6 / 0,45 / 0,35).
    - Gummiband `botBand(c)` (Leicht Stärke 1, Mittel 0,7, Schwer aus): Liegt ein Bot mehr als 0,05 Runden vor dem besten Menschen, der noch fährt, sinkt sein Zieltempo um bis zu 30 % × Stärke. Liegt er mehr als 0,3 Runden dahinter, steigt es um bis zu 8 % × Stärke. Ohne Menschen im Rennen wirkt es nicht.
  - Steuerung `readCtrl()`:
    - k1: WASD; k2: Pfeiltasten
    - Gamepad: Stick/D-Pad lenken, R2/A/D-Pad-hoch Gas, L2/B/X/D-Pad-runter Bremse/rückwärts
    - Force Feedback: `wheelFFB(dt)` je Frame (aus `sndUpdate`, neben `haptics`) baut das 10-Byte-Paket je Lenkrad-Auto; `ffbKick(c, Richtung, Stärke)` merkt Stöße am Auto (`c.ffbJ`, `c.ffbJid`), aufgerufen an der Bande in `stepCar`, in `collideCars` und beim Totalschaden. `c.slipS` = vorzeichenbehafteter Querschlupf. `ffbSend()` schreibt ohne Antwort und hält höchstens ein Paket in der Warteschlange. `endRace()` schickt ein inaktives Paket (`wheelFFBOff`).
    - Lenkrad `wh:<Geräte-ID>`: Werte aus `WHEEL.list` (gefüllt von `wheelParse()` bei jeder Benachrichtigung). `wheelConnect()` (Geräteauswahl, nur nach Klick), `wheelSetup()` (GATT verbinden, Info lesen, Benachrichtigungen an), `wheelRetry()` (Neuverbinden nach Abbruch), `wheelCmd()`.
  - `race.dmgOn` / `race.tireOn` = Einstellung UND Boxengasse vorhanden; der Rennablauf nutzt nur diese.
  - Ablauf: `startRace()` (Startaufstellung versetzt hinter der Startlinie), `raceLoop()`/`raceStep(dt)`, `raceUpdate()`, `finishRace()`, `endRace()`. Zeichnen in `renderRace()` mit `drawCar`, `drawHud`, `drawCountdown`, `drawWinner`.
- **Netzwerk** (Abschnitt „Netzwerk“, Zustand im Objekt `NET`, Rolle `NET.role` = `host` | `client` | null im Startmenü):
  - PeerJS-ID des Hosts = `obstacleracer-` + Code. Handys verbinden sich mit `serialization: 'raw'` (eigene JSON-Texte). Lange Nachrichten (z. B. die Strecke) werden in 15-kB-Stücke geteilt (`sendCtl`/`recvCtl`, Typ `chunk`).
  - Zweiter Kanal: `peerConnection.createDataChannel('rt', {negotiated: true, id: 1000, ordered: false, maxRetransmits: 0})` auf beiden Seiten (`openRt`).
  - Nachrichten ctl, Handy → Host: `join {cid, name}`, `name`, `color`. Host → Handy: `hello`, `lobby {st, players, pending, laps, bots, track}`, `race {track, obst, laps, dmgOn, tireOn, cars, me}`, `ev {l: [[typ, autoIndex, stärke]]}`, `end`, `kick`, `full`.
  - rt: Handy → Host `['i', seq, gas, bremse, lenkung]` bei jeder Änderung sofort, sonst alle 50 ms; der Host nimmt nur neuere `seq` und wertet Eingaben älter als 600 ms als losgelassen. Host → Handy Zustandsbild `['s', seq, hostZeit, uhr, phase, endT, firstT, je Auto 15 Werte]` mit bis zu 60/s (`snapStr`, `netHostTick` im `raceLoop`).
  - `cid` (Handy-Kennung) liegt in sessionStorage: Neuladen behält das Auto, ein zweiter Tab ist ein neuer Spieler. Handy-Spieler stehen mit `ctrl: 'net:<cid>'`, `net: true` in `state.race.players` und werden nicht gespeichert.
  - Handy: `buildRace()` (gemeinsam mit dem Host, aus `startRace` herausgelöst) baut denselben Rennzustand aus den Host-Daten. `clientInterp()` rendert etwa 1,7 Bildabstände (≈ 35 ms) hinter dem Host und interpoliert zwischen zwei Zustandsbildern. Der Uhrenversatz ist die kleinste gemessene Laufzeit der letzten 120 Bilder. Ohne neues Bild wird bis 100 ms weitergerechnet. Partikel (`carPuff`) und Effekte (`fxStep`, `raceEvent`) laufen lokal.
  - Kamera `clientCam()`: Sichtbreite = Autolänge × (8,5 + 11 × Tempoanteil), Vorausblick 0,3 s, geglättet. Das Streckenbild liegt in einer hochaufgelösten Ebene (`worldLayer`, Pixelbudget 12 Mio., bei ≤ 4 GB Gerätespeicher 6 Mio.). Davon wird je Bild nur der sichtbare Ausschnitt gezeichnet.
  - Testen ohne Internet: `npx peerjs --port 9000 --host 127.0.0.1` und die Seite mit `?peer=127.0.0.1:9000` öffnen. In Playwright Chromium mit `--disable-features=WebRtcHideLocalIpsWithMdns` starten.
  - QR und Scan: `joinUrl()` baut den Link, `drawQR(canvas, text, modulPx)` zeichnet (2 px je Modul, 2 Module Ruhezone, DPR-scharf) in `#codeQR` bzw. `#qrBig`; `NET.qrW` = Breite, davon hängen `reserveTL()` (freie Ecke für Rennanzeige/Siegerbild) und die CSS-Variable `--qrw` (Lage des „Rennen“-Knopfs) ab. `startScan(onCode, onErr)`/`stopScan()` mit Overlay `#scan`, `codeFromText()` liefert `[Code, peer|null]`. `netPath(pc)` ermittelt den Verbindungsweg (`NET.path`).
  - Ausweichen: Positionen in `UIP.qr`/`UIP.btn` (Bildschirm-px). `uiOcc()` rastert die Belegung (Objekt-Polygone ganz, Fahrbahn, Handzeichnung, Vollbild-Knopf) in 6-px-Zellen mit Summenfeld; `uiFind()` behält den Platz, wenn frei, sonst die nächstgelegene freie Randposition; `uiWorld(k, gen)` liefert das Weltrechteck für `buildField` und `reserveTL`; `placeCorner()` wird aus `draw()` und `updateRaceBtn()` aufgerufen.
  - Ansicht: `state.view = {w, h, m, cw, ch, ox, oy}`; `fitView()` erweitert die Kernfläche cw×ch auf das Bildschirmformat und verschiebt den Inhalt mit `shiftContent(dx, dy)` (Objekte, Handzeichnung, Strecke `pts`/`decor`). `mref()` liefert das feste Bezugsmaß statt `min(W, H)`; die Strecke merkt sich ihres als `t.m`.
- **Debug/Test:** `window.ObstacleRacer` stellt `state`, `generateTrack`, `attempt`, `params`, `prepare`, `syncPiece`, `countCurves`, `draw`, `save`, `FAIL` (Zähler der Ablehnungsgründe), `pieceGeom`, `passEnds`, `snapPiece`, `reverseRace` und `findJoins` bereit. Für das Rennen kommen `race`, `startRace`, `endRace`, `raceStep(dt)` (Simulation ohne Echtzeit) und `renderRace` dazu.

- **App-Hüllen** (`apps/`, Anforderung 29):
  - `manifest.json` im Wurzelordner wird von `python3 tools/make_manifest.py` erzeugt. **Nach jeder Änderung an Web-Dateien** (`*.html`, `*.js`, `*.css`, `fonts/…`) neu erzeugen und mit committen; `--check` prüft, ob es aktuell ist. Aufgenommen werden Dateien im Wurzelordner mit Web-Endung sowie `fonts/`. `MIN_SHELL` im Skript nur erhöhen, wenn die Web-App eine neue Hüllen-Funktion voraussetzt.
  - Der Updater ist auf allen Plattformen gleich aufgebaut (Java `apps/android-common/src/.../WebUpdater.java`, C# `apps/windows/WebUpdater.cs`, Swift `apps/ios/ObstacleRacer/WebUpdater.swift`):
    - Datenordner: `current.txt` (aktive Version + Version der mitgelieferten Kopie), `v-<version>/` (vollständige geprüfte Kopie), `.staging/`, `base.txt` (abweichende Update-Adresse).
    - Ablauf: `manifest.json?t=…` laden. Ist die Version unverändert, ist nichts zu tun. Sonst werden unveränderte Dateien (gleicher sha256) lokal kopiert und nur die übrigen geladen (`pfad?v=<sha12>`, gegen Cache). Alles wird geprüft, der Ordner umbenannt und `current.txt` atomar ersetzt.
    - Fehler (Prüfsumme, unsicherer Pfad, offline, Zeitüberschreitung) lassen den alten Stand unberührt. Alte Ordner räumt `active()` beim nächsten Start weg. Wird die App mit einer anderen mitgelieferten Kopie neu installiert, gilt wieder diese.
    - Standard-Update-Adresse: `https://flo199213.github.io/ObstacleRacer/`.
  - Schnittstelle zur Web-App `window.ObstacleShell` (Android per `addJavascriptInterface`, iOS/Windows per eingefügtem Skript):
    - `info()` liefert JSON `{platform, shell, web, source, pending, publicUrl, updateUrl}`.
    - Dazu `restart()`, `setOrientation('landscape'|'portrait'|'auto')`, `setUpdateUrl(url)` und `exit()`.
    - Ab Hülle 2 (Android): `keys(true)` – Fernbedienung und Zurück gehen als `window.ObstacleKeys(name, action, repeat)` an die Seite (`name` wie `DPAD_LEFT`, `BACK`; `action` 0 = ab, 1 = auf; Lautstärke/Home bleiben beim System; nach jedem Seitenwechsel wieder aus). `touch(action, x, y)` – echter Finger-Druck in CSS-Pixeln (0 ab, 1 auf, 2 bewegen, 3 abbrechen).
    - Geräteauswahl in `bleshim.js`: zählt alle gefundenen Geräte, auch die ausgefilterten. Nach Suchende ohne Treffer zeigt sie: bei 0 Geräten den Hinweis auf Standort (Android ≤ 11 liefert dann keine Ergebnisse), Bluetooth und Berechtigung; bei anderen Geräten den Hinweis „noch mit Handy/PC verbunden?“ und den Knopf „Alle Geräte zeigen“ (ohne Filter). Fehler „keine Berechtigung“/„ausgeschaltet“ bekommen eigene Hinweise.
    - Windows ab Hülle 2: derselbe Baustein in `BleBridge.cs` (WinRT: `BluetoothLEAdvertisementWatcher` aktiv, Name und Dienste aus Werbung und Scan-Antwort je Adresse zusammengeführt; `BluetoothLEDevice` + `GattSession.MaintainConnection`; Aufträge je Gerät nacheinander, Zeitlimit 8 s). Die Aufrufe gehen als `postMessage({fn, args})` an die Hülle, die Antworten als Web-Nachricht `{"ble": {...}}`, die das eingefügte Skript an `window.ObstacleBLE` weiterreicht (`bleState()` liefert einen zwischengespeicherten Wert). Das Skript steht in `BridgeJs.cs`, damit der Test es ausgeben kann (`dotnet run --project apps/windows/tests -- --bridge datei.js`). **Wichtig:** kein `System.Runtime.WindowsRuntime` verwenden (kein `AsBuffer`/`ToArray`, kein direktes `await` auf WinRT-Aufrufe). .NET Framework 4.8 bringt nur Version 4.0.0.0 mit, das NuGet-Paket würde 4.0.14.0 verlangen. Stattdessen eigene Hilfen `W()` (Warten über `Completed`) und `DataWriter`/`DataReader`. Dazu `saveFile(name, text)`: schreibt nach `Aufzeichnungen\` neben der exe (sonst im Datenordner).
    - `bleshim.js` ersetzt `navigator.bluetooth` immer, wenn die Hülle `bleScan` hat (per `Object.defineProperty`), auch wenn die WebView ein eigenes, nicht funktionierendes mitbringt.
    - Ab Hülle 3 (Android): Bluetooth LE als reiner GATT-Baustein (`Ble.java`): `bleState()` ('1'/'off'/'0'), `bleScan(ms)`, `bleStopScan()`, `bleConnect(id, req)`, `bleDisconnect(id)`, `bleRead(id, svc, chr, req)`, `bleWrite(id, svc, chr, base64, mitAntwort, req)`, `bleNotify(id, svc, chr, an, req)`. Antworten kommen als `window.ObstacleBLE({t, …})` (`found`, `scanEnd`, `connected` mit Diensten und Merkmalen, `done`, `value`, `disconnected`, `error`). Aufträge je Gerät laufen nacheinander (Zeitlimit 8 s). Rechte: ab Android 12 BLUETOOTH_SCAN/CONNECT, davor Standort; gefragt wird bei der ersten Suche. `bleshim.js` (Web-App) baut daraus `navigator.bluetooth` mit eigener Geräteauswahl (filtert nach Dienst/Namensanfang, bedienbar mit TV-Zeiger, Zurück bricht ab). Der Lenkrad-Code in `index.html` bleibt unverändert; mit alter Hülle (< 3) zeigt die Lobby einen Hinweis auf App-Version 3.0.
    - Samsung/Tizen: zusätzlich `openPage('anleitung.html')` (Seitenwechsel über den Lader), `keys()` meldet Kanal-/Farb-/Medientasten an. Tasten kommen dort als normale `keydown`-Ereignisse (Tizen-keyCodes, Zurück = 10009).
    - **Grundsatz: Hüllen enthalten keine Bedienlogik.** Alles Verhalten steckt in der Web-App, damit es per Update kommt. Neue Hüllen-Funktionen nur als allgemeine Bausteine (Tasten, Touch, Seite, Beenden) und abwärtskompatibel: Die Web-App prüft mit `typeof ObstacleShell.x === 'function'`.
  - **Sichere Fläche** `SA {l,t,r,b}` (CSS-px, `safeArea()` in `resize()`): `viewport-fit=cover` plus `env(safe-area-inset-*)` über ein unsichtbares Mess-Element. Ältere Android-WebViews melden nichts, obwohl die App-Hülle bis in die Kamera-Aussparung zeichnet (`SHORT_EDGES`). Darum gelten auf Handys (kleinste Seite < 600 px, Touch, nicht TV) Mindestabstände: an den kurzen Seiten 34 px, wenn Vollbild/App/Standalone, sonst 14 px; an den langen Seiten 14 px (reicht für runde Ecken bis ~50 px Radius). Die Werte stehen auch als CSS-Variablen `--sal/--sat/--sar/--sab`. Genutzt von `uiEd()` (Eck-Block, Rennen- und Vollbild-Knopf), `placePopup`, `findFree` (Renn-Anzeige, in Weltkoordinaten umgerechnet) und im CSS für Leisten, Startbildschirm, Siegerknöpfe und den Handy-Controller (`.cside`, `.chud`, `.cbtns`).
  - Fernbedienungs-Zeiger in der Web-App (`TVC`, `tvInit()` … `tvTouch()` in `index.html`), aktiv bei `platform` `android-tv` (mit `keys`) und `tizen`:
    - Zeiger als DOM-Element (`#tvCur`), Bewegung per `requestAnimationFrame` (2 → 22 px je Bild), Ausblenden nach 6 s.
    - Rand-Scrollen über `tvScrollAt()` (44-px-Randstreifen des scrollbaren Elements unter dem Zeiger, sonst die Seite), Kanal/Seite ± blättert 60 %.
    - OK = Finger ab/auf; Doppel-OK (< 400 ms) = Greifen mit `window.__tvGrab` (dann kein langes Drücken in `startLP()`).
    - Finger: Android über `ObstacleShell.touch` (echte Touch-Ereignisse, Texteingabe mit Tastatur), Tizen über nachgebildete Pointer-Ereignisse plus `click`.
    - Zurück: Greifen lösen → Menü → Fenster → QR-Großansicht/Scanner → Rennen beenden (Escape) → zweimal = `exit()`. Menü-Taste schaltet den Zeiger aus; dann gehen Steuerkreuz/OK als Pfeiltasten/Enter an die Seite.
    - `anleitung.html` hat eine kleine eigene Bedienung (Steuerkreuz scrollt, Zurück kehrt zurück).
    - In `index.html` ist `SHELL` dieses `info()` (im Browser `null`), aufgerufen wird über `shellCall(fn, …)`.
    - Mit Hülle gilt: `html.shell` ohne Vollbild-Knöpfe; `joinUrl()` nutzt `publicUrl`, damit Handys einen öffentlichen Link scannen; `netJoin` stellt quer; die Versionszeile steht in `#hShell`.
  - Android (`apps/android-common` + `apps/android-tv` / `apps/android-phone`, je `app.properties` für Paketname/Versionen):
    - `ShellActivity` ist die Vollbild-WebView: `textZoom` 100, Autoplay, Kamera über `onPermissionRequest` plus Laufzeitrecht. Fremde Links öffnen im System-Browser. Debugging über `chrome://inspect`.
    - `TvActivity` legt nur Plattform und Querformat fest (seit Hülle 2.0 kein eigener Zeiger mehr). `ShellActivity` reicht Tasten weiter (`keys`) und speist Touch ein (`touch`); ohne `keys(true)` gilt das alte Verhalten (Zurück = Escape, zweimal = Beenden).
    - minSdk 24, targetSdk 34.
    - Bauen ohne Android Studio: `apps/android-tv/build.sh` bzw. `apps/android-phone/build.sh`. Das Skript `android-common/build-apk.sh` lädt build-tools 36 und Plattform 34 einmalig von dl.google.com, baut mit aapt2, javac (`--release 11`), d8 und zipalign, signiert mit apksigner (v2+v3) und schreibt nach `dist/*.apk`.
    - Signaturschlüssel: `~/.obstacleracer/release.jks` (Passwort `obstacleracer`, Alias `obstacleracer`), nicht im Repo. Ein Neubau mit anderem Schlüssel installiert nicht über die alte App (erst deinstallieren; das löscht die gespeicherten Strecken).
    - Alternativ geht Android Studio bzw. Gradle (`build.gradle`, AGP 8.7.3; derselbe Schlüssel, falls vorhanden).
    - Achtung: Das d8 aus build-tools 34 stürzt an den Klassendateien von JDK 21 ab (MethodParameters ohne Namen), deshalb build-tools 36.
  - Windows (`apps/windows`):
    - `ShellForm` ist ein randloses Vollbildfenster (F11 schaltet um, `--window` startet im Fenster). Kamera und Autoplay sind erlaubt; Browser-Kürzel wie Strg+R/W sind aus.
    - **Eine portable exe** (`Portable.cs`): Die WebView2-Bibliotheken (Core, WinForms), die `WebView2Loader.dll` für x64/x86/arm64 und die Web-Kopie (`web.zip`, laut `manifest.json`) sind als Ressourcen eingebettet. `Program.Main` hängt zuerst einen `AssemblyResolve`-Handler an, der die Bibliotheken aus dem Speicher lädt. Die Lade-DLL wird nach `<Daten>\bin\<arch>` entpackt (`SetLoaderDllFolderPath`), die Web-Kopie nach `<Daten>\bundled\<Version>` (nur einmal je Version, ältere werden gelöscht).
    - Datenordner: `ObstacleRacer-Daten` neben der exe (portabel, z. B. USB-Stick). Gibt es schon eine alte Installation in `%LOCALAPPDATA%\ObstacleRacer` (mit WebView2-Profil), wird die weiter genutzt, damit Strecken erhalten bleiben. Ist der exe-Ordner nicht beschreibbar, dient LocalAppData als Ausweichort.
    - Voraussetzung bleibt die WebView2-Laufzeit (auf Windows 10/11 vorinstalliert).
    - Bauen (auch unter Linux): `apps/windows/build.sh` erzeugt `dist/ObstacleRacer.exe` (~1,4 MB). `copy_web.py --zip` erzeugt die eingebettete Web-Kopie.
    - Bluetooth und Speichern: siehe „Windows ab Hülle 2“ oben. `ShellVersion` 2, Dateiversion 2.1.0. Paket `Microsoft.Windows.SDK.Contracts` 10.0.22621.2428 (nur Verweise, keine zusätzlichen DLLs).
    - 2.1: `RequestFast()` fordert beim Verbinden den schnellen Bluetooth-Takt an, nur wenn `ApiInformation.IsMethodPresent` (Windows 11 22H2+); der Aufruf steht in einer eigenen Methode (`NoInlining`). Die Anforderung bleibt bestehen, solange die Verbindung lebt (Dispose hebt sie auf). Das Ergebnis geht als `link` in der `connected`-Nachricht an die Seite und landet im Ereignis `wheelConnected`.
    - Updater-Test: `dotnet run --project apps/windows/tests` (19 Prüfungen, davon 5 für das Entpacken aus den Ressourcen).
  - iOS (`apps/ios`):
    - `ShellViewController`: WKWebView, `LocalServer` (Network.framework, nur Loopback, Port 38217 ff.; startet nach dem Hintergrund neu), Kamera über `requestMediaCapturePermissionFor`.
    - Projekt mit XcodeGen (`project.yml`); die Web-Kopie packt `copy_web.py` als Build-Schritt ein.
  - Samsung Smart TV (`apps/samsung-tv`, Tizen-Web-App):
    - `config.xml` (Paket `ObstRacer0`, Rechte internet + tv.inputdevice, `access origin="*"`), `index.html` + `loader.js` (ES5).
    - Lader: `manifest.json` von der Update-Adresse (4 s), dann die Seite; per `document.write` mit `<base href>` auf die Quelle und eingefügter `window.ObstacleShell` ins eigene Dokument. So bleibt localStorage gleich (online, gemerkt, mitgeliefert). Online geladene Seiten merkt er in localStorage (`orShell.pages`, `orShell.man`); offline nutzt er sie, wenn alle anderen Dateien denselben sha256 haben wie die mitgelieferte Kopie `web/`, sonst die Kopie.
    - `minShell` im Manifest gilt auch hier (Lader-Version 1).
    - Bauen: `apps/samsung-tv/build.sh` → `build/` und `dist/ObstacleRacer-SamsungTV-unsigniert.wgt`; signieren muss der Nutzer mit seinem Samsung-Zertifikat (Tizen Studio, siehe `apps/README.md`).
    - Braucht Tizen 6.5+ (Modelljahr 2022+), weil `index.html` moderne Syntax (`??`, `?.`) nutzt.
  - Symbole/Banner: `python3 tools/make_icons.py` (Pillow, Bangers-Schrift).

## Controller, Aufzeichnung
- **Controller verbinden** (`openCtrlDialog(done)` in `index.html`): ein Dialog mit „Bluetooth-Lenkrad suchen“ (→ `wheelConnect`) und der Liste der gekoppelten, noch nicht verbundenen Gamepads (Abfrage per `requestAnimationFrame`; gedrückte Taste = gelb; 1 s halten oder antippen = verbinden). `ctrlAssign(id)` gibt das Gerät einem Fahrer mit Tastatur oder fehlendem Gerät, sonst legt es einen neuen Fahrer an.
- Gamepads: `PADS` (localStorage `obstacleracer.pads`, Schlüssel `index|id`) = ausdrücklich verbundene. `myPads()` filtert `navigator.getGamepads()` darauf; nur diese erscheinen in `ctrlOptions()` und liefern in `readCtrl` Eingaben. Die Lobby listet verbundene Lenkräder (Mitte setzen, Trennen → `wheelRemove`) und Gamepads (Trennen) sowie gemerkte, aber nicht anwesende Gamepads (Vergessen).
- Lenkrad-Robustheit: `readCtrl` lässt nach `WHEEL.HOLD` = 300 ms ohne Meldung Gas und Bremse los (die Lenkung bleibt) und verwirft nach `WHEEL.STALE` = 1500 ms alles; Übergänge werden als `wheelStale`/`wheelFresh` aufgezeichnet. Ein Wächter (`setInterval` 100 ms) trennt eine verbundene, aber seit `WHEEL.KICK` = 600 ms stumme Verbindung selbst und startet `wheelRetry` (`wheelWatchdog`; erster Versuch nach 80 ms, dann 400 ms · n bis 5 s).
- `analog: true` in der Eingabe (Lenkrad; Gamepad-Stick ohne Steuerkreuz; Handy, sobald Zwischenwerte der Lenkung kamen) → `drive.js` nutzt `steerRespAnalog` statt `steerResp`. Grund: Windows erkennt eine tote Funkverbindung erst nach ~10 s. `wheelRetry` verbindet nach einem Abbruch unbegrenzt neu (Abstand bis 5 s), bis man trennt; nach Wiederverbinden wird der alte Listener entfernt. `ffbSend` misst Dauer und Fehler und gibt einen hängenden Schreibvorgang nach 1 s frei (`ffbStuck`).
- **Aufzeichnung** `rec.js` (`window.REC`): Lobby-Schalter `state.race.rec`. `recStart()` beim Rennstart speichert die Metadaten: App, Einstellungen, Strecke (ausgedünnt), Hindernisse, Autos, Lenkräder, Gamepads, `DRIVE.P`. Während des Rennens zeigt `#recBadge` den Hinweis. Tabellen mit Spaltennamen in `cols`:
  - `f`: Autozustand je Bild (Menschen jedes Bild, Bots jedes 6.) inklusive `c.lastInp`, der Eingabe, die die Physik bekam.
  - `w`: jede Lenkrad-Meldung roh.
  - `g`: Gamepad-Rohwerte.
  - `e`: Ereignisse (Verbindung, Abbruch, Retry, FFB, lange Bilder > 50 ms, Sichtbarkeit/Fokus, Rennereignisse).
  - `m`: Markierungen (F8, Lenkrad A+B).
  - `x`: jedes gesendete Force Feedback (Feder, Mitte, Dämpfung, Rubbeln, Frequenz, Stoß, Flags).
  - `recStop()` in `endRace()` speichert: Hülle mit `saveFile`, sonst Download.
- **Auswertung** `node tools/rec_analyze.js <datei>`:
  - je Lenkrad: Rate, Abstände (Median/99 %/max), Pausen > 150 ms, verlorene Meldungen (Nummernsprünge, nicht über ein Wiederverbinden hinweg), Liefertakt je Abschnitt (wie oft das Betriebssystem gebündelt liefert), Force Feedback vor Pausen > 1 s;
  - wichtige Ereignisse;
  - je Fahrer: Zeiträume „Lenkrad meldet Eingabe, Auto bekommt keine“ (≥ 50 ms), Rasen-/Bandenzeit, Treffer, voller Einschlag, Ø Tempo, Rundenzeiten;
  - Fahrverhalten je Fahrer: Anteile Rasen, Anschlag, Vollgas, Bremse, Drift, über Höchsttempo; Tempo in engen/mittleren/weiten Kurven im Vergleich zum Bot (Kurvenradius aus den Streckenpunkten in `meta.track`); Rasen-Ausflüge mit Ursache (Anschlag / zu schnell / Linie); Verzögerung Lenkeingabe → Drehrate;
  - je Markierung: das Umfeld −3 … +1 s.

## Lenkrad-Protokoll (Bluetooth LE)
Das Lenkrad ist ein BLE-Peripheriegerät mit einem eigenen GATT-Dienst. Alle Zahlen sind Little Endian.

- **Gerätename:** beginnt mit `OR-Lenkrad` (z. B. `OR-Lenkrad-3F2A`). Der Name steht in der Scan-Antwort, die Dienst-UUID im Advertising.
- **Dienst:** `4f520001-1e1d-4c3a-9d6b-4c656e6b7261`

| Characteristic | UUID | Eigenschaften | Inhalt |
|---|---|---|---|
| Eingabe | `4f520002-1e1d-4c3a-9d6b-4c656e6b7261` | Read, Notify | 8 Byte, siehe unten, mit 100 Hz (mindestens alle 50 ms) |
| Info | `4f520003-1e1d-4c3a-9d6b-4c656e6b7261` | Read | `u8 Version (1)`, `u8 max. Lenkwinkel in Grad (z. B. 100)`, `u8 Funktionen (Bit 0 = Force Feedback)`, 5 Byte reserviert (0) |
| Befehl | `4f520004-1e1d-4c3a-9d6b-4c656e6b7261` | Write, Write without response | 1 Byte: `0x01` = aktuelle Stellung als Mitte speichern, `0x02` = kurz wackeln (Erkennung) |
| Force Feedback | `4f520005-1e1d-4c3a-9d6b-4c656e6b7261` | Write without response | 10 Byte, siehe unten, vom Spiel etwa alle 30 ms, Stöße sofort |

**Eingabe (8 Byte):**

| Byte | Typ | Bedeutung |
|---|---|---|
| 0 | u8 | Version = 1 |
| 1 | u8 | Laufende Nummer (zählt hoch, Überlauf erlaubt) |
| 2–3 | i16 | Lenkwinkel in 1/100 Grad, rechts positiv (±100° = ±10000) |
| 4 | u8 | Gas 0–255 (Abzug ziehen) |
| 5 | u8 | Bremse/rückwärts 0–255 (Abzug drücken) |
| 6 | u8 | Tasten (Bitmaske): Bit 0 = Taster A (Schießen), Bit 1 = Taster B (Ablegen), übrige Bits 0 |
| 7 | u8 | Status: Bit 0 = Mitte kalibriert |

Das Spiel rechnet: `steer = (Winkel − Totzone) / (min(LOCK, max. Winkel) − Totzone)`, begrenzt auf −1…1; `thr = Gas/255`, `brk = Bremse/255`, `fire = Bit 0`, `drop = Bit 1` von Byte 6. Die Mitte und die Totzone des Abzugs verwaltet der ESP selbst.

**Force Feedback (10 Byte, Spiel → Lenkrad):**

| Byte | Typ | Bedeutung |
|---|---|---|
| 0 | u8 | Version = 1 |
| 1 | u8 | Laufende Nummer |
| 2 | u8 | Rückstellkraft 0–255 (0 = keine, 255 = volle Kraft) |
| 3 | i8 | Mittelpunkt der Rückstellung −127…127 als Anteil des max. Lenkwinkels, rechts positiv (Gegenlenken beim Driften) |
| 4 | u8 | Dämpfung 0–255 (bremst schnelle Lenkbewegungen) |
| 5 | u8 | Rubbeln: Stärke 0–255 |
| 6 | u8 | Rubbeln: Frequenz in Hz (0 = aus) |
| 7 | i8 | Stoß: Stärke und Richtung −127…127, rechts positiv |
| 8 | u8 | Stoß-Nummer: Ändert sie sich, spielt der ESP den Stoß einmal ab (ca. 70 ms) |
| 9 | u8 | Bit 0 = aktiv (sonst eigene Rückstellung des ESP), Bit 1 = Totalschaden |

Der ESP rechnet daraus das Motormoment (Anteile von −1…1, Summe begrenzt): `Rückstellkraft · (Mitte − Winkel/max) − Dämpfung · Lenkgeschwindigkeit + Rubbeln · Rechteck(Frequenz) + Stoß`.

## Aktueller Stand
- Version 5: **Rennmodus**
  - Lobby, Spieler, Bots, Schaden, Reifen, Box, Totalschaden, Anzeige, Countdown, Siegeranimation (siehe Anforderung 20)
  - Getestet mit Playwright:
    - Beamer 1280×720: 3 Bots fahren 2 Runden in etwa 21 s, Boxenstopps finden statt, keine Fehler
    - Spielerauto mit Tastatur: fährt, prallt an der Bande ab, nimmt Schaden und lässt sich von der Bande wegdrehen
    - Handy 449×830 mit Brücke und 4 Bots: Anzeige liegt im freien Bereich (Stufe `mini`), Autos fahren über und unter der Brücke
    - Version 5.6 (Teile dicht an Rand/Hindernis): Start/Ziel senkrecht, Curb 0,5 px vor dem rechten Rand (412×856, Maßstab 100 %): vorher 0 von 31 Versuchen gültig, jetzt etwa 30–50 %. Mit Maßstab 43 %: 0 von 52 → 43 von 50. Direkt an einem Hindernis: 0 → 26 von 38. Die fertige Strecke ragt nicht über den Rand und nicht ins Hindernis. Einzelpunkt-Striche der Handzeichnung zählen nicht mehr für die Flächengröße.
    - Version 5.5 (Fläche = Bildschirm, wenn alles passt): Gespeicherte Fläche 412×1100 auf 412×917 mit „Kurze Gerade“ an sichtbarer x 392: vorher rot, jetzt ok. Inhalt, der nicht passt, wird weiter eingepasst; Klick und Ziehen treffen.
    - Version 5.4 (Ansicht): Ein Layout von 1280×720 auf einem 800×380-Schirm passt vollständig und zentriert (Maßstab 0,53). Antippen und Ziehen treffen exakt, ein Rennen läuft, Regressionstests ohne Fehler.
    - Version 5.3 (Sound):
      - Echtzeittest mit AudioContext: Startampel-Töne, Musik ab „LOS“, Ereignisse werden gespielt, Ton-Knopf schaltet `master` auf 0, keine Fehler.
      - Motorpegel beim Mitschwimmen nahe 0, laut nur bei Tempowechseln.
      - Bot-Rennen mit 6 Bots über 3 Runden: ca. 27 Drifts, 8–16 Boosts, 13–18 Überholmanöver, alle Runden- und Zielereignisse.
      - Nicht getestet: echtes Hörerlebnis (Lautstärkeverhältnisse) und Gamepad-Vibration an echter Hardware.
    - Version 5.2:
      - Abkürzungstest auf dem Handy-Layout mit Brücke: 58 Querfahrten mit Vollgas auf nahe Nachbarabschnitte. Ohne Sperre erreichten 24 den fremden Abschnitt, mit Sperre keine.
      - Maßstab 15–35 % auf 1280×720 und 1920×1080 erzeugt Strecken in höchstens ca. 2,2 s.
      - Bots fahren 2 Runden in ca. 17–21 s, Siegerbild liegt hindernisfrei.
    - Version 5.1: Anzeige auf dem Beamer liegt frei (nicht mehr über den Boxengaragen); ohne Boxengasse sind Schaden und Reifen aus; Querschlupf mit vollen Reifen 0, mit leeren Reifen ca. 0,66·vmax
  - Nicht getestet: echte Gamepads (die Belegung folgt dem Standard-Mapping); Handys haben keine Tastatur, dort ist also nur ein Bot-Rennen oder ein Gamepad sinnvoll
- Version 4:
  - Tour-Reihenfolge für viele Teile
  - Einrasten und Verbindungen von Teilen
  - „Strecke von Hand zeichnen“ (geschlossen und offen)
  - „Richtung umkehren“
  - Start nicht auf Brücke, Kuppe oder Boxengasse
  - Tests:
    - freie Strecken unverändert gut, 16–30 von 30 gültig
    - geschlossene Handzeichnung wird nachgefahren
    - offene Linie führt durch die Lücke
    - Einrasten von Start, 90°-Kurve und Gerade ergibt 2 Verbindungen und eine Strecke
    - Umkehren funktioniert
  - Nachgestellte Nutzer-Layouts (Handy 449×830, Maßstab 50 %, 13 Teile, 3 Hindernisse, Teile dicht an dicht):
    - zweites Layout: vorher 0 von 40, jetzt 14–18 von 30 bzw. 40 Versuchen gültig, komplette Strecke wird erzeugt
    - erstes Layout: ebenfalls 14 von 30
  - Regression: freie Strecken 11–30 von 30, alle Teile-Szenarien 4/4
- Version 3:
  - Maßstab-Regler
  - Button „Jetzt loslegen“
  - rote Live-Prüfung der Teile inkl. Anschlusskurven
  - Rasen darf überlappen
  - glatte, knickfreie Strecken: harte Tangentenführung, Bilaplace-Ausrunden, Glattheitsregel, Breiten-Kegel
  - roter Fehlversuch bei unmöglichen Strecken
- Mit Chromium/Playwright getestet:
  - **Beamer-Format 1280×720 mit 2 Hindernissen**, je 30 Einzelversuche: 12–30 gültig je Kombination aus Größe und Schwierigkeit, 51–146 ms pro Versuch.
    Damit wird in jeder Kombination innerhalb von etwa 2 s eine Strecke gefunden.
  - **Generierung mit Teilen**, je 4 Durchläufe pro Schwierigkeit, alle erfolgreich:
    - Start/Ziel unten oder oben
    - Kurve 90° mit Kreis-Hindernis
    - Brücke: alle Stufen in ca. 1,5–2 s
  - **Hochformat (Handy)** mit Gerade am rechten Rand und Boxengasse: Die Gerade wird akzeptiert, weil es geradeaus weitergehen kann. Bei großer Runde wird eine Strecke gefunden.
  - Zu nah am Rand liegende Teile werden sofort mit Meldung und roter Anzeige abgelehnt, z. B. eine Kuppe 125 px unter dem oberen Rand oder eine Brücke neben einem Stern.
  - **iPhone-Simulation:**
    - „Jetzt loslegen“ erscheint auf leerem Schirm und öffnet das Menü.
    - Das Platzieren eines Teils funktioniert, die rote Anzeige erscheint live beim Ziehen an den Rand.
    - Der Maßstab-Regler greift.
- **Bekannte Einschränkungen:**
- Version 6: **Mehrspieler per WebRTC** (Anforderung 24). Getestet mit Playwright, lokalem PeerServer, Host 1280×720 und emulierten Handys (Pixel 7, iPhone 13, quer 860×400):
  - Beitreten per Code, Spieler erscheint in der Lobby, Rennstart erreicht das Handy, Gas und Lenken per Touch steuern das Auto auf dem Host.
  - Zustandsbilder im Abstand von 16,7 ms; die Handy-Position weicht nur wenige Pixel (≈ 35 ms Puffer) vom Host ab.
  - Kicken, Umbenennen, Beitritt während des Rennens („pending“ beim Host, Zuschauen am Handy, danach in der Liste), Verbindungsabbruch mit automatischem Wiederverbinden (Auto bleibt), Neuladen des Hosts (Handy kommt von selbst zurück), Ergebnisbild am Handy.
  - Version 7.16.1: Anforderung 40.
  - Version 7.16: Anforderung 39. Getestet: rückwärts geschobenes Handy-Auto → nach 0,8 s noch kein Overlay, nach 2,2 s Overlay plus Muster 112/80/112; 0,8 s richtig herum → weg. Pulse 15–17 ms. Regressionstests bestehen.
  - Version 7.15: Anforderung 38. Getestet: alte Wahl „Tasten“ gespeichert → Joysticks; Vibrationsschalter vibriert (Browser und nachgebildete App-Hülle 4), Markierungen bleiben richtig; Android-Hülle 4 kompiliert, 27 Updater-Prüfungen OK; Wiesen wie oben; Regressionstests bestehen.
  - Version 7.14: Anforderung 37. Getestet:
    - Rennen mit 5 Bots: 8–25 Schüsse, Abpraller, Einschläge, Dreher, Geschenke und Öl ohne Fehler; Dreher auf der Geraden: Endwinkel −8,3/−7,6/−1,4°, Fahrtrichtung bleibt, ~80 % Tempo. Bilder von Geschenk, Öl, Geschoss und Munitionsanzeige geprüft.
    - Handy sieht Geschosse, Munition und Vorrat; Handy-Pulse 10–21 ms.
    - `fixGrass`: Haarnadel innen 0 / außen 25; kleine und mittlere schwere Strecke, Bots fahren 2 Runden durch.
    - App-Empfehlung: Android, Android TV, Windows, iPhone richtig, Mac keine, in der App-Hülle keine, „✕“ bleibt gespeichert.
    - Regressionstests bestehen; Bots (nur Bots, großes Oval mit Waffen): Leicht 40–49 s, Mittel 36–39 s, Schwer 33–35 s.
  - Version 7.13.1: Keine Geräteauswahl für Controller, die schon selbst vibrieren (Wunsch des Nutzers). `padVibSelf(g)` ist wahr bei `vibrationActuator` und entweder Nicht-Sony-Kennung (Xbox, Switch …) oder einer Original-Sony-Produktkennung (`PS_ORIG`: 05c4, 09cc, 0ba0, 0ce6, 0df2). Sony mit unbekanntem Produkt oder ohne `vibrationActuator` (typisch für Nachbauten) → Auswahl wie bisher. Ein schon freigegebenes HID-Gerät wird weiter bevorzugt (`psFor`). Geprüft: Nachbau → Fenster, Xbox und DS4 original → kein Fenster.
  - Version 7.13: Joysticks als Standard am Handy, Dauer-Vibration am Handy, sachtes Fahrbahn-Feedback überall.
    - Handy: `CMODE` startet mit `'stick'`; nur wer selbst auf Tasten umgeschaltet hat (`obstacleracer.cmode = 'btn'`), behält Tasten.
    - Handy-Vibration wie Gamepad und Lenkrad (`clientHaptics`): Die Vibrations-Schnittstelle kennt nur an/aus, deshalb Stärke = Pulslänge, Dichte = Abstand.
      - Fahrbahn 4–9 ms alle 260–90 ms je nach Tempo;
      - durchdrehende Räder 10 ms alle 60 ms;
      - Rasen 14–30 ms alle 45 ms;
      - Totalschaden 30/70 ms.
      - Ereignis-Muster (Treffer, Runde, Ziel …) haben Vorrang (`NET.vibUntil`).
      - Geht im Android-Browser und in der Android-App (Recht VIBRATE ist da). iPhone/iPad geben Webseiten und WKWebView keine Vibrations-Schnittstelle; dafür bräuchte die iOS-Hülle einen Baustein.
    - Fahrbahn-Feedback ganz sachte, mit dem Tempo stärker: Lenkrad Rubbeln 0,04–0,12 bei 18–60 Hz; Gamepad schwacher Motor 0,03–0,10; Handy-Pulse wie oben. Rasen, Drift und Stöße liegen deutlich darüber.
    - Frage des Nutzers: Geht PS-Vibration auch „auf dem normalen Weg“? Über die Gamepad-Schnittstelle (`vibrationActuator`) nur, wenn der Browser den Controller als Original erkennt: Chrome/Edge kennen die Sony-Kennungen von DualShock 4 und DualSense und senden dann selbst. Nachbauten wie der Data-Frog-Controller melden sich oft anders oder verstehen Chromes Meldung nicht, darum WebHID. Original-PS-Controller, die den normalen Weg können, lösen trotzdem einmalig die Geräteauswahl aus (nur Xbox wird ausgelassen); das kann bei Bedarf verfeinert werden.
  - Version 7.12.1: Die WebHID-Vibration funktioniert beim Nutzer (Data-Frog-PS4-Nachbau). Wunsch: kein Testknopf und keine eigene Freigabe, „das muss automatisch in einem klappen“.
    - Knöpfe „Vibration testen“ und „PS-Vibration freigeben“ samt `padVibTest` entfernt.
    - `psAuto(g, click)` beim Verbinden eines Gamepads im Dialog: Kann das Gamepad nicht schon selbst vibrieren (Xbox/XInput/045e werden ausgelassen) und ist noch kein passendes HID-Gerät freigegeben, öffnet der Browser sein Auswahlfenster. Das ist nur direkt nach einem Klick erlaubt: beim Antippen „Verbinden“ sofort, beim Verbinden per Tastendruck am Controller mit dem nächsten Klick (z. B. „Fertig“). Danach kurze Bestätigungsvibration.
    - Der Browser merkt sich das Gerät: beim Laden `getDevices`, beim Wiedereinschalten `hid` `connect`. Die Frage kommt also nur einmal.
    - Geprüft mit nachgebildetem Gerät (das Auswahlfenster nur mit Nutzergeste): Antippen → Fenster sofort; Taste halten → Fenster erst beim Klick auf „Fertig“; Xbox → kein Fenster.
  - Version 7.12: Lenkeinschlag an den Rädern, PlayStation-Vibration direkt über WebHID.
    - Vorderräder drehen sich mit dem geglätteten Lenkwert `c.st` (bis 32°). Damit die Handys das auch zeigen, steht `st` im Zustands-Schnappschuss (`SNAP_C` 15 → 16, Feld 15, interpoliert).
    - Rückmeldung des Nutzers: Beim Testknopf keine Vibration mit einem PS4-Nachbau von Data Frog; sie soll mit allen PS-Controllern gehen. Die Gamepad-Schnittstelle des Browsers (`vibrationActuator`) vibriert nur bei Original-Controllern zuverlässig. Deshalb zusätzlich ein eigener Treiber über **WebHID** (`PSHID`, `psSend`):
      - DualShock 4: USB Meldung 0x05 (32 Byte: Flags 0x07, Motor schwach/stark, Lichtleiste dunkelblau); Bluetooth 0x11 (78 Byte, 0xC0, Flags 0x07, CRC32 über 0xA2 + 74 Byte).
      - DualSense: USB 0x02 (48 Byte, valid_flag0 0x03, Motor rechts/links); Bluetooth 0x31 (78 Byte, Tag 0x10, CRC32).
      - Die Art wird an den Ausgabe-Meldungen erkannt, die das Gerät anbietet (`psKind`). Freigabe automatisch beim Verbinden (seit 7.12.1, `psAuto`) (Filter: Sony oder jedes Gamepad, da Nachbauten oft andere Hersteller-IDs haben). Der Browser merkt sich das Gerät (`getDevices` beim Laden).
      - Zuordnung: freigegebene HID-Geräte der Reihe nach zu den verbundenen Gamepads. `padRumble` nutzt HID, sonst `vibrationActuator`; Stopp-Meldung nach Ablauf.
      - Geprüft mit nachgebildetem WebHID-Gerät: alle vier Meldungsarten mit richtiger Länge und gültiger CRC, beide Motoren voll, danach Stopp.
      - Einschränkung: WebHID gibt es nur in Chrome/Edge am Computer. In der Android-App (WebView) gibt es weder WebHID noch Gamepad-Vibration; ob die Windows-App (WebView2) WebHID freigibt, ist ungeprüft. Falls nicht, wäre ein allgemeiner Hüllen-Baustein nötig (z. B. `ObstacleShell.hidWrite` oder `padVibrate`), also ein einmaliges Hüllen-Update.
    - Technik-Hinweis: Dieser Teil von `index.html` liegt in einem Block. `async function` und `const` sind dort außerhalb nicht sichtbar, deshalb `window.psRequest`/`window.PSHID`.
  - Version 7.11.2: Gamepad-Rückmeldung des Nutzers („L2 zu stark, DualShock vibriert nicht, der Controller kann es aber“):
    - L2 fein dosierbar: `brk = 0,65 · L2^1,7` (halb gedrückt ≈ 0,20, voll 0,65 ≈ Stopp aus Höchsttempo in 0,5 s statt 0,33 s). Steuerkreuz runter = 0,65. Lenkrad und Tastatur unverändert.
    - Es liefen zwei Vibrationsquellen (`haptics` und `padFFB`), die sich gegenseitig abbrachen. Jetzt nur noch `padFFB`; Treffer (`hitR`) fließen dort in den starken Motor ein.
    - Diagnose: Knopf „Vibration testen“ je Gamepad im Dialog „Controller verbinden“ (`padVibTest`). Er vibriert 0,7 s voll und meldet, ob Browser/App überhaupt eine Vibrationsschnittstelle (`vibrationActuator`) anbieten und was `playEffect` antwortet; das steht auch in der Aufzeichnung (`padVib`).
    - Offen: Fehlt die Schnittstelle in einer App-Hülle (vermutlich Android-WebView), bräuchte es einen allgemeinen Hüllen-Baustein, z. B. `ObstacleShell.padVibrate(index, schwach, stark, ms)`, also ein einmaliges Hüllen-Update. Erst nach der Rückmeldung des Tests entscheiden.
  - Version 7.11.1: Startaufstellung sauber hinter der Ziellinie (Wunsch des Nutzers). `gridSlot(t, start, k, m)` rechnet entlang der Strecke: Vorderkante von Kästchen k = halbe Schachbrettbreite + 0,2 WL + (k−1)·0,8 WL, Automitte 0,55 WL dahinter, Seiten abwechselnd. Die Kästchen (1,1 WL lang) und die Autos nutzen dieselbe Rechnung, so steht jedes Auto ganz in seinem Kästchen. Geprüft per Bildschirmfoto; Regressionstests und Bot-Test bestehen.
  - Version 7.11: Gamepad im PlayStation-Profil mit Vibration, Höchsttempo nach Geradenanteil. Getestet:
    - Gamepad: R2 halb gedrückt → Gas 0,5; ✕/○ zählen Schießen/Ablegen; Vibration 34 Aufrufe in 1,5 s, schwach bis 0,68 (Rasen), stark 1,0 (Stoß).
    - `vmaxF`: Oval 1,12, gemischte Strecke 1,06, schwere Strecke 1,04.
    - Bots auf dem großen Oval (nur Bots): Leicht 35 s, Mittel 31–33 s, Schwer 27–29 s.
    - Regressionstests bestehen.
  - Version 7.10: Lenkrad-Testseite und tempoabhängige Lenkung (Anforderung 36). Getestet:
    - Prüfstand 15/15; die alte Physik fällt bei beiden neuen Lenkprüfungen durch (3,46 rad/s bzw. 0,69 rad/s).
    - Testseite mit nachgebildetem Lenkrad (Sinus-Lenkung/-Gas, dann Sprung und Stille ohne Abbruchmeldung): Der Sprung wird orange markiert, der Wächter trennt nach 0,7 s und verbindet neu. Die Pause (1,7 s) wird gezählt, die Vergrößerung zeigt sie. Force Feedback wird gesendet (~33/s); Speichern über `saveFile`. Erreichbar aus dem Controller-Dialog.
    - Bots (3 Runden, nur Bots): Leicht 43 s, Mittel 36–39 s, Schwer 31–32 s.
    - Regressionstests bestehen.
  - Version 7.9.2: dritte Aufzeichnung ausgewertet (Rasen 27 → 17 %), Wächter nach 0,6 s, `rec_analyze.js` zeigt das Gas vor Pausen.
  - Version 7.9.1: Handy-Layout.
    - Abstand zwischen „App beenden“ und dem Beitreten-Formular (`.hexit` unten 18 px).
    - Zahlenfelder in der Lobby: Wird es zu eng, rutschen die Knöpfe unter den Text (`.opt` mit `flex-wrap`), statt ihn zu überdecken; weiche Trennung in „Boxen­stopp“.
    - Geprüft bei 360 und 412 px Breite: keine Überschneidung von Text und Knöpfen, Abstand 18 px.
  - Version 7.9: zweite Aufzeichnung ausgewertet, Fahrverhalten verbessert (Anforderung 36). Getestet:
    - Prüfstand 13/13: Höchsttempo 100 % (alt 155 %), Halbgas 79 % (alt 128 %), Einlenken 133 ms Tastatur / 83 ms analog (alt 133/133), 0→90 % in 0,70 s (alt 0,52 s), engster Bogen 1,27 WL, Bande frei nach 0,15 s, Oval 10,88 s ohne Bandenkontakt.
    - Bots (3 Runden, nur Bots): Leicht 38–40 s, Mittel 33 s, Schwer 26–29 s. Mit stehendem Menschen: 48–51 / 43 / 29 s.
    - Wächtertest: Nach dem Verstummen ab 0,5 s Gas 0, nach ~1,15 s Trennen und sofort neu verbinden; die Eingaben kommen nach ~1,3 s wieder an.
    - Regressionstests bestehen (Bot-Rennen, Aufzeichnung, Lenkrad, Handy, Mehrspieler mit Gamepad, Überlagerung, TV). Keine neue exe nötig (nur Web-Update).
  - Version 7.8: erste Aufzeichnung des Nutzers ausgewertet (Befunde und Maßnahmen unter Anforderung 36). Windows-Hülle 2.1 mit schnellem Bluetooth-Takt. Getestet:
    - Das Lenkrad verstummt mitten im Rennen, ohne dass ein Abbruch gemeldet wird. Nach 0,25 s kommen noch Gas 0,78 und Lenkung 0,21 an; ab 0,5 s Gas 0 bei gehaltener Lenkung; ab 1,5 s `wheelStale` und `wheelWatchdog`, dann Trennen, `wheelRetry` und `wheelConnected` mit `link: "schnell:Success"`. Danach kommen die Eingaben wieder an.
    - Die Aufzeichnung enthält das Force Feedback.
    - Regressionstests und C#-Tests bestehen. Nicht unter Windows gestartet.
  - Version 7.7: Aufzeichnung, ein Dialog für alle Controller, Lenkrad in der Windows-App (Anforderung 36). Getestet:
    - Ende-zu-Ende mit nachgebildetem Lenkrad, Rennen mit Aufzeichnung, Funklöchern von 0,82 s und 2,5 s und zwei Markierungen. Das kurze Funkloch kostet keine Eingabe mehr (vorher Abbruch nach 0,5 s). Das lange erkennt `rec_analyze.js` als „Lenkrad meldet Eingabe, Auto bekommt keine: 1× 1,00 s, letzte Meldung 1513 ms alt“, mit `wheelStale`/`wheelFresh`. Beide Markierungen erscheinen mit Umfeld.
    - Dialog: Vor dem Verbinden bietet die Lobby nur Tastaturen an. Die Liste zeigt das Gamepad und die „Fernbedienung“; 1,3 s Halten verbindet das Gamepad (`gp0`), die Fernbedienung bleibt außen vor. Lenkrad über denselben Dialog; Lobby mit Trennen.
    - Windows-Bridge: das echte Skript aus `BridgeJs.cs` im Browser mit nachgebildetem Host. Ablauf Suche (Name aus getrennter Scan-Antwort) → Verbinden → Lesen → Benachrichtigung → Schreiben, das Auto bekommt Gas 0,78 / Lenkung 0,21, `saveFile` erhält gültiges JSON. Ein vorhandenes `navigator.bluetooth` wird ersetzt.
    - exe baut ohne Warnungen und verweist nur auf Bibliotheken von .NET Framework 4.8 und Windows (geprüft mit System.Reflection.Metadata). C#-Tests 19/19. **Nicht unter Windows gestartet**, Bluetooth dort ungetestet.
    - Regressionstests (Mehrspieler mit Gamepad am Beamer, Handy, TV, Hüllen, Überlagerung, Bots, Lenkrad, Kontextmenü) bestehen.
  - Version 7.6: Lenkrad-Suche mit Fehlerdiagnose, sichere Fläche am Handy, Bot-Stärke (Anforderung 35). Alles per Web-Update, keine neue App nötig. Getestet:
    - Geräteauswahl mit nachgebildeter Hülle: ohne Geräte → Standort-Hinweis; nur fremde Geräte → „2 Bluetooth-Geräte in der Nähe, aber kein Lenkrad“ plus Verbindungs-Hinweis, „Alle Geräte zeigen“ listet beide; mit Lenkrad → nur das Lenkrad.
    - Sichere Fläche: App quer 34/14/34/14 px, App hochkant 14/34/14/34, Browser-Handy 14 ringsum, Beamer 0. Code, QR-Code, Rennen- und Vollbild-Knopf liegen jeweils innerhalb. Überlagerungstest (30 Fälle) weiter ohne Überlagerung.
    - Bots (3 Runden, 3 Bots, gleiche Strecke), Zielzeiten nur mit Bots: Leicht 36–38 s, Mittel 33–35 s, Schwer 27–28 s (wie vorher). Mit einem stehenden Menschen: Leicht 51–55 s, Mittel 41–42 s, Schwer unverändert (Gummiband).
    - Regressionstests (Mehrspieler, Handy, TV, Hüllen, Bot-Rennen, Lenkrad, Kontextmenü) bestehen.
  - Version 7.5: Fahrphysik `drive.js`, Lenkrad am Android-TV, Kontextmenü-Fix, portable Windows-exe (Anforderung 34). Getestet:
    - Prüfstand `tools/drive_test.js`: alle 10 Prüfungen bestehen. Die alte Physik fällt bei 5 durch: Wendekreis 1,98 statt 1,47 Wagenlängen; nach dem Bandentreffer nie wieder frei; 2 % Tempo nach 3 s bzw. beim Schrammen (neu: 155 % bzw. 110 %).
    - Bot-Rennen fahren zu Ende; Mehrspieler-, Handy-, TV-, Hüllen- und Überlagerungstests bestehen.
    - Kontextmenü (echte Eingaben in Chromium): Maus-Rechtsklick öffnet das Menü. Touch-Halten mit gemeldetem `contextmenu` und Greifen öffnen keins mehr (vorher je 1 Menü).
    - Lenkrad über eine nachgebildete Android-Hülle 3: Auswahl filtert, Verbinden, Lesen, Benachrichtigung, Schreiben, selbstständiges Wiederverbinden.
    - APKs: TV versionCode 5 (3.0), Handy 3 (3.0), gleiches Zertifikat, Bluetooth optional. Windows: C#-Tests 19/19. Nicht auf echter Hardware getestet.
  - Version 7.4: Hüllen ohne Logik, Samsung-TV (Anforderung 33). Getestet in Chromium:
    - Android TV mit nachgebildeter Hülle 2, Finger-Drücke als echte Touch-Ereignisse (CDP): Zeiger bewegt sich (0,6 s → 227 px), OK tippt „Neues Spiel“, OK halten öffnet das Menü, Zurück schließt es, Doppel-OK greift ein Hindernis und zieht es 532 px ohne Menü, Rand-Scrollen im Rennen-Menü bis genau zum Ende, Zurück zweimal → `exit()`, Menü-Taste schaltet den Zeiger aus.
    - Samsung mit dem echten Lader aus `apps/samsung-tv/build` und echten Tastenereignissen (Tizen-keyCodes): ohne Netz mitgelieferte Kopie, mit Netz (CORS-Server als Update-Adresse) Online-Fassung mit demselben Spielstand, danach offline die gemerkte Fassung. Tippen, Halten → Menü, Zurück, Greifen + Ziehen (575 px), Anleitung per `openPage` mit Pfeil-Scrollen und Zurück zum Spiel (Hindernis noch da).
    - Dabei gefunden und behoben: Ein OK in den ersten 0,4 s nach dem Laden galt als Doppeldruck.
    - APKs: TV versionCode 4 (2.0), Handy versionCode 2 (2.0), gleiches Zertifikat; dex enthält `keys`/`touch`. Updater-Tests 27/27, Regressionstests bestehen.
    - Nicht getestet: echter Samsung-Fernseher (kein Tizen-Emulator hier), Signieren (braucht das Samsung-Zertifikat des Nutzers).
  - Version 7.3: Symbol „App beenden“, Greifen ohne Menüs, Lenkung, Motorklang (Anforderung 32). Getestet:
    - Lenkung (`snd/s1.js`, 1 s Eingabe): Lenken im Stand 0° Drehung, 0 Weg. Gas + Lenken: nach 0,25 s 9° auf 18 Einheiten, nach 1 s 86° auf 89 Einheiten (Bogen ≈ 1,2 Wagenlängen). Bremse + Lenken: rollt rückwärts im Bogen. Bot-Rennen werden fertig, etwa 5 % langsamer als vorher.
    - Motor: Hörprobe offline gerendert (Anfahren, Hochschalten, Bremsen, Gas weg, wieder Gas), keine Fehler. Drehzahl laut Gangberechnung 2000 U/min im Stand bis 6000 bei Höchsttempo, 7000 mit Boost; Schalten bei 30/56/82 % Tempo.
    - Langes Drücken: normal öffnet es das Menü, mit `__tvGrab` nicht. Beenden-Eintrag mit Symbol in der Windows-Hülle, im Browser und auf iOS keiner.
    - Regressionstests (Mehrspieler, Handy-Steuerung inkl. Motor am Handy, Rennen, Überlagerungen 30/30) bestehen. TV-APK versionCode 3 (1.2), gleiches Zertifikat.
  - Version 7.2: Keine Überlagerungen, TV-Scrollen, Ton-Knopf am Handy, Wiese im Bild. Getestet:
    - Überlagerungsprüfung (`ov/o2.js`): 6 Bildgrößen (1280×720, 960×540, 1920×1080, 1024×768, Handy quer und hoch) × 5 Hindernis-Lagen (leer, alle Ecken, oben links, oben rechts, alle Ränder); Zustände Einrichtung, mit Strecke, Rennen-Menü, Einstellungen, Hilfe-Fenster, laufendes Rennen. 30 Fälle, 0 Überlagerungen (Rechteck-Schnitt der Bedienelemente untereinander, gegen Hindernis-Umrisse und Fahrbahn; Fenster gegen Bedienelemente, im Bild und scrollbar).
    - Scroll-Skript am Rennen-Menü (Handy quer, 368 von 582 px sichtbar): Mitte scrollt nicht, Rand scrollt bis genau zum Ende und meldet dann „nicht gescrollt“ (Zeiger fährt weiter), Seitenweise-Blättern geht, außerhalb nichts.
    - Ton-Knopf am Handy nach Vollbild-Wechsel im Rennen versteckt, am Beamer sichtbar.
    - Generator (je 6 Runden): Wiese außerhalb bei „Groß“ Leicht/Mittel 0 %, Schwer im Schnitt unter 4 % der Punkte, mit Hindernissen 0 %; bei Klein/Mittel 0 %. Die Fläche bei „Groß“ bleibt bei 36–51 %.
    - TV-APK versionCode 2 (1.1), gleiches Zertifikat wie 1.0, lässt sich also darüber installieren. Regressionstests (Mehrspieler, Handy-Steuerung, Rennen, Hüllen-Verhalten) bestehen.
  - Version 7.1: App beenden, große Strecken füllen die Fläche, Mauszeiger, Rennstart → Projektionsmodus (Anforderung 30). Getestet:
    - Browser: kein Beenden-Eintrag. Simulierte Windows-Hülle: Knopf und Menüeintrag rufen `exit()` auf. Simulierte iOS-Hülle: kein Eintrag.
    - Rennstart aus dem Bearbeitungsmodus landet im Projektionsmodus.
    - Zeiger: Browser bewegt/still/bewegt = sichtbar/aus/sichtbar; Windows immer sichtbar.
    - Generator: Groß Leicht/Mittel/Schwer, auch mit Hindernissen, je 5 Läufe ohne Fehlschlag in ca. 2–3 s.
    - Alte Tests (Rennen, Mehrspieler, Steuerungen) laufen weiter. Die Apps sind nicht neu installiert worden, die Änderung kommt per Web-Update.
  - Version 7.0: **App-Hüllen** (Anforderung 29). Geprüft:
    - Android TV und Android-Handy bauen mit dem Skript und mit Gradle. APK-Inhalt laut `aapt2 dump badging`: TV-Launcher-Eintrag mit Banner, Touch/Kamera/WLAN/Gamepad optional, Web-Dateien in `assets/web`; Signatur v2+v3 gültig, zipalign ok.
    - Updater: 27 Prüfungen (Java) bzw. 14 (C#) gegen einen lokalen HTTP-Server bestehen. Abgedeckt sind Erststart, Teil-Update (nur 1 Datei geladen), Neustart-Umschaltung, Aufräumen, falsche Prüfsumme, zu alte Hülle, Pfad-Angriff, offline, Zeitüberschreitung (0,5 s), Umzug über `updateBase` und Neuinstallation.
    - Verhalten der Android-App in Chromium nachgebildet (Dateien direkt aus dem APK unter `https://appassets.androidplatform.net/`): sicherer Kontext, Schrift lokal, Versionszeile, langes Drücken per Touch öffnet das Menü, QR-Link zeigt auf GitHub Pages, ein Handy tritt bei, `localStorage` bleibt.
    - Windows-exe baut (PE GUI, .NET 4.8).
    - **Nicht auf echten Geräten getestet:** kein Android-Emulator hier (ohne KVM), kein Windows, kein Mac. Die iOS-Quellen sind nicht übersetzt.
  - Version 6.6: Lenkrad-Taster A/B lösen Schießen/Ablegen aus (Flanke über `carActions()`). Getestet mit simuliertem Lenkrad (A, A gehalten, B, B gehalten, A+B): fire 2×, drop 2×; Festhalten löst nicht erneut aus, keine Konsolenfehler.
  - Version 6.5: Joystick-/Tastenansicht am Handy, Querformat-Hinweis, Schießen/Ablegen. Getestet: Hinweis hochkant sichtbar, quer weg; Feuer 2× und Ablegen 1× am Handy, Strg/Shift links an Tastatur 1 und R2/L2 am (simulierten) Gamepad kommen als je ein Ereignis beim Host an; Gamepad fährt mit A; Joysticks liefern Gas 1 und Lenkung 0,41 analog, nach dem Loslassen 0. Ältere Tests laufen weiter (Handy-Test jetzt quer).
  - Version 6.4: Anleitung `anleitung.html` mit Knopf im Startmenü. Geprüft mit Playwright (Desktop 1440×900 und iPhone 13) an allen Szenen, ohne Konsolenfehler; Klick auf den Knopf öffnet die Anleitung, `?join=` öffnet das Beitreten-Formular.
  - Version 6.3: QR-Code und Knopf weichen einzeln aus; beim Schieben eines Hindernisses nach links oben rückt zuerst der Knopf, dann der QR-Code an die nächste freie Randstelle, sobald die Fläche des Hindernisses sie erreicht (nicht erst der Mauszeiger); Generierung danach ohne Springen.
  - Version 6.2: Neuer Code bei jedem „Neues Spiel starten“; Ecken-Block weicht einem Hindernis oben links nach oben rechts aus; 8 Generierungen im Querformat ohne Treffer im Block und ohne Springen des Blocks; Quer → Hoch → Quer: Hochformat ohne Rahmen (Welt 915×2032, Inhalt mittig), zurück im Querformat wieder exakt die alte Lage.
  - Version 6.1: QR-Code am Host (mit jsQR aus dem Bild dekodiert = Beitrittslink), vergrößerte Ansicht, Scan am Handy mit simulierter Kamera (QR erkannt, Peer-Server aus dem Link übernommen, Beitritt klappt), abgelehnte Kamera zeigt Meldung, Verbindungsweg „direkt im WLAN“ angezeigt.
  - Ältere Tests (Rennen, Abkürzungssperre, Vollbild, Einpassen, Streckenbau) laufen weiter; sie müssen jetzt zuerst „Neues Spiel starten“ antippen.
  - Bei kleiner Runde mit Schwierigkeit „Schwer“ passen nur wenige Kurven auf die Fläche.
  - Ist der beste Versuch ein Fehlschlag, kann seine rote Linie selbst verschlungen aussehen. Sie zeigt nur, wo es zu eng ist.
- Am Handy aufrufbar unter https://claude.ai/artifact/9EKjEW1z5QpnULU2NFeeoe. Nach Änderungen muss das Artifact neu veröffentlicht werden (Slug `42a551e6-7b12-4ec1-9488-0230a6b8444d`, zuletzt Version `1798844990-1fc6` (v7.16.1), Dateien `index.html`, `drive.js`, `bleshim.js`, `anleitung.html`, `peerjs.min.js`, `qrcode.min.js`, `jsQR.min.js`, `manifest.json`, `fonts/bangers.css`, `fonts/bangers-latin.woff2`, `fonts/bangers-latin-ext.woff2`).

## Offene Punkte / Nächste Schritte
- [ ] Fahrgefühl mit echten Spielern bewerten und gezielt in `drive.js` nachstellen (Prüfstand vorher und nachher laufen lassen)
- [ ] **Lenkrad-Aussetzer klären:** Der Nutzer fährt mit der Windows-App (exe 2.0) und „Aufzeichnen“; Aufzeichnungen mit `tools/rec_analyze.js` auswerten. Dann Ursache beheben (Firmware sendet nur bei Änderung? Windows staut Meldungen? Force Feedback?) und Fahrgefühl in `drive.js` nachstellen
- [x] Windows-App 2.0 auf echtem Windows: Start, Bluetooth-Suche, Lenkrad und Speichern der Aufzeichnung funktionieren (Aufzeichnung des Nutzers vom 01.01.2027)
- [ ] **Lenkrad-Hardware mit `lenkrad.html` eingrenzen:** wild lenken und Gas geben, Force Feedback aus ↔ stark vergleichen. Kommen die Aussetzer nur mit FFB, ist es die Motor-Stromversorgung; Sprünge (orange) direkt vor Pausen (rot) zeigen den elektrischen Einbruch
- [ ] Fahrgefühl der tempoabhängigen Lenkung (v7.10) mit neuer Aufzeichnung prüfen: Drehrate auf Geraden (vorher 1,23 rad/s), Rasenanteil
- [ ] **(alt) Lenkrad-Hardware:** Aussetzer beim ruckartigen Durchziehen des Gas-Abzugs bis zum Anschlag (belegt über 3 Aufzeichnungen, siehe Anforderung 36, v7.9.2). Test im Stand, Reset-Grund des ESP (`esp_reset_reason()`), Verkabelung/Stromversorgung am Abzug prüfen
- [x] Nach dem neuen Antrieb (v7.9) erneut mit dem Lenkrad aufgezeichnet: Rasen 27 → 17 %, kein Übertempo mehr
- [ ] (alt) Nach dem neuen Antrieb (v7.9) erneut mit dem Lenkrad aufzeichnen: Rasenanteil, Kurventempo, Anschlag-Anteil vergleichen (Ziel: Rasen deutlich < 25 %); ggf. `WHEEL.LOCK` oder `thrCurve` nachstellen
- [x] Windows-App 2.1: Der schnelle Takt greift (15 ms statt 60 ms)
- [ ] (alt) Windows-App 2.1: prüfen, ob der schnelle Takt greift (`link` im Ereignis `wheelConnected`, Liefertakt in `rec_analyze.js`). Ggf. zusätzlich in der Lenkrad-Firmware ein kurzes Verbindungsintervall anfordern (ESP32: 7,5–15 ms)
- [ ] Lenkrad am echten Android-TV (XGIMI Halo) mit App 3.0: wird noch nicht gefunden (Stand 2027-01-01). Die Diagnose der Geräteauswahl sagt die Ursache. Falls der Beamer keinen Standort-Schalter hat, braucht die Hülle einen Baustein, der den Standort prüft und die Einstellungen öffnet (Hülle 4). Danach Lenkwerte, Force Feedback und Wiederverbinden testen
- [ ] Bot-Stärke mit echten Spielern abstimmen (`BOT_LVL`)
- [ ] Windows-exe auf einem echten Windows-PC testen (Start vom USB-Stick, Datenordner, Update)
- [ ] Samsung-TV: auf dem echten Fernseher testen (Laden online/offline, Fernbedienung, Sound, Mehrspieler/WebRTC, Leistung)
- [ ] **Kreativere Strecken bei „Schwer“** (Wunsch vom 2027-01-01): Der Generator soll von sich aus Streckenteile einbauen, etwa die Brücke (Achterschleife) oder Haarnadelkurven. Die Boxengasse nur, wenn man sie selbst eingefügt hat
- [ ] Lenkrad mit echter Hardware testen (ESP32-C3 Super Mini): Verbindung in Chrome/Edge, Lenkgefühl, ggf. `WHEEL.LOCK` und Totzone anpassen. Getestet ist bisher nur mit einem nachgebildeten Web-Bluetooth-Gerät in Playwright
- [ ] Force Feedback am echten Lenkrad abstimmen (Stärken in `wheelFFB`, Richtung der Stöße und des Gegenlenkens)
- [ ] Test am echten Handy und mit dem Beamer, Feedback zu Bedienung und Optik einholen
- [ ] Rennen am Beamer mit echten Spielern und Gamepads testen, Fahrgefühl (Tempo, Haftung, Schaden) feinjustieren
- [ ] Mehrspieler mit echten Handys im WLAN testen (Android/Chrome, iPhone/Safari): Verbindungsaufbau, Verzögerung, Vibration (iPhone kann nicht vibrieren), Bildrate am Handy
- [ ] Vermittlung braucht Internet (öffentlicher PeerJS-Server). Ohne Internet: eigenen PeerServer im LAN betreiben und `?peer=IP:9000` nutzen (bei https-Seiten braucht er dann TLS)
- [ ] Optional: Vorhersage des eigenen Autos am Handy (Eingabe sofort zeigen, dann an den Host angleichen), falls ~50 ms Verzögerung im WLAN stören
- [ ] QR-Scan an echten Handys testen (Android mit BarcodeDetector, iPhone mit jsQR); Kamera braucht https (GitHub Pages/Artifact ja, `http://` im LAN nein)
- [ ] Anleitung bei größeren Änderungen nachziehen (Stand: Version 6.5, Steuerung aktualisiert)
- [ ] Wirkung für Schießen und Ablegen festlegen und umsetzen (`carAction`)
- [ ] Optional (experimentell): Hindernisse per Kamera erkennen (Einschätzung siehe Gespräch 2026-12-16: machbar mit Kalibrierung über projizierte Muster, Homographie und Differenzbild, lokal im Browser)
- [ ] Klären, ob die claude.ai-Artifact-Ansicht Vollbild freigibt (sonst Hosting außerhalb, z. B. GitHub Pages, für echtes Vollbild)
- [ ] Sound am echten Beamer/Lautsprecher abhören und Pegel (Musik/Motoren/Ereignisse) feinjustieren
- [ ] Android-TV-App auf dem XGIMI Halo installieren und testen: Zeiger-Bedienung, Tempo, Ton, Update beim Start (`apps/android-tv/dist/ObstacleRacer-AndroidTV.apk`)
- [ ] Android-Handy-App, Windows-App und iOS-App auf echten Geräten testen. iOS muss auf einem Mac mit Xcode gebaut und signiert werden (kostenlose Apple-ID: App läuft 7 Tage, dann neu aufspielen; dauerhaft mit Apple-Developer-Konto)
- [ ] Prüfen, ob https://flo199213.github.io/ObstacleRacer/manifest.json erreichbar ist (aus der Session nicht möglich). Sonst bekommen die Apps keine Updates, laufen aber mit der mitgelieferten Version
- [ ] Bluetooth-Lenkrad geht in den Apps nicht (kein Web Bluetooth in WebView/WKWebView/WebView2-Standard) – bei Bedarf nativ in der Hülle nachrüsten
- [ ] Gamepad am Android-TV testen (Gamepad-API der WebView); falls nicht erkannt, Tasten der Hülle an die Seite durchreichen
- [ ] Optional: Undo/Redo für Objektänderungen
- [ ] Optional: Länge von Geraden bzw. Radius von Kurven einstellbar machen
- [ ] Prüfen, ob die dichten Nutzer-Layouts mit den echten Koordinaten auf dem Handy jetzt gehen
- [ ] Optional: Layout als Text exportieren/importieren, damit Problemfälle exakt nachgestellt werden können
- [x] GitHub Pages: Laut GitHub-API ist das Repo öffentlich und Pages aktiv (`has_pages: true`, Stand 2027-01-01). Adresse: https://flo199213.github.io/ObstacleRacer/ (Quelle: Branch `main`, Wurzelordner).
