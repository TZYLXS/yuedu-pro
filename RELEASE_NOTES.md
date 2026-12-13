# 阅读Pro 5.2.0.1

> 对齐 FnReader `v5.2.0`（`c99c685`，服务端 `legado-web/manifest` = `5.2.0`）。上一版 5.1.3.1 对齐 `v5.1.3`（`acba6c8`）。

## 本版说明

- 上游本版是 5.1.4～5.2.0 的累计提交：软总线优先 X86、缓存任务页、Kindle 主题入口、底部导航修复，最终以 5.2.0 打包
- 服务端 5.1.4：`remote.js` 的 `pending()` 在 Android 设备上先判断是否存在在线 X86 桌面设备，命中就直接返回空队列；Android 只在全部 X86 离线时兜底领任务
- 服务端 5.1.5～5.1.10：Web UI 新增「缓存任务」页与 `GET /api/toc/tasks`（服务端内部接口，不在 `/api/m/*` 契约内）、Kindle 书城主题入口、底部导航 5 项错位修复
- 客户端改动：`FnReaderConfigDialog.showBus()` 解析 `/api/bus` 设备清单时识别在线 X86 桌面设备，命中就在面板末尾提示「桌面端（X86）在线，本机作为 Android 设备只做离线兜底，暂不领新任务」，避免把「没任务」误判成连接故障
- 契约：`GET /api/m/remote/pending` 响应字段（`jobs` / `waitMs` / `serverTime` / `debug` / `deviceSecret` / `deviceSecretRequired` / `legacySecret`）与 `/api/m/bus`、其余 `/api/m/*` 路径、参数、回传字段、鉴权、超时、错误码均未变；`bus-http.js` 本轮未改，软总线任务类型与超时未变
- `docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 本轮均未改

## 版本与产物

- versionName `5.2.0.1` / versionCode `5020001`（两仓共用，对齐服务端 `5.2.0`）
- `yuedu_pro_app_5.2.0.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.2.0.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
