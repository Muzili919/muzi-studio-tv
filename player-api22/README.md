# Android 5.1 木子影界

未签名、已对齐的 `com.fongmi.android.tv`。它从官方 `4.0.7-muzi.17` 改出，保留原片库首页、直播入口和空订阅补源。不要把它写进线上 `version.json` 的 `fongmi` 或 `fongmiModern`。

桌面仍是两个入口：木子影界（点播）和直播电视。两边打开同一个播放器，用 `muzi_entry=vod` 或 `live` 区分。

```bash
player-api22/port.sh /path/to/FongMi-4.0.7-muzi.17.apk
# player-api22/out/Muzi-Player-4.0.7-muzi.17-api22-unsigned.apk
```

脚本先核对官方包 SHA256 `7f45652bf2fc4152941ab96957038e53a4dc42f3866878a8a682684a4ac4741c`，再把 API 22 不存在的 Java 8 类型名改到额外 dex 里的同长度替身，并用 apktool 把 minSdk 改为 22、versionCode 改为 421、versionName 改为 `4.0.7-muzi.17-api22`。不读取签名钥匙。

核对过的 421 产物：minSdk 22，native-code 只有 `armeabi-v7a`，应用名「木子影界」，`studio.muzi.entry.version` 为整数 1，SHA256 `8c092623e0f59fee62b5122427ed3bd45b833844756e1f73193c38a1f808086d`。改名后字符串表和类型表已按安卓 5.1 要求重排，dex 版本仍是 035。这份包保留官方首页，没有下面三项改动。

安卓 5.1 电视上已安装的 407 用的是源码首页。那一版海报格子每次滚动都拆掉重建，继续观看不在主页上，推荐又按分数把旧片留在最前。修正包用 `player-api22/build.sh`：

```bash
player-api22/build.sh
# player-api22/out/Muzi-Player-4.0.7-muzi-api22.2-unsigned.apk
```

核对过的产物：versionCode 423，versionName `4.0.7-muzi-api22.2`，sdkVersion 21，native-code 只有 `armeabi-v7a`，应用名「木子影界」，`studio.muzi.entry.version` 为整数 1，未签名，zip 对齐，SHA256 `0378976f79dcf9868e788fb36bd74ce510299b5bf73eed2fce395a381382ba58`。打开后停在首页：上面是播放历史，下面是电影推荐，分类和排序先藏起来。确定键会打开历史里的那一部；播放历史、我的与设置、切换点播源这几个列表弹出后自己拿到焦点。423 高于 407 和 421，低于 424、429、579、583。424 已被安卓 6 占用，所以这次不升版本号。上一份哈希 `e11524293c2f305fdb9dfa068c59b894235346ad32ce784f3f3ecff80228e719` 打开时停在电影列表，历史条目也吃不到确定键。登记在尚未发布的 `android51.fongmi`，`maxSdk` 为 22。

`5.7.8-muzi.4` 没有做出能在 API 22 上启动又不改掉片库解析的包，原因见 `docs/releases/1.2.8.md`。
