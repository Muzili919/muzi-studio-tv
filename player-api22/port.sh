#!/bin/bash
# Retarget official FongMi-4.0.7-muzi.17 into an unsigned API 22 armeabi-v7a APK.
# Does not sign and does not read a keystore.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OFFICIAL="${1:?path to FongMi-4.0.7-muzi.17.apk}"
APKTOOL_JAR="${APKTOOL_JAR:-/tmp/apktool.jar}"
SDK="${ANDROID_HOME:-$HOME/android-sdk}"
ZIPALIGN="$SDK/build-tools/35.0.0/zipalign"
EXPECT=7f45652bf2fc4152941ab96957038e53a4dc42f3866878a8a682684a4ac4741c
ACTUAL="$(sha256sum "$OFFICIAL" | awk '{print $1}')"
if [ "$ACTUAL" != "$EXPECT" ]; then
  echo "official apk sha256 mismatch" >&2
  exit 1
fi
if [ ! -f "$APKTOOL_JAR" ]; then
  curl -fsSL -o "$APKTOOL_JAR" https://github.com/iBotPeaches/Apktool/releases/download/v3.0.3/apktool_3.0.3.jar
fi
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
"$ROOT/android/gradlew" -p "$ROOT/player-api22/port" -q compileJava
CP="$(find "$HOME/.gradle/caches/modules-2/files-2.1/org.smali/dexlib2/2.5.2" -name 'dexlib2-2.5.2.jar' | head -1)"
GUAVA="$(find "$HOME/.gradle/caches/modules-2/files-2.1/com.google.guava/guava/33.3.1-jre" -name 'guava-33.3.1-jre.jar' | head -1)"
FA="$(find "$HOME/.gradle/caches/modules-2/files-2.1/com.google.guava/failureaccess" -name 'failureaccess-*.jar' | head -1)"
java -Xmx3g -cp "$ROOT/player-api22/port/build/classes/java/main:$CP:$GUAVA:$FA" Patch "$OFFICIAL" "$WORK/dex"
java -jar "$APKTOOL_JAR" d -s -f -o "$WORK/apk" "$OFFICIAL" >/dev/null
cp -f "$WORK/dex"/classes*.dex "$WORK/apk/"
python3 - "$WORK/apk/apktool.yml" <<'PY'
import pathlib, sys
p = pathlib.Path(sys.argv[1])
t = p.read_text()
t = t.replace("minSdkVersion: 23", "minSdkVersion: 22", 1)
t = t.replace("versionCode: 429", "versionCode: 421", 1)
t = t.replace("versionName: 4.0.7-muzi.17", "versionName: 4.0.7-muzi.17-api22", 1)
p.write_text(t)
PY
java -jar "$APKTOOL_JAR" b -o "$WORK/unaligned.apk" "$WORK/apk" >/dev/null
mkdir -p "$ROOT/player-api22/out"
OUT="$ROOT/player-api22/out/Muzi-Player-4.0.7-muzi.17-api22-unsigned.apk"
"$ZIPALIGN" -p -f 4 "$WORK/unaligned.apk" "$OUT"
"$ZIPALIGN" -c -p 4 "$OUT"
sha256sum "$OUT"
