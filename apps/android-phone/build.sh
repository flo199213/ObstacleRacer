#!/bin/sh
# Baut dist/*.apk ohne Android Studio (Details: ../android-common/build-apk.sh)
exec "$(dirname "$0")/../android-common/build-apk.sh" "$(dirname "$0")"
