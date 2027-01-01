#!/bin/sh
# Baut die Windows-Hülle (geht unter Linux, macOS und Windows mit .NET-SDK 8) als EINE Datei: dist/ObstacleRacer.exe
set -e
cd "$(dirname "$0")"
rm -rf build/publish
dotnet publish -c Release -o build/publish -nologo -v q
mkdir -p dist
rm -f dist/ObstacleRacer-Windows.zip dist/ObstacleRacer.exe
cp build/publish/ObstacleRacer.exe dist/ObstacleRacer.exe   # alles Nötige ist eingebettet
ls -l dist/ObstacleRacer.exe
