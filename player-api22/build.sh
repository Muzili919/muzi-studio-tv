#!/bin/sh
# Build an unsigned, zipaligned FongMi 4.0.7 player for Android 5.1 / armeabi-v7a.
# Does not use MUZI_KEYSTORE or signing.env. Sign the APK on the release machine.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")" && pwd)
COMMIT=6f0d2b5a08e0f324502d480e3b0f83232b9c3947
WORK=${1:-/tmp/muzi-fongmi-4.0.7-api22}
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
if [ -z "$SDK" ]; then
  echo "Set ANDROID_HOME to an SDK with platforms;android-36, build-tools;35.0.0 and ndk;26.1.10909125" >&2
  exit 1
fi
if [ ! -d "$WORK/.git" ]; then
  git clone --filter=blob:none --no-checkout https://github.com/FongMi/TV.git "$WORK"
fi
git -C "$WORK" fetch --depth 1 origin "$COMMIT"
git -C "$WORK" checkout --detach FETCH_HEAD
git -C "$WORK" apply --check "$ROOT/fongmi-4.0.7-api22.patch"
git -C "$WORK" apply "$ROOT/fongmi-4.0.7-api22.patch"
printf 'sdk.dir=%s\n' "$SDK" > "$WORK/local.properties"
(cd "$WORK" && chmod +x gradlew && ./gradlew :app:assembleLeanbackArmeabi_v7aRelease)
APK="$WORK/app/build/outputs/apk/leanbackArmeabi_v7a/release/leanback-armeabi_v7a.apk"
OUT="$ROOT/out"
mkdir -p "$OUT"
cp "$APK" "$OUT/muzi-player-4.0.7-muzi-api22-armeabi-v7a-unsigned.apk"
AAPT=$(find "$SDK/build-tools" -name aapt | sort | tail -1)
echo "---- badging ----"
"$AAPT" dump badging "$OUT/muzi-player-4.0.7-muzi-api22-armeabi-v7a-unsigned.apk" | awk '/^package:|sdkVersion|native-code|application-label:/'
echo "---- sha256 ----"
sha256sum "$OUT/muzi-player-4.0.7-muzi-api22-armeabi-v7a-unsigned.apk"
echo "Unsigned and zipaligned. Sign it with the existing release key before installing."
