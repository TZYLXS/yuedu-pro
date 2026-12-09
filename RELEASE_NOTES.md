# 阅读Pro 5.0.0.1

> 对齐 FnReader `v5.0.0`（`d51494b`，服务端 `5.0.0`）。本版由 4.5.0.1 叠版号而来，**客户端代码与 4.5.0.1 完全相同**，只改 versionName / versionCode。

## 本版说明

- 4.5.0.1 已单独发版落地「检查客户端更新」（`GET /api/m/client/update?arch=arm64|armv7`），本版不改代码
- 叠版号的用途：客户端版本号与服务端 `5.0.0` 对号，服务端 `/api/m/client/update` 返回的 `version` 与本版一致后，App 内会判定「已是最新」
- `/api/m/*` 契约、软总线任务类型与超时、错误码均未变

## 版本与产物

- versionName `5.0.0.1` / versionCode `5000001`（两仓共用，对齐服务端 `5.0.0`）
- `yuedu_pro_app_5.0.0.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.0.0.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
- 上一版 4.5.0.1（中继版本）：落地客户端更新查询；再上一版 4.1.3.1：仅同步服务端 4.1.1–4.1.3，客户端零改动
