# Android 5.1 木子影界

未签名、已对齐的 `com.fongmi.android.tv`，给 Android 5.1 / armeabi-v7a 用。不要把它写进线上 `version.json` 的 `fongmi` 字段，也不要拿它覆盖 Android 6 或 Android 7 及以上已经安装的更新播放器。

```bash
export ANDROID_HOME=/path/to/sdk   # platforms;android-36, build-tools;35.0.0, ndk;26.1.10909125
player-api22/build.sh
# player-api22/out/muzi-player-4.0.7-api22-armeabi-v7a-unsigned.apk
```

脚本检出 FongMi/TV `6f0d2b5a08e0f324502d480e3b0f83232b9c3947`，应用 `fongmi-4.0.7-api22.patch`，然后执行 `:app:assembleLeanbackArmeabi_v7aRelease`。不读取签名钥匙。

核对过的产物：versionName `4.0.7-api22`，versionCode 407，minSdk 21，native-code `armeabi-v7a`，应用名「木子影界」，SHA256 `365c3c31e8439a1c9a305a4c271763c604d47d0640c34be93159115eccbe369b`。

登记位置是 `deploy/www/version.json` 的 `android51.fongmi`，`published` 为 false，`maxSdk` 为 22。
