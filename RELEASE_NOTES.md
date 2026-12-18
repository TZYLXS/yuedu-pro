# 阅读Pro 5.3.4.1

> 仅同步服务端版本：跟进 FnReader `v5.3.4`（`b22a8b9`），客户端代码零改动。

## 本版说明

- **本版仅同步服务端版本，无客户端代码改动**：上游 `legado-web/manifest` 由 `5.3.3` 升到 `5.3.4`，`/api/m/*` 契约、软总线任务类型、鉴权与错误码全部未变
- 服务端 5.3.4（设备密钥死锁修复）：设备记录丢失或重建时，`remote.js` 若发现客户端本次请求携带的 `X-Device-Secret` 合法（16–96 位 `A-Za-z0-9_-`），新记录直接沿用它，不再生成新密钥；仅当缺失或格式不符才签发新密钥并在 `pending` 响应回 `deviceSecret`。`bus-http.js` 只把该密钥传入 `hello()` 判定，`pending` / `result` 响应字段与状态码零变化
- 影响：服务端重装、清配置或设备记录丢失后，已配对的客户端不再被新密钥锁成 401 `device-secret-required`，不必去网页端删设备重连
- 上游本轮仅 1 个提交，变更文件：`docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/bus-http.js`、`legado-web/app/server/src/remote.js`、`legado-web/app/web/index.html`、`legado-web/manifest`
- 客户端：行为与 5.3.3.1 完全一致，仍按 `X-Device-Secret` 带头领任务与回传；软总线地址展示、传书、封面、书源同步路径均未变

## 版本与产物

- versionName `5.3.4.1` / versionCode `5034001`（两仓共用，对齐服务端 `5.3.4`）
- `yuedu_pro_app_5.3.4.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.3.4.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v2 签名（apksigner verify 通过；minSdk 24 下限无需 v1），无 debuggable
