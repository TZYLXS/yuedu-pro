# 阅读Pro 5.3.5.1

> 仅同步服务端版本：跟进 FnReader `v5.3.5`（`6c6a24b`），客户端代码零改动。

## 本版说明

- **本版仅同步服务端版本，无客户端代码改动**：上游 `legado-web/manifest` 由 `5.3.4` 升到 `5.3.5`，并新增 `os_min_version=1.1.3100`；`/api/m/*` 契约、软总线任务类型与超时、鉴权、错误码全部未变
- 服务端 5.3.5（Web 端与内部实现）：搜索页支持返回上一层并调整布局；「手机解析」更名为「外置解析」，并区分结果「来自手机 / 来自引擎」；详情页起点样式调整；内置引擎增加章节数校验，避免 TOC 解析卡住
- 服务端附加字段（向后兼容）：`remote.js` 的 `complete()` 在成功与失败分支都追加 `by: deviceId || ''`；`server.js` 新增 `viaSourceOf(deviceId, fallback='phone')`，用设备列表 + `busweights.deviceKind` 判定 `android → phone`、其它 `→ engine`，并在搜索 SSE 的 `result` 与 `books` 条目增发 `viaSource: "phone" | "engine"`
- 影响：网页端搜索能看出某条结果来自手机还是引擎；这两个字段属可选新增，客户端不消费，缺省行为不变
- 上游本轮 1 个提交、8 个文件：`docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/remote.js`、`legado-web/app/server/src/server.js`、`legado-web/app/web/app.js`、`legado-web/app/web/index.html`、`legado-web/app/web/style.css`、`legado-web/manifest`
- 客户端：行为与 5.3.4.1 完全一致，仍按 `X-Device-Secret` 带头领任务与回传；软总线地址展示、传书、封面、书源同步路径均未变

## 版本与产物

- versionName `5.3.5.1` / versionCode `5030501`（两仓共用，对齐服务端 `5.3.5`）
- `yuedu_pro_app_5.3.5.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.3.5.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v2 签名（apksigner verify 通过；minSdk 24 下限无需 v1），无 debuggable