# Android 5.1 木子影界

未签名、已对齐的 `com.fongmi.android.tv`。它从官方 `4.0.7-muzi.17` 改出，保留原片库首页、直播入口和空订阅补源。不要把它写进线上 `version.json` 的 `fongmi` 或 `fongmiModern`。

桌面仍是两个入口：木子影界（点播）和直播电视。两边打开同一个播放器，用 `muzi_entry=vod` 或 `live` 区分。

```bash
player-api22/port.sh /path/to/FongMi-4.0.7-muzi.17.apk
# player-api22/out/Muzi-Player-4.0.7-muzi.17-api22-unsigned.apk
```

脚本先核对官方包 SHA256 `7f45652bf2fc4152941ab96957038e53a4dc42f3866878a8a682684a4ac4741c`，再把 API 22 不存在的 Java 8 类型名改到额外 dex 里的同长度替身，并用 apktool 把 minSdk 改为 22、versionCode 改为 421、versionName 改为 `4.0.7-muzi.17-api22`。不读取签名钥匙。

核对过的产物：versionCode 421，minSdk 22，native-code 只有 `armeabi-v7a`，应用名「木子影界」，`studio.muzi.entry.version` 为整数 1，SHA256 `ba13b40f470ebad0f467c84d72a3c9819354841f6089b9e324e864da45b1e51d`。

421 低于 424、429、579、583。登记在 `deploy/www/version.json` 的 `android51.fongmi`，`published` 为 false，`maxSdk` 为 22。下一次 5.1 播放器继续用还没占用的 408–420 或 423，和安卓 6、安卓 7 及以上的包同一批发布。

`5.7.8-muzi.4` 没有做出能在 API 22 上启动又不改掉片库解析的包，原因见 `docs/releases/1.2.8.md`。`build.sh` 是更早从上游源码编出来的 407，桌面 1.2.8 会因为它缺少 `entry.version` 而打不开直播电视。
