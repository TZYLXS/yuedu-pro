# 阅读Pro 4.0.5.1

跟进 FnReader `v4.0.3` → `v4.0.4` → `v4.0.5`（main `b584ce3`，2026-11-29T21:45:30Z，`release(v4.0.5): 服务端 .nb→md 内置转换`）。

## 本版内容

- 协议新增 §18「鉴权与访问模式（4.0.3+）」：服务端默认广域网模式必须登录，除 `/api/health`、`/api/login`、`/api/connect/pair` 外所有 `/api/*` 都要令牌或登录 cookie（`fr_token`），`lan` 模式仅私网免登录
- 鉴权链路核对：App 主链路一直按 `X-Api-Token` 头鉴权；传书令牌每次 `GET /api/ebook/upload` 现取、按 `X-Upload-Token` 单独发送、遇 `401 code:"upload-token"` 自动重取；`GET /api/config` 去掉了 `uploadToken` 也不影响（App 不读它）——**接口与字段未变**
- 401 登录门禁专门提示：服务端开着 wan 门禁而 App 没令牌时，不再笼统报「令牌不对」，而是提示去网页登录后取令牌，或用「扫码接入」换令牌
- 传书 `.nb`：服务端 4.0.5 内置 `.nb → Markdown` 转换（支持 FnParse FNBK1 容器），上传完成后 App 状态里回显转换出来的 `.md` 文件名
- 服务端同期变化（客户端契约不变）：4.0.4 `/api/m/ebook/part` 接受 TRE 令牌、TRE 配置归入「引擎与解析」并支持令牌有效期（天，过期自动回落系统令牌）；4.0.3 安全加固（统一 API 门禁、配置写入白名单、目录根校验、SSRF 拦截、CORS 收紧、上传令牌轮换）

## 下载

- `yuedu_pro_app_4.0.5.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_4.0.5.1-armv7.apk`（armeabi-v7a）

不确定选哪个：先装 arm64，闪退或提示「应用未安装」再换 armv7。

## 校验

包名 `io.legado.pro`，版号 `4.0.5.1` / versionCode `4000501`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。

## 说明

- 4.0.3+ 的登录门禁需要服务端 `4.0.3` 及以上；老服务端（`4.0.2` 及以下）行为与以前完全一样
- 扫码接入仍在「设置 → 手机解析 → 扫码接入」，配对码一次性、10 分钟有效
- 传书支持格式由服务端 `GET /api/ebook/upload` 返回的 `formats` 决定，`4.0.5` 起包含 `nb`
