#!/usr/bin/env bash
# Builds auto-keystone.apk. Needs the Android SDK (build-tools 34, platform android-34) and a JDK 17.
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}"; BT="$SDK/build-tools/34.0.0"; JAR="$SDK/platforms/android-34/android.jar"
ext=""; [ -f "$BT/aapt2.exe" ] && ext=".exe"; bat=""; [ -f "$BT/d8.bat" ] && bat=".bat"
rm -rf out && mkdir -p out/classes out/dex
"$BT/aapt2$ext" compile --dir res -o out/res.zip
"$BT/aapt2$ext" link -I "$JAR" --manifest AndroidManifest.xml -o out/unsigned.apk out/res.zip
javac -source 8 -target 8 -bootclasspath "$JAR" -d out/classes $(find src -name '*.java') 2>&1 | grep -v "warning: \[options\]" || true
"$BT/d8$bat" --release --lib "$JAR" --min-api 21 --output out/dex $(find out/classes -name '*.class')
(cd out/dex && jar uf ../unsigned.apk classes.dex)
"$BT/zipalign$ext" -f 4 out/unsigned.apk out/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Auto Keystone" >/dev/null
"$BT/apksigner$bat" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android --out auto-keystone.apk out/aligned.apk
echo "built: $(pwd)/auto-keystone.apk"
