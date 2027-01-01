#!/usr/bin/env bash
# Offline native Android APK build. Point to the installed Android SDK and R8 / apksigner.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
: "${ANDROID_JAR:?Set ANDROID_JAR to an Android API 35 platform android.jar}"
: "${AAPT2:?Set AAPT2 to Android SDK build-tools aapt2}"
: "${R8_JAR:?Set R8_JAR to the D8/R8 jar}"
: "${APKSIGNER_JAR:?Set APKSIGNER_JAR to Android SDK apksigner.jar}"
OUT="${OUT_DIR:-$ROOT/build}"
KEY="${DEBUG_KEYSTORE:-$HOME/.android/ironrift-native-debug.keystore}"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/tests" "$(dirname "$KEY")"
rm -f "$OUT/IronRift-v0.2.0-Native.apk" "$OUT/unsigned.apk" "$OUT/res.apk" "$OUT/res.zip" "$OUT/classes.jar"
find "$OUT/classes" "$OUT/dex" "$OUT/tests" -type f -delete
# Use the JDK compiler module so this also works with a JDK lacking a javac executable.
java --module jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$OUT/classes" $(find "$ROOT/src" -name '*.java')
java --module jdk.compiler/com.sun.tools.javac.Main -d "$OUT/tests" "$ROOT/src/com/ironrift/nativegame/GameCore.java" "$ROOT/src/com/ironrift/nativegame/ControlLayout.java" "$ROOT/tests/CoreTests.java"
java -cp "$OUT/tests" com.ironrift.nativegame.CoreTests | tee "$OUT/CORE-TESTS.txt"
(cd "$OUT/classes" && zip -q -r "$OUT/classes.jar" .)
java -cp "$R8_JAR" com.android.tools.r8.D8 --min-api 23 --lib "$ANDROID_JAR" --output "$OUT/dex" "$OUT/classes.jar"
"$AAPT2" compile --dir "$ROOT/res" -o "$OUT/res.zip"
"$AAPT2" link -I "$ANDROID_JAR" --manifest "$ROOT/AndroidManifest.xml" --min-sdk-version 23 --target-sdk-version 35 -A "$ROOT/assets" -0 wav -o "$OUT/res.apk" "$OUT/res.zip"
cp "$OUT/res.apk" "$OUT/unsigned.apk"
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes*.dex)
if [ ! -f "$KEY" ]; then
  keytool -genkeypair -keystore "$KEY" -storepass android -keypass android -alias androiddebugkey -dname "CN=Iron Rift Development, O=Iron Rift, C=IN" -keyalg RSA -keysize 2048 -validity 10000 -noprompt
fi
# Development signing only. Never publish the signing key.
java -jar "$APKSIGNER_JAR" sign --ks "$KEY" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true --out "$OUT/IronRift-v0.2.0-Native.apk" "$OUT/unsigned.apk"
java -jar "$APKSIGNER_JAR" verify --verbose --print-certs "$OUT/IronRift-v0.2.0-Native.apk" | tee "$OUT/APK-VERIFICATION.txt"
"$AAPT2" dump badging "$OUT/IronRift-v0.2.0-Native.apk" | tee "$OUT/APK-BADGING.txt"
"$AAPT2" dump permissions "$OUT/IronRift-v0.2.0-Native.apk" | tee "$OUT/APK-PERMISSIONS.txt"
(cd "$OUT" && sha256sum IronRift-v0.2.0-Native.apk > IronRift-v0.2.0-Native.apk.sha256)
echo "APK created: $OUT/IronRift-v0.2.0-Native.apk"
