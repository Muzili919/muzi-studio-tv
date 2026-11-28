# Android 5.1 木子影界

未签名、已对齐的 `com.fongmi.android.tv`。首页是木子片库，不是上游 FongMi 推荐页。不要把它写进线上 `version.json` 的 `fongmi` 或 `fongmiModern`，也不要拿它覆盖 Android 6 / 7+ 已经安装的更新播放器。

```bash
export ANDROID_HOME=/path/to/sdk   # platforms;android-36, build-tools;35.0.0, ndk;26.1.10909125
player-api22/build.sh
# player-api22/out/muzi-player-4.0.7-muzi-api22-armeabi-v7a-unsigned.apk
```

脚本检出 FongMi/TV `6f0d2b5a08e0f324502d480e3b0f83232b9c3947`，应用 `fongmi-4.0.7-api22.patch`，然后执行 `:app:assembleLeanbackArmeabi_v7aRelease`。不读取签名钥匙。

核对过的产物：versionName `4.0.7-muzi-api22`，versionCode 407，minSdk 21，native-code `armeabi-v7a`，应用名「木子影界」，SHA256 `450201207dbfdff61f85c6fc38a715c370b958ec5f1fa7c70f7698b97a7defad`。

登记位置是 `deploy/www/version.json` 的 `android51.fongmi`，`published` 为 false，`maxSdk` 为 22。和 4.0.7-muzi.17 对齐及仍缺的部分见 `docs/releases/1.2.8.md`。
