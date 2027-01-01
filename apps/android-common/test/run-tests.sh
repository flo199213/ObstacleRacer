#!/bin/sh
# JVM-Test des Updaters (braucht nur ein JDK 11+)
set -e
HERE=$(cd "$(dirname "$0")" && pwd)
OUT=$(mktemp -d)
javac -encoding UTF-8 -d "$OUT" "$HERE"/../src/io/github/flo199213/obstacleracer/shell/Json.java "$HERE"/../src/io/github/flo199213/obstacleracer/shell/WebUpdater.java "$HERE"/UpdaterTest.java
java -cp "$OUT" UpdaterTest
rm -rf "$OUT"
