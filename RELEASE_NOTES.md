# 阅读Pro 5.1.1.1

> 对齐 FnReader `v5.1.1`（`6be34f5`，服务端 `legado-web/manifest` = `5.1.1`）。上一版 5.0.0.1 对齐 `v5.0.0`（`d51494b`）。

## 本版说明

- 服务端 5.1.0 / 5.1.1：x86 与 ARM64/x86 共存包、内置 Node22/26 双运行时；修 Node22 兜底启动（自动加 `--experimental-sqlite`）
- 客户端契约同步：`GET /api/m/client/update` 由「请求内同步下载」改为「单飞下载 + 流式落盘 + 上限 200MB + 30 分钟负缓存」，首次查询只回 `downloading=true`，需轮询
- `GET /api/m/client/apk/<arch>` 未就绪由 404 `apk-unavailable` 改为 503 `apk-downloading`（附 `status`），客户端按 pending 处理，不再当作取包失败
- 新增 `fallback` 解析：服务端未缓存时可直接跳 GitHub 原始资产下载
- `/api/m/*` 其余契约、软总线任务类型与超时、错误码未变

## 版本与产物

- versionName `5.1.1.1` / versionCode `5010101`（两仓共用，对齐服务端 `5.1.1`）
- `yuedu_pro_app_5.1.1.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.1.1.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
