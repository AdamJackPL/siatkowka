#!/bin/sh
# Buduje APK TESTOWE (pakiet com.spikesix.volleyball.test, nazwa „Spike Six TEST”) – instaluje się obok wersji z Google Play.
# Zakupy Premium nie działają w tej wersji (Google Play zna tylko pakiet sklepowy). Nie wgrywać do Google Play.
set -e
cd "$(dirname "$0")"
python3 build-www.py
npx cap sync android
cd android
[ -f local.properties ] || echo "sdk.dir=${ANDROID_HOME:-/opt/android-sdk}" > local.properties
./gradlew assembleRelease -Ptest --no-daemon -q
cp app/build/outputs/apk/release/app-release.apk ../../SpikeSix-TEST.apk
echo "APK: $(cd ../..; pwd)/SpikeSix-TEST.apk"
