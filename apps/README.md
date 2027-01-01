# ObstacleRacer als App

Jede App ist eine leere Hülle, die ObstacleRacer im Vollbild ausführt. Sie wird **einmal** installiert; Änderungen an der Web-App kommen beim Start automatisch (nur die geänderten Dateien, von GitHub Pages). Ohne Netz startet sie mit dem zuletzt geladenen Stand.

| Gerät | Datei | Bauen |
|---|---|---|
| Android TV (z. B. XGIMI Halo) | `android-tv/dist/ObstacleRacer-AndroidTV.apk` | `android-tv/build.sh` oder Android Studio |
| Android-Handy/-Tablet | `android-phone/dist/ObstacleRacer-Android.apk` | `android-phone/build.sh` oder Android Studio |
| Windows 10/11 | `windows/dist/ObstacleRacer-Windows.zip` | `windows/build.sh` (.NET-SDK 8) |
| iPhone/iPad | – (muss auf einem Mac gebaut werden) | `ios/`: `brew install xcodegen && xcodegen`, dann in Xcode |

## Android TV (XGIMI Halo)
1. Am Beamer: *Einstellungen → Gerätepräferenzen → Sicherheit & Einschränkungen → Unbekannte Quellen* für die App erlauben, mit der du installierst (z. B. „Downloader“ oder einen Dateimanager).
2. APK auf den Beamer bringen, zum Beispiel auf eine der folgenden Arten:
   - **Downloader-App** (aus dem Play Store) mit dieser Adresse:
     `https://github.com/flo199213/ObstacleRacer/raw/main/apps/android-tv/dist/ObstacleRacer-AndroidTV.apk`
   - **USB-Stick** und Dateimanager.
   - Vom PC mit `adb install ObstacleRacer-AndroidTV.apk` (Netzwerk-Debugging in den Entwickleroptionen einschalten).
3. ObstacleRacer erscheint in der App-Leiste (mit Banner).

**Bedienung mit der Fernbedienung**
- **Steuerkreuz:** Zeiger bewegen (gedrückt halten = schneller)
- **Scrollen:** Zeiger an den oberen oder unteren Rand einer Liste (z. B. das Rennen-Menü) schieben und weiterdrücken. Die Liste läuft dann, der Zeiger bleibt stehen, bis das Ende erreicht ist; gelbe Winkel zeigen die Richtung.
- **Kanal +/− bzw. Seite auf/ab** (falls die Fernbedienung sie hat): Liste unter dem Zeiger seitenweise blättern
- **OK:** tippen
- **OK gedrückt halten:** langes Drücken (Menü öffnen)
- **OK zweimal schnell:** Greifen. Der Zeiger bekommt einen roten Punkt, das Steuerkreuz zieht (Hindernisse und Streckenteile verschieben). Das nächste OK lässt los. Beim Greifen öffnet sich kein Menü.
- **Zurück:** Menü schließen, zweimal schnell = App beenden
- **Menü-Taste:** Zeiger aus. Dann ist das Steuerkreuz wie die Pfeiltasten (damit lässt sich fahren)

Am besten spielt man mit Handys als Controller (QR-Code scannen) oder mit einem Gamepad bzw. einer Tastatur am Beamer.

## Android-Handy
Die APK öffnen und installieren („Unbekannte Apps installieren“ für Browser/Dateimanager erlauben). Beim ersten QR-Scan fragt die App nach der Kamera.

## Windows
ZIP entpacken (z. B. nach `C:\Spiele\ObstacleRacer`) und `ObstacleRacer.exe` starten.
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

## Was die Apps nicht können
- **Bluetooth-Lenkrad:** Web Bluetooth gibt es in App-WebViews nicht. Das Lenkrad geht weiter in Chrome/Edge am PC.
- **Mehrspieler ohne Internet:** Die Verbindungsvermittlung läuft über den öffentlichen PeerJS-Server.

## Für Entwickler
Wie Updates funktionieren, was nach Web-Änderungen zu tun ist (`python3 tools/make_manifest.py`) und wie gebaut wird, steht in der Haupt-README im Abschnitt „App-Hüllen“. Tests:
- `android-common/test/run-tests.sh` (Updater auf der JVM)
- `dotnet run --project windows/tests` (C#-Updater)
