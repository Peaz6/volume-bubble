#!/usr/bin/env bash
# Builds the APK with plain SDK tools (no Gradle needed).
# Needs: JDK 11+, Android SDK with build-tools and a platform installed.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
BT="$SDK/build-tools/${BUILD_TOOLS:-35.0.0}"
JAR="$SDK/platforms/android-${PLATFORM:-35}/android.jar"
OUT=build
KEYSTORE="${KEYSTORE:-debug.keystore}"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "> resources"
"$BT/aapt2" compile --dir res -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/unsigned.apk" -I "$JAR" \
    --manifest AndroidManifest.xml --java "$OUT/gen" "$OUT/res.zip"

echo "> java"
javac --release 11 -nowarn -classpath "$JAR" -d "$OUT/classes" \
    $(find src "$OUT/gen" -name '*.java')

echo "> dex"
"$BT/d8" --release --min-api 26 --lib "$JAR" --output "$OUT/dex" \
    $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q -u ../unsigned.apk classes.dex)

echo "> sign"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/zipalign" -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android \
    --out "$OUT/volume-bubble.apk" "$OUT/aligned.apk"

echo "done: $OUT/volume-bubble.apk"
