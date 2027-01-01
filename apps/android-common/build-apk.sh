#!/usr/bin/env bash
# Baut eine Android-Hülle OHNE Android Studio/Gradle – nur JDK 17+, curl, unzip, zip, python3.
#   apps/android-common/build-apk.sh apps/android-tv
#   apps/android-common/build-apk.sh apps/android-phone
# Die Android-Werkzeuge (build-tools, platform) werden einmalig offiziell von dl.google.com geladen
# (oder aus $ANDROID_HOME genommen, falls dort vorhanden).
# Ergebnis: <app>/dist/<apkName>.apk, signiert mit dem Schlüssel aus $OR_KEYSTORE
# (Standard: ~/.obstacleracer/release.jks – wird beim ersten Bau erzeugt; gut aufheben!).
set -euo pipefail

APP=$(cd "$1" && pwd)
HERE=$(cd "$(dirname "$0")" && pwd)
ROOT=$(cd "$HERE/../.." && pwd)
prop() { grep -E "^$1=" "$APP/app.properties" | head -1 | cut -d= -f2- | tr -d '\r'; }
APPID=$(prop applicationId); VCODE=$(prop versionCode); VNAME=$(prop versionName)
MINSDK=$(prop minSdk); TARGET=$(prop targetSdk); COMPILE=$(prop compileSdk); NAME=$(prop apkName)
BT_VER=${BT_VER:-36.0.0}
BT_ZIP=${BT_ZIP:-build-tools_r36_linux.zip}

# ---------- Werkzeuge ----------
CACHE=${OR_SDK_CACHE:-$HOME/.cache/obstacleracer-android}
mkdir -p "$CACHE"
if [ -n "${ANDROID_HOME:-}" ] && [ -x "$ANDROID_HOME/build-tools/$BT_VER/aapt2" ] && [ -f "$ANDROID_HOME/platforms/android-$COMPILE/android.jar" ]; then
  BT="$ANDROID_HOME/build-tools/$BT_VER"; AJAR="$ANDROID_HOME/platforms/android-$COMPILE/android.jar"
else
  BT="$CACHE/build-tools-$BT_VER"; AJAR="$CACHE/android-$COMPILE.jar"
  if [ ! -x "$BT/aapt2" ]; then
    echo "» lade Android build-tools $BT_VER …"
    rm -rf "$CACHE/bt.tmp"; mkdir -p "$CACHE/bt.tmp"
    curl -fL --retry 3 -o "$CACHE/bt.zip" "https://dl.google.com/android/repository/$BT_ZIP"
    unzip -q "$CACHE/bt.zip" -d "$CACHE/bt.tmp"; rm "$CACHE/bt.zip"
    rm -rf "$BT"; mv "$CACHE/bt.tmp/"* "$BT"; rm -rf "$CACHE/bt.tmp"
  fi
  if [ ! -f "$AJAR" ]; then
    echo "» lade Android-Plattform $COMPILE …"
    rm -rf "$CACHE/pf.tmp"; mkdir -p "$CACHE/pf.tmp"
    curl -fL --retry 3 -o "$CACHE/pf.zip" "https://dl.google.com/android/repository/${PLATFORM_ZIP:-platform-34-ext7_r03.zip}"
    unzip -q "$CACHE/pf.zip" '*/android.jar' -d "$CACHE/pf.tmp"; rm "$CACHE/pf.zip"
    mv "$(find "$CACHE/pf.tmp" -name android.jar | head -1)" "$AJAR"; rm -rf "$CACHE/pf.tmp"
  fi
fi
AAPT2="$BT/aapt2"
D8="java -cp $BT/lib/d8.jar com.android.tools.r8.D8"
APKSIGNER="java -jar $BT/lib/apksigner.jar"
ZIPALIGN="$BT/zipalign"

# ---------- Schlüssel ----------
KS=${OR_KEYSTORE:-$HOME/.obstacleracer/release.jks}
KSPASS=${OR_KEYSTORE_PASS:-obstacleracer}
if [ ! -f "$KS" ]; then
  echo "» erzeuge Signaturschlüssel $KS (aufheben – spätere Neubauten brauchen denselben, sonst erst deinstallieren)"
  mkdir -p "$(dirname "$KS")"
  keytool -genkeypair -keystore "$KS" -storepass "$KSPASS" -keypass "$KSPASS" -alias obstacleracer \
    -keyalg RSA -keysize 3072 -validity 20000 -dname "CN=ObstacleRacer" >/dev/null 2>&1
fi

# ---------- bauen ----------
OUT="$APP/build/manual"
rm -rf "$OUT"; mkdir -p "$OUT/assets/web" "$OUT/classes" "$OUT/dex" "$APP/dist"

echo "» Web-Dateien einpacken (Stand aus manifest.json)"
python3 "$ROOT/tools/make_manifest.py" --check
python3 - "$ROOT" "$OUT/assets/web" <<'EOF'
import json, os, shutil, sys
root, dst = sys.argv[1], sys.argv[2]
m = json.load(open(os.path.join(root, 'manifest.json'), encoding='utf-8'))
for f in m['files']:
    os.makedirs(os.path.dirname(os.path.join(dst, f['path'])), exist_ok=True)
    shutil.copyfile(os.path.join(root, f['path']), os.path.join(dst, f['path']))
shutil.copyfile(os.path.join(root, 'manifest.json'), os.path.join(dst, 'manifest.json'))
print('   Web-Version', m['version'], '-', len(m['files']), 'Dateien')
EOF

echo "» Ressourcen (aapt2)"
sed "s#<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">#<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"$APPID\">#" \
  "$APP/AndroidManifest.xml" > "$OUT/AndroidManifest.xml"
"$AAPT2" compile --dir "$APP/res" -o "$OUT/res.zip"
"$AAPT2" link -o "$OUT/base.apk" -I "$AJAR" --manifest "$OUT/AndroidManifest.xml" -A "$OUT/assets" \
  --min-sdk-version "$MINSDK" --target-sdk-version "$TARGET" --version-code "$VCODE" --version-name "$VNAME" \
  -0 woff2 -0 png "$OUT/res.zip"

echo "» Java übersetzen"
find "$APP/src" "$HERE/src" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 --release 11 -classpath "$AJAR" -nowarn -Xlint:-options -d "$OUT/classes" @"$OUT/sources.txt"

echo "» Dex (d8)"
$D8 --release --min-api "$MINSDK" --lib "$AJAR" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

echo "» APK packen und signieren"
cp "$OUT/base.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q -X "$OUT/unsigned.apk" classes*.dex)
"$ZIPALIGN" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
$APKSIGNER sign --ks "$KS" --ks-pass "pass:$KSPASS" --key-pass "pass:$KSPASS" --ks-key-alias obstacleracer \
  --out "$APP/dist/$NAME.apk" "$OUT/aligned.apk"
$APKSIGNER verify "$APP/dist/$NAME.apk"
rm -f "$APP/dist/$NAME.apk.idsig"
ls -l "$APP/dist/$NAME.apk"
echo "✓ fertig: $APP/dist/$NAME.apk"
