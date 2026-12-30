#!/usr/bin/env bash
# Requires JDK 17, Android SDK platform 35/build-tools 35.0.0, zip and the release key.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
: "${ANDROID_HOME:?Set ANDROID_HOME}" "${MYAPK_KEYSTORE:?Set private PKCS12 keystore path}" "${MYAPK_SIGN_PASS:?Set keystore password in environment}"
export MYAPK_SIGN_PASS
B="$ANDROID_HOME/build-tools/35.0.0"
A="$ANDROID_HOME/platforms/android-35/android.jar"
OUT="${1:-$ROOT/My-apk-1.0.apk}"
W="$(mktemp -d)"
trap 'rm -rf "$W"' EXIT
mkdir "$W/gen" "$W/classes" "$W/dex"
"$B/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$W/resources.zip"
sed 's/<manifest /<manifest package="com.example.myapk" /' "$ROOT/app/src/main/AndroidManifest.xml" > "$W/AndroidManifest.xml"
"$B/aapt2" link -I "$A" --manifest "$W/AndroidManifest.xml" --java "$W/gen" --version-code 2 --version-name 1.0 --min-sdk-version 24 --target-sdk-version 35 -o "$W/base.apk" "$W/resources.zip"
mapfile -d '' JAVA < <(find "$ROOT/app/src/main/java" "$W/gen" -name '*.java' -print0)
javac -encoding UTF-8 -source 8 -target 8 -classpath "$A" -d "$W/classes" "${JAVA[@]}"
mapfile -d '' CLASSES < <(find "$W/classes" -name '*.class' -print0)
"$B/d8" --lib "$A" --min-api 24 --output "$W/dex" "${CLASSES[@]}"
cp "$W/base.apk" "$W/unsigned.apk"
zip -q -j "$W/unsigned.apk" "$W/dex/classes.dex"
"$B/zipalign" -f 4 "$W/unsigned.apk" "$W/aligned.apk"
"$B/apksigner" sign --ks "$MYAPK_KEYSTORE" --ks-key-alias myapk --ks-pass env:MYAPK_SIGN_PASS --key-pass env:MYAPK_SIGN_PASS --out "$OUT" "$W/aligned.apk"
"$B/apksigner" verify --verbose --print-certs "$OUT"
"$B/aapt2" dump permissions "$OUT"
sha256sum "$OUT"
