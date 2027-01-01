#!/bin/sh
# Baut die Windows-Hülle (geht unter Linux, macOS und Windows mit .NET-SDK 8) und packt dist/ObstacleRacer-Windows.zip
set -e
cd "$(dirname "$0")"
rm -rf build/publish
dotnet publish -c Release -o build/publish -nologo -v q
rm -f build/publish/Microsoft.Web.WebView2.Wpf.dll
mkdir -p dist
rm -f dist/ObstacleRacer-Windows.zip
(cd build/publish && zip -qr -X ../../dist/ObstacleRacer-Windows.zip .)
ls -l dist/ObstacleRacer-Windows.zip
