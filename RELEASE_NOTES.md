# 阅读Pro 4.0.20.1

> 本版跟随 FnReader `4.0.20` 的封面契约：`/api/m/sync?full=1` 的 `coverUrl` 改绝对地址，封面接口加固（8 MB / 魔数校验 / 书必须在书架）。客户端补了绝对地址归一与三个新错误码的提示。

## 跟进的上游版本

- FnReader `v4.0.20`（commit `0552310`，2026-12-01T14:29:04Z）：`release(v4.0.20): cover hardening + sync absolute cover`
- 前序 `v4.0.19`（`80072ea`）：Web 端 `/api/content` 加 `p0`/`pn` 分段；`v4.0.18`（`995b4eb`）：解析下放 worker + 目录空 `409 needToc`

## 本版变更（客户端代码有改动）

- `FnReaderAutoSync.kt` 新增 `absCover()`：同步书架时把 `shelf[].coverUrl` 统一为绝对地址——4.0.20 服务端已给绝对地址直接透传，老服务端给的相对 `/api/covers/<file>` 自动补 `serverBase`；同时对本地已有书籍里历史遗留的相对封面地址做一次纠正并落库，封面才能被图片加载器取到
- `FnReaderRemote.kt` 的 `explain()` 增加 4.0.20 新增错误码的中文提示：`413 too-large`（封面超 8 MB）、`400 cover-mime`（按魔数只收 png/jpeg/webp/gif）、`400 book-not-found`（书不在服务端书架，先同步书架）
- 版号 `4.0.20.1` / versionCode `4002001`，与 A4 仓、`D:\iot\VERSION` 同步
- 文档同步：`README.md`、`RELEASE_NOTES.md`、`docs/阅读Pro.md`、`docs/飞牛书库接入.md`、`docs/app回传接受规范.md`（§44）、应用内 `assets/updateLog.md` 顶部新段、`.github/prune-releases.json` → `{"keep":["v4.0.20.1"]}`

## 服务端 4.0.20 的契约核对结论

- `coverUrl` 绝对化只影响返回值形态，客户端已兼容两种形态（绝对/相对），无需新增接口
- 封面接口收敛：`coverVer` 仅收 0..2^53-1（客户端传毫秒时间戳，安全）；JSON 与二进制两条路径统一 8 MB（`413 too-large`）；按魔数只收 png/jpeg/webp/gif（`400 cover-mime`）；`bookUrl` 不在书架直接 `400 book-not-found` 且不落盘；只删本书旧封面（`coverFiles` 保留最近 20 个）
- `/api/m/toc`、`/api/m/content`、`/api/m/progress`、`/api/m/books` 等路径与字段未变，4.0.18.1 的 `needToc` 自动重试继续有效

## 产物

- `yuedu_pro_app_4.0.20.1-arm64.apk`（arm64-v8a，minSdk 24 / target 33）
- `yuedu_pro_app_4.0.20.1-armv7.apk`（armeabi-v7a，同上）

## 校验

- `aapt2 dump badging`：包名 `io.legado.pro`、versionCode `4002001`、versionName `4.0.20.1`、ABI 正确
- `apksigner verify`：v1 + v2 通过，证书 SHA-256 `81CE1C10…EF0F`（与历史包一致）
- 包内 `AndroidManifest.xml` 无 `debuggable`；包内 `assets/updateLog.md` 首条为 `**2026/12/01（4.0.20.1）**`
