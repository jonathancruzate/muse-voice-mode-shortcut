#!/bin/bash
# Build Muse Voice Mode Shortcut APK from source.
# Toolchain: meta-muse-widget tools/sdk (build-tools 35.0.0, platform
# android-35), used READ-ONLY for compilation, + Temurin JDK 21.
# Framework-only app (no AndroidX): javac/d8/aapt2 raw flow, same as
# Muse for Android Auto. No emulator is touched by this build.
# v1.11.0: vendored official Shizuku 13.1.5 (dev.rikka.shizuku
# api/provider/aidl/shared) for the OPTIONAL boost tier, house
# pattern from Muse Device Assistance v1.57.0: AAR+POM in
# libs-src/, extracted classes.jar in libs/ (both local-only build
# inputs, like the keystore; provenance + SHA-256 in README).
# The androidx.annotation runtime dep in the Shizuku POMs is NOT
# vendored: annotations only, stripped/never executed, and the dex
# guard below fails the build if any androidx class is defined.
set -euo pipefail
cd "$(dirname "$0")"

SDK="${ANDROID_SDK_ROOT:-$HOME/workspace/meta-muse-widget/tools/sdk}"
export JAVA_HOME="$HOME/workspace/custom-skills/local-rea/tools/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"
KS="keystore/musevoice.keystore"
KS_PASS_FILE="keystore/keystore-password.txt"
VERSION_CODE=17
VERSION_NAME="1.11.1"

rm -rf build
mkdir -p build/gen build/classes build/dex keystore

if [ ! -f "$KS" ]; then
  PASS="$(openssl rand -base64 24 | tr -d '/+=' | head -c 24)"
  echo "$PASS" > "$KS_PASS_FILE"
  chmod 600 "$KS_PASS_FILE"
  keytool -genkeypair -keystore "$KS" -alias musevoice -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=Muse Voice Mode Shortcut, O=JonathanCruzate, C=US" 2>/dev/null
  echo "keystore created"
fi
PASS="$(cat "$KS_PASS_FILE")"

echo "== aapt2 compile =="
find res -type f | sort > build/res-files.txt
"$BT/aapt2" compile --dir res -o build/res.zip

echo "== aapt2 link =="
"$BT/aapt2" link -o build/unsigned.apk \
  -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 29 --target-sdk-version 35 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" \
  build/res.zip

echo "== vendored Shizuku jars =="
# Extract classes.jar from each vendored AAR if libs/ is missing
# (fresh checkout with libs-src/ restored); verify hashes when the
# jars are already present is left to the README record.
mkdir -p libs
for aar in libs-src/shizuku-*-13.1.5.aar; do
  base="$(basename "$aar" .aar)"
  if [ ! -f "libs/$base.jar" ]; then
    unzip -p "$aar" classes.jar > "libs/$base.jar"
    echo "extracted libs/$base.jar from $aar"
  fi
done
LIB_JARS="$(ls libs/shizuku-*-13.1.5.jar)"
LIB_CP="$(echo "$LIB_JARS" | tr '\n' ':' | sed 's/:$//')"
ls -la $LIB_JARS

echo "== javac =="
find src build/gen -name "*.java" > build/sources.txt
javac -source 11 -target 11 -cp "$ANDROID_JAR:$LIB_CP" -d build/classes @build/sources.txt

echo "== d8 =="
"$BT/d8" --release --min-api 29 --lib "$ANDROID_JAR" --output build/dex $(find build/classes -name "*.class") $LIB_JARS

echo "== guard: dex defines app + Shizuku classes, no androidx =="
"$BT/dexdump" -f build/dex/classes.dex > build/dexdump.txt
for extra in build/dex/classes2.dex build/dex/classes3.dex; do
  [ -f "$extra" ] && "$BT/dexdump" -f "$extra" >> build/dexdump.txt
done
for cls in "Lcom/jonathancruzate/metamusevoicemodeshortcut/MainActivity;" \
           "Lcom/jonathancruzate/metamusevoicemodeshortcut/SetupActivity;" \
           "Lcom/jonathancruzate/metamusevoicemodeshortcut/ShizukuBoost;" \
           "Lcom/jonathancruzate/metamusevoicemodeshortcut/BoostUserService;" \
           "Lcom/jonathancruzate/metamusevoicemodeshortcut/VoiceAccessibilityService;" \
           "Lrikka/shizuku/Shizuku;" \
           "Lrikka/shizuku/ShizukuProvider;"; do
  grep -q "Class descriptor.*$cls" build/dexdump.txt \
    || { echo "GUARD FAIL: $cls missing from dex" >&2; exit 1; }
done
if grep -q "Class descriptor  : 'Landroidx/" build/dexdump.txt; then
  echo "GUARD FAIL: androidx class defined in dex" >&2; exit 1
fi
echo "dex guards passed"

echo "== package dex =="
(cd build/dex && zip -q ../unsigned.apk *.dex)

echo "== zipalign + sign =="
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out "Muse-Voice-Mode-Shortcut-$VERSION_NAME.apk" build/aligned.apk
"$BT/apksigner" verify --print-certs "Muse-Voice-Mode-Shortcut-$VERSION_NAME.apk" | head -3
ls -la "Muse-Voice-Mode-Shortcut-$VERSION_NAME.apk"
