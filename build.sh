#!/usr/bin/env bash
# Builds Snake.apk without Gradle. Needs JDK 17+, Android SDK platform 34 and build-tools 34.0.0.
set -euo pipefail
SDK="${ANDROID_HOME:-$HOME/android}"
B="$SDK/build-tools/34.0.0"; J="$SDK/platforms/android-34/android.jar"
rm -rf build && mkdir -p build/res build/classes build/dex
"$B/aapt2" compile --dir res -o build/res/res.zip
"$B/aapt2" link -o build/base.apk -I "$J" --manifest AndroidManifest.xml --java build/gen build/res/res.zip --auto-add-overlay
javac -source 8 -target 8 -bootclasspath "$J" -classpath "$J" -d build/classes $(find src build/gen -name '*.java')
"$B/d8" --min-api 21 --lib "$J" --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk && (cd build/dex && zip -q ../unsigned.apk classes.dex)
"$B/zipalign" -f 4 build/unsigned.apk build/aligned.apk
KS="${KEYSTORE:-debug.jks}"
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass android -keypass android -alias snake -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Snake"
"$B/apksigner" sign --ks "$KS" --ks-pass pass:"${KS_PASS:-android}" --out Snake.apk build/aligned.apk
echo "Built Snake.apk"
