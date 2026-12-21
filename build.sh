#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${KEYSTORE:?Set KEYSTORE to a private signing keystore path}"
: "${KS_PASS:?Set KS_PASS to the store and key password}"
BT="${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}"
JAR="${JAR:-${ANDROID_HOME:-}/platforms/android-35/android.jar}"
mkdir -p build
out=$(mktemp -d "$PWD/build/work.XXXXXXXX")
"$BT/aapt2" compile --dir res -o "$out/res.zip"
"$BT/aapt2" link -I "$JAR" --manifest AndroidManifest.xml -o "$out/base.apk" "$out/res.zip"
mkdir "$out/classes"
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" -d "$out/classes" src/*.java
jar cf "$out/classes.jar" -C "$out/classes" .
"$BT/d8" --min-api 29 --lib "$JAR" --output "$out" "$out/classes.jar"
(cd "$out" && zip -q base.apk classes.dex)
"$BT/zipalign" -f 4 "$out/base.apk" "$out/aligned.apk"
apk=build/SEU-WLAN.apk
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$apk" "$out/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$apk"
"$BT/zipalign" -c 4 "$apk"
"$BT/aapt2" dump badging "$apk"
(cd build && sha256sum SEU-WLAN.apk > SHA256SUMS.txt)
