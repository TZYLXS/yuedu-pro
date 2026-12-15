# 阅读Pro 5.3.0.1

> 对齐 FnReader `v5.3.0`（`3819930`，服务端 `legado-web/manifest` = `5.3.0`）。上一版 5.2.0.1 对齐 `v5.2.0`（`c99c685`）。

## 本版说明

- **本版仅同步服务端版本，无客户端代码改动**。5.3.0 的所有变化都在服务端 Web 侧与安装流程，`/api/m/*` 契约未变
- 服务端新增 `preferRemote` 开关（默认 `false`）：开启后搜索/目录/正文优先派发给软总线上的独立解析引擎，失败再回退本机；`remote.js` 零改动，客户端领任务口径不变
- 服务端新增 `isChallengeResponse`：书源返回 Cloudflare/风控/人机验证页时抛内部错误码 `SOURCE_CHALLENGE`，并按该源冷却 30 分钟，避免两端反复空等
- 服务端新增安装向导（`install-wizard.cjs`、`wizard/install`、`cmd/install_callback` 非阻塞回调）与 `libatomic` 探测
- 契约：`GET /api/m/remote/pending` 响应字段（`jobs` / `waitMs` / `serverTime` / `debug` / `deviceSecret` / `deviceSecretRequired` / `legacySecret`）与其余 `/api/m/*` 路径、参数、回传字段、鉴权、超时、错误码、软总线任务类型全部未变，`bus-http.js` / `busweights.js` / `remote.js` 零改动
- `docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 本轮均未改
- 客户端沿用 5.2.0.1 的能力：软总线面板会提示「桌面端（X86）在线，本机作为 Android 设备只做离线兜底」

## 版本与产物

- versionName `5.3.0.1` / versionCode `5030001`（两仓共用，对齐服务端 `5.3.0`）
- `yuedu_pro_app_5.3.0.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.3.0.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
