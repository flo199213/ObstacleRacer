#!/usr/bin/env bash
# Baut die Samsung-TV-Hülle (Tizen-Web-App, .wgt).
#   ./build.sh                 → build/ (Projektordner) und dist/ObstacleRacer-SamsungTV-unsigniert.wgt
#   TIZEN_PROFILE=meinprofil ./build.sh → zusätzlich signiert mit der Tizen-Studio-CLI: dist/ObstacleRacer.wgt
# Ein Fernseher installiert nur signierte Pakete (Samsung-Zertifikat aus Tizen Studio, siehe apps/README.md).
set -euo pipefail
cd "$(dirname "$0")"
rm -rf build dist && mkdir -p build dist
cp config.xml index.html loader.js icon.png build/
python3 ../windows/copy_web.py build/web
( cd build && rm -f ../dist/ObstacleRacer-SamsungTV-unsigniert.wgt && zip -qr -X ../dist/ObstacleRacer-SamsungTV-unsigniert.wgt . )
echo "✓ build/ und dist/ObstacleRacer-SamsungTV-unsigniert.wgt"
if [ -n "${TIZEN_PROFILE:-}" ]; then
  command -v tizen >/dev/null || { echo "tizen-CLI (Tizen Studio) nicht gefunden"; exit 1; }
  tizen package -t wgt -s "$TIZEN_PROFILE" -- "$PWD/build"
  mv build/*.wgt dist/ObstacleRacer.wgt && echo "✓ signiert: dist/ObstacleRacer.wgt"
fi
