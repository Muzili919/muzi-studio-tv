# muzi studio TV

Android TV 桌面。1.2.8 起同一安装包支持 Android 5.1（API 22）以及 Android 6 和更高版本：木子影界、直播电视、自选应用与设置入口；设置里可以设默认桌面，系统不允许时用 HOME 键转跳和开机自启。添加和移除应用在设置中，支持上下翻页。支持清晰星空壁纸、连续水波、流星、开机检查和下载更新。普通设备安装更新仍可能需要系统确认。

A native Android TV home. From 1.2.8 the same package installs on Android 5.1 (API 22) and on Android 6 and newer, with VOD/live entries, customizable shortcuts, default-home setup, and the HOME-key / boot fallbacks. System installation approval may still be required.

## 最新安卓6安装包

[下载安卓6更新包：木子桌面1.2.6 + 木子影界4.0.7-muzi.12](https://github.com/Muzili919/muzi-studio-tv/releases/tag/player-v4.0.7-muzi.12)。包名、版本、SHA256和正式签名已复核，与当前联网升级清单一致。

更新前先在播放器设置中备份，使用同签名覆盖安装，保留原配置和观看记录；不要卸载或清数据。安卓7及以上继续按系统位数选择原5.7.8播放器，不要降级覆盖。详细步骤见[安装说明](INSTALL-FAMILY.md)和[muzi.12发布说明](docs/releases/player-4.0.7-muzi.12.md)。本次同步发布没有执行实机安装或播放验收。

## 目录 / Layout
- `android/` — studio 源码 / app source (Java, Media3 ExoPlayer)
- `fongmi-config/` — FongMi 配置与直播列表示例（接口均为占位）/ FongMi config & playlist examples (placeholders)
- `deploy/` — 服务端部署（nginx 片段、systemd、version.json）/ server deploy files
- `docs/debloat.md` — 去开机广告、默认桌面说明 / debloat & default-home notes

## 1.2.8 / Android 5.1

桌面版本号 129 / 1.2.8，minSdk 22。可安装的调试签名包：

```bash
cd android
./gradlew assembleDebug
# android/app/build/outputs/apk/debug/muzi-studio-1.2.8-sideload.apk
```

正式签名仍用原来的 `MUZI_KEYSTORE` 执行 `./gradlew assembleRelease`。没有这把钥匙时 release 包未签名，不能直接安装。不要把调试签名包同步到现有 Android 6/7+ 电视的联网升级清单，签名不同会被拒绝覆盖。安卓 6 仍是 4.0.7-muzi 线，安卓 7 及以上仍是 5.7.8，不要互相覆盖。Android 5.1 另有未签名的 4.0.7-muzi-api22，见 [player-api22](player-api22/README.md) 和 [1.2.8 发布说明](docs/releases/1.2.8.md)。

## 构建 / Build
```bash
cd android
./gradlew assembleRelease
# 更新清单默认 https://zhishixingqiu.top/tv/version.json
# 覆盖 / override: -PmuziUpdateUrl=https://host/tv/version.json
# 或 -PmuziBaseUrl=https://host/tv（自动加上 /version.json）
# 签名 / signing: 仓库根 signing.env（gitignore），或
# MUZI_KEYSTORE=/path/release.jks MUZI_KEYSTORE_PASSWORD=... MUZI_KEY_ALIAS=... ./gradlew assembleRelease
```
默认更新源是现有站点 `https://zhishixingqiu.top/tv/`（`version.json` + `apk/muzi-studio-*.apk`）。远程升级必须一直用同一把签名。发布步骤见 `deploy/sync-tv.sh` 与 `INSTALL-FAMILY.md`。

The base URL must serve `version.json`, the playlist and optional `sports/`. Always sign updates with the same key.

## 片源说明 / Content sources
本仓库**不提供任何片源**，示例里的接口都是 `example.com` 占位。请只接入你有权使用的内容。
This repo ships **no content sources**; all endpoints are `example.com` placeholders. Use only content you are entitled to.

## 致谢 / Credits
- [cleanyourtv](https://github.com/Gathin23/cleanyourtv)（MIT）— 去广告与替换桌面的思路 / debloat & launcher ideas（本仓库暂未包含其代码）
- [LibreTV](https://github.com/LibreSpark/LibreTV)（AGPL-3.0）— 推荐页界面参考；studio 只通过 URL 打开你自己部署的 LibreTV，本仓库**不包含** LibreTV 代码 / UI inspiration; linked by URL only, no LibreTV code included
- [FongMi TV](https://github.com/FongMi/TV) — 播放器 / player（木子播放器基于4.0.7增补首页与路由；附加组件源码在player/，原客户端与依赖沿用上游许可）

## 1.2.6 升级说明

[新版安装和旧版本兼容说明](docs/releases/1.2.6.md)。桌面及播放器APK在GitHub Release，自有更新通道沿用原version.json。客户配置和观看记录不会放入仓库。

## License
MIT
