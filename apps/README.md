# ObstacleRacer als App

Jede App ist eine leere Hülle, die ObstacleRacer im Vollbild ausführt. Sie wird **einmal** installiert; Änderungen an der Web-App kommen beim Start automatisch (nur die geänderten Dateien, von GitHub Pages). Ohne Netz startet sie mit dem zuletzt geladenen Stand.

Auch die Bedienung (Fernbedienungs-Zeiger, Scrollen, Greifen, Zurück, Beenden) steckt in der Web-App und kommt deshalb mit jedem Update. Die Hüllen laden nur, aktualisieren und reichen Tasten bzw. Befehle durch.

| Gerät | Datei | Bauen |
|---|---|---|
| Android TV (z. B. XGIMI Halo) | `android-tv/dist/ObstacleRacer-AndroidTV.apk` | `android-tv/build.sh` oder Android Studio |
| Android-Handy/-Tablet | `android-phone/dist/ObstacleRacer-Android.apk` | `android-phone/build.sh` oder Android Studio |
| Windows 10/11 | `windows/dist/ObstacleRacer.exe` (eine Datei, portabel, Version 2.1) | `windows/build.sh` (.NET-SDK 8) |
| iPhone/iPad | – (muss auf einem Mac gebaut werden; Hülle 2 mit Vibration über die Taptic Engine) | `ios/`: `brew install xcodegen && xcodegen`, dann in Xcode |
| Samsung Smart TV (Tizen, ab Modelljahr 2022) | `samsung-tv/dist/ObstacleRacer-SamsungTV-unsigniert.wgt` (muss mit deinem Samsung-Zertifikat signiert werden) | `samsung-tv/build.sh` |

## Android TV (XGIMI Halo)
1. Am Beamer: *Einstellungen → Gerätepräferenzen → Sicherheit & Einschränkungen → Unbekannte Quellen* für die App erlauben, mit der du installierst (z. B. „Downloader“ oder einen Dateimanager).
2. APK auf den Beamer bringen, zum Beispiel auf eine der folgenden Arten:
   - **Downloader-App** (aus dem Play Store) mit dieser Adresse:
     `https://github.com/flo199213/ObstacleRacer/raw/main/apps/android-tv/dist/ObstacleRacer-AndroidTV.apk`
   - **USB-Stick** und Dateimanager.
   - Vom PC mit `adb install ObstacleRacer-AndroidTV.apk` (Netzwerk-Debugging in den Entwickleroptionen einschalten).
3. ObstacleRacer erscheint in der App-Leiste (mit Banner).

Ab Version 2.0 der TV-App kommen alle Verbesserungen an Spiel und Bedienung per Update. **Version 3.0** bringt einmalig Bluetooth für das Lenkrad dazu; wer kein Lenkrad nutzt, kann bei 2.0 bleiben. **Version 4.0** (TV- und Handy-App) bringt einmalig die Vibration dazu (die Android-WebView kann selbst nicht vibrieren). Installiert wird einfach über die alte Version (gleiche Signatur), Strecken bleiben erhalten.

**Bluetooth-Lenkrad** (ab App 3.0): Rennen-Menü → *🛞 Lenkrad verbinden*. Beim ersten Mal fragt Android nach „Geräte in der Nähe“; bitte erlauben. Lenkrad einschalten, in der Liste auswählen. Bluetooth muss am Beamer eingeschaltet sein.

**Bedienung mit der Fernbedienung** (Android TV und Samsung gleich)
- **Steuerkreuz:** Zeiger bewegen (gedrückt halten = schneller)
- **Scrollen:** Zeiger an den oberen oder unteren Rand einer Liste (z. B. das Rennen-Menü) schieben und weiterdrücken. Die Liste läuft dann, der Zeiger bleibt stehen, bis das Ende erreicht ist; gelbe Winkel zeigen die Richtung.
- **Kanal +/− bzw. Seite auf/ab** (falls die Fernbedienung sie hat): Liste unter dem Zeiger seitenweise blättern
- **OK:** tippen
- **OK gedrückt halten:** langes Drücken (Menü öffnen)
- **OK zweimal schnell:** Greifen. Der Zeiger bekommt einen roten Punkt, das Steuerkreuz zieht (Hindernisse und Streckenteile verschieben). Das nächste OK lässt los. Beim Greifen öffnet sich kein Menü.
- **Zurück:** Menü schließen, zweimal schnell = App beenden
- **Menü-Taste** (Samsung: rote Taste oder Play/Pause): Zeiger aus. Dann ist das Steuerkreuz wie die Pfeiltasten (damit lässt sich fahren)

Am besten spielt man mit Handys als Controller (QR-Code scannen) oder mit einem Gamepad bzw. einer Tastatur am Beamer.

## Android-Handy
Die APK öffnen und installieren („Unbekannte Apps installieren“ für Browser/Dateimanager erlauben). Beim ersten QR-Scan fragt die App nach der Kamera.

## Windows
`ObstacleRacer.exe` irgendwohin legen (Desktop, USB-Stick, `C:\Spiele`) und starten. Die Datei allein reicht, es wird nichts installiert.
- **Bluetooth-Lenkrad** ab Version 2.0 der exe: Rennen-Menü → *🎮 Controller verbinden* → *Bluetooth-Lenkrad suchen*. Ältere exe einfach ersetzen; die Daten bleiben. Ab 2.1 fordert die App unter Windows 11 einen schnellen Bluetooth-Takt an (Lenkrad 100× statt 17× pro Sekunde).
- **Aufzeichnung** (zur Fehlersuche): Diagnosemodus einschalten (im Rennen-Menü 5× schnell auf „Rennen“ tippen), dann „Aufzeichnen“ einschalten. Beim Verlassen des Rennens landet eine Datei im Ordner `Aufzeichnungen` neben der exe. Mit **F8** oder **A+B am Lenkrad** setzt man eine Markierung („genau jetzt hakte es“).
- Strecken und Einstellungen liegen im Ordner `ObstacleRacer-Daten` neben der exe. Wer die exe samt diesem Ordner kopiert, nimmt alles mit. (Gab es schon eine ältere Installation, nutzt die App weiter deren Daten in `%LOCALAPPDATA%\ObstacleRacer`.)
- Die App läuft im Vollbild. **F11** schaltet zwischen Vollbild und Fenster um, **Alt+F4** beendet sie.
- Voraussetzung ist die WebView2-Laufzeit; auf Windows 10/11 ist sie normalerweise schon da.
- Beim ersten Start fragt Windows SmartScreen eventuell nach, weil die exe nicht signiert ist: *Weitere Informationen → Trotzdem ausführen*.

## iPhone/iPad
Nur mit einem Mac und Xcode:
1. `brew install xcodegen` installieren.
2. Im Ordner `apps/ios` `xcodegen` ausführen und `ObstacleRacer.xcodeproj` öffnen.
3. Unter *Signing & Capabilities* das eigene Team wählen (eine kostenlose Apple-ID reicht).
4. iPhone anschließen und auf *Run* klicken.

Mit einer kostenlosen Apple-ID läuft die App 7 Tage, danach muss man sie erneut aufspielen. Dauerhaft geht es mit einem Apple-Developer-Konto (99 €/Jahr) oder über TestFlight.

## Samsung Smart TV (Tizen)
Samsung erlaubt eigene Apps nur im Entwicklermodus und nur mit einem Samsung-Zertifikat, das an deinen Fernseher gebunden ist. Das Signieren muss deshalb bei dir passieren; einmal eingerichtet, ist es schnell erledigt.

**Voraussetzung:** Fernseher ab Modelljahr 2019 (Tizen 5.0 oder neuer, Browser-Kern Chromium 63+). Auf dem Computer mit Chromium 63 und 76 getestet, auf einem echten Fernseher noch nicht.

1. **Entwicklermodus am Fernseher:** *Apps* öffnen, auf der Fernbedienung nacheinander **1 2 3 4 5** drücken, *Developer mode* auf **On** stellen, die IP-Adresse deines PCs eintragen, Fernseher aus- und wieder einschalten.
2. **Tizen Studio am PC** installieren (kostenlos, developer.samsung.com → Tizen Studio). Im *Package Manager* unter *Extension SDK* die **Samsung TV Extensions** installieren.
3. **Fernseher verbinden:** *Device Manager* → *Remote Device Manager* → Fernseher per IP hinzufügen und verbinden (oder in der Konsole `sdb connect <IP-des-Fernsehers>`).
4. **Zertifikat:** *Tools → Certificate Manager* → neues Profil → **Samsung** → *TV* → mit Samsung-Konto anmelden. Der verbundene Fernseher (seine DUID) wird dabei automatisch eingetragen. Den Profilnamen merken.
5. **Signieren und installieren** (Tizen-Studio-Konsole, im Ordner `apps/samsung-tv/dist`):
   ```
   tizen package -t wgt -s <Profilname> -- ObstacleRacer-SamsungTV-unsigniert.wgt
   tizen install -n ObstacleRacer-SamsungTV-unsigniert.wgt -t <Gerätename aus "sdb devices">
   ```
   Alternativ mit Bash: `TIZEN_PROFILE=<Profilname> ./build.sh`, dann `tizen install -n dist/ObstacleRacer.wgt -t <Gerät>`.
6. ObstacleRacer erscheint unter *Apps*.

Die Hülle lädt bei Netz immer die neueste Version von GitHub Pages und merkt sie sich für offline. Ohne Netz startet sie mit dem gemerkten oder mitgelieferten Stand. Strecke und Einstellungen bleiben dabei immer erhalten. Neu signieren und installieren musst du nur, wenn sich die Hülle selbst ändert; Samsung-Zertifikate laufen allerdings nach einiger Zeit ab, dann muss man einmal neu signieren.

## Was die Apps nicht können
- **Bluetooth-Lenkrad:** geht in der Android-App ab 3.0, in der Windows-App ab 2.0 und im PC-Browser (Chrome/Edge). Nicht in der iPhone-App und am Samsung-TV; deren Hüllen haben dafür (noch) keinen Baustein.
- **Gamepads:** müssen mit dem Gerät gekoppelt sein, auf dem das Rennen läuft, und werden erst genutzt, wenn man sie unter *🎮 Controller verbinden* auswählt.
- **Mehrspieler ohne Internet:** Die Verbindungsvermittlung läuft über den öffentlichen PeerJS-Server.
- **Samsung:** Ob Mehrspieler (WebRTC) und Sound auf dem Fernseher laufen, ist ungetestet; Tizen unterstützt WebRTC nicht auf allen Modellen. Am sichersten ist der Samsung-TV als Anzeige mit Gamepad oder Tastatur.

## Für Entwickler
Wie Updates funktionieren, was nach Web-Änderungen zu tun ist (`python3 tools/make_manifest.py`) und wie gebaut wird, steht in der Haupt-README im Abschnitt „App-Hüllen“. Tests:
- `android-common/test/run-tests.sh` (Updater auf der JVM)
- `dotnet run --project windows/tests` (C#-Updater)
