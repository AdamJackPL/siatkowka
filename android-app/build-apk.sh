#!/bin/sh
# Buduje podpisane APK (wersja wydania) z aktualnej gry: ../index.html -> www -> android
set -e
cd "$(dirname "$0")"
python3 build-www.py
npx cap sync android
cd android
[ -f local.properties ] || echo "sdk.dir=${ANDROID_HOME:-/opt/android-sdk}" > local.properties
./gradlew assembleRelease --no-daemon -q
cp app/build/outputs/apk/release/app-release.apk ../../Siatkowka-6na6.apk
echo "APK: $(cd ../..; pwd)/Siatkowka-6na6.apk"
