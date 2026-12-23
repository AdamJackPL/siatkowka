#!/bin/sh
# Buduje podpisany pakiet AAB do Google Play z aktualnej gry: ../index.html -> www -> android
set -e
cd "$(dirname "$0")"
python3 build-www.py
npx cap sync android
cd android
[ -f local.properties ] || echo "sdk.dir=${ANDROID_HOME:-/opt/android-sdk}" > local.properties
./gradlew bundleRelease --no-daemon -q
cp app/build/outputs/bundle/release/app-release.aab ../../SpikeSix.aab
echo "AAB: $(cd ../..; pwd)/SpikeSix.aab"
