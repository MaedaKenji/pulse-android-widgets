#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK_DIR="$HOME/Android/Sdk"
if [ -d "$HOME/Android/jdk-21/bin" ]; then
  export JAVA_HOME="$HOME/Android/jdk-21"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
BUILD_TOOLS="$SDK_DIR/build-tools/35.0.0"
ANDROID_JAR="$SDK_DIR/platforms/android-35/android.jar"

BUILD_DIR="$PROJECT_DIR/build"
GEN_DIR="$BUILD_DIR/gen"
OBJ_DIR="$BUILD_DIR/obj"
DEX_DIR="$BUILD_DIR/dex"
RES_DIR="$BUILD_DIR/res_compiled"

rm -rf "$BUILD_DIR"
mkdir -p "$GEN_DIR" "$OBJ_DIR" "$DEX_DIR" "$RES_DIR"

echo "==> Compiling resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/res" -o "$RES_DIR/res.zip"

echo "==> Linking resources and generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/unaligned.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$PROJECT_DIR/AndroidManifest.xml" \
  --java "$GEN_DIR" \
  --auto-add-overlay \
  "$RES_DIR/res.zip"

echo "==> Compiling Java sources..."
find "$PROJECT_DIR/src" "$GEN_DIR" -name "*.java" > "$BUILD_DIR/sources.txt"
javac --release 11 \
  -classpath "$ANDROID_JAR" \
  -d "$OBJ_DIR" \
  @"$BUILD_DIR/sources.txt"

echo "==> Converting bytecode to DEX with d8..."
find "$OBJ_DIR" -name "*.class" > "$BUILD_DIR/classes.txt"
"$BUILD_TOOLS/d8" \
  --min-api 29 \
  --lib "$ANDROID_JAR" \
  --output "$DEX_DIR" \
  $(cat "$BUILD_DIR/classes.txt")

echo "==> Packaging classes.dex into APK..."
cp "$DEX_DIR/classes.dex" "$BUILD_DIR/classes.dex"
(cd "$BUILD_DIR" && zip -q -u unaligned.apk classes.dex)

echo "==> Aligning APK..."
"$BUILD_TOOLS/zipalign" -f -p 4 "$BUILD_DIR/unaligned.apk" "$BUILD_DIR/aligned.apk"

KEYSTORE="$PROJECT_DIR/debug.keystore"
if [ ! -f "$KEYSTORE" ]; then
  echo "==> Generating debug keystore..."
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android \
    -keypass android \
    -alias androiddebugkey \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=PulseWidget,O=Local,C=ID" >/dev/null 2>&1
fi

echo "==> Signing APK..."
"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-key-alias androiddebugkey \
  --ks-pass pass:android \
  --key-pass pass:android \
  --out "$BUILD_DIR/pulse-music-widget.apk" \
  "$BUILD_DIR/aligned.apk"

echo "==> Built: $BUILD_DIR/pulse-music-widget.apk ($(du -h "$BUILD_DIR/pulse-music-widget.apk" | cut -f1))"
