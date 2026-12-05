# 阅读Pro 4.0.24.2

> 本版仅同步 FnReader 服务端发布链路（FPK 签名工具链）的更新，无客户端代码改动。`/api/m/*` 契约与 4.0.24.1 完全一致。

## 跟进的上游变更

- FnReader main `218bdcd`（`build: fnpack 1.3.4 signing, setup script, ignore dev key`）
- FnReader main `ab2b0eb`（`docs: signing and release checklist`）
- `v4.0.24` Release 于 2026-12-05T04:27:30Z 按新签名流程重发；tag 仍指向 `d9fbf12`，服务端版本号仍为 `4.0.24`，未发新 tag
- 上游基线自 `b40b793` 推进到 `218bdcd`

## 上游改动内容

- `tools/build-fpk.sh`、`tools/build-debug.sh` 改为强制开发者证书签名：检测不到证书默认拒绝打包（`FNREADER_ALLOW_UNSIGNED=1` 仅限本地调试），命中 `build-tools/developer.key` 自动执行一次 `cert import`
- 新增 `tools/setup-signing.sh`：一次性导入 `developer.key` / `developer.crt`
- CI 打包前通过 `FNPACK_CERT` / `FNPACK_KEY` secrets 导入证书
- 新增 `docs/签名与发布.md`：FPK、APK（`bus-debug.apk`）、Git 提交/标签三处签名约定与发布检查清单
- `.gitignore` 忽略开发私钥；`docs/fnos-fpk-build.md` 补两行签名说明

## 本版变更（客户端代码无改动）

- 版号 `4.0.24.2` / versionCode `4002402`，与 A4 仓、`D:\iot\VERSION` 同步；服务端版本仍为 `4.0.24`，按四位版本号的构建位递增，避免与 4.0.24.1 重复发版
- 文档同步：`README.md`、`RELEASE_NOTES.md`、`docs/阅读Pro.md`、`docs/飞牛书库接入.md`、`docs/app回传接受规范.md`（§46）、应用内 `assets/updateLog.md` 顶部新段、`.github/prune-releases.json` → `{"keep":["v4.0.24.2"]}`

## 契约核对结论

- `server.js` 本次未改动；`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/cover`、`/api/m/bus`、`/api/m/books`、`/api/m/progress/batch` 与 4.0.24.1 完全一致
- `docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 均无变化
- 客户端 `FnReaderConfigDialog.kt`、`FnReaderRemote.kt`、`FnReaderBridgeService.kt` 与 4.0.24.1 逐字节相同
- 封面契约（`absCover()`、`413 too-large`、`400 cover-mime`、`400 book-not-found`）沿用 4.0.20.1；`409 needToc` 目录保护沿用 4.0.18.1

## 产物

- `yuedu_pro_app_4.0.24.2-arm64.apk`（arm64-v8a，minSdk 24 / target 33）
- `yuedu_pro_app_4.0.24.2-armv7.apk`（armeabi-v7a，同上）

## 校验

- `aapt2 dump badging`：包名 `io.legado.pro`、versionCode `4002402`、versionName `4.0.24.2`、ABI 正确
- `apksigner verify`：v1 + v2 通过，证书与历史包一致
- 包内 `AndroidManifest.xml` 无 `debuggable`；包内 `assets/updateLog.md` 首条为 `**2026/12/05（4.0.24.2）**`
