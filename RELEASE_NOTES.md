# 阅读Pro 4.0.2.1

跟进 FnReader `4.0.2`（含 `4.0.0` / `4.0.1`）。**本版新增「扫码接入」，协议按 §17.9 改为一次性配对码换令牌。**

## 上游变化

- FnReader `v4.0.2`（main `05ea98587`，2026-11-29T20:34:25Z，`release(v4.0.2): md 链路收口`）：TRE 派发白名单移除 md（本地 `mdToChapters` 秒级解析），md/TXT 分章跳过书首 `#` 书名与 `> 元信息`
- `v4.0.1`（`2026-11-29T20:16:39Z`）：扫码接入安全加固——二维码不再包含 apiToken，改为一次性配对码（10 分钟、单次、按 IP 限流），新增 `POST /api/connect/pair`
- `v4.0.0`（`2026-11-29T19:58:47Z`）：设置页改 Chrome 风格左导航 + 卡片；TRE 并入手机接入、令牌共用系统令牌；设备列表显示服务端评分；新增扫码接入二维码（`/api/connect/qr`，`fnreader-connect` 协议）；服务端新增 SQLite 记录；阅读器默认 Markdown 排版

## 协议与文档

- `docs/APP同步接口.md` 48,212 → 49,875 B（`81221DF4…F7233E51`），新增 **§17.9 扫码接入**：payload `{v:1, type:"fnreader-connect", name, base, pairToken, expiresAt, caps, at}`，扫码后 `POST {base}/api/connect/pair {pairToken, name}` → `{ok, token, base, name, pairedAt}`
- `docs/软总线路由与权重.md` 6,886 → 7,111 B：`4.0.0` 起 `GET /api/bus` 返回每台设备 `score`（服务端计算，客户端不可写）
- `/api/m/*` 路径、字段、鉴权、超时、错误码均未变，§17.8 `markdown` 回传不受影响

## 客户端改动

- 设置 → 手机解析 新增 **「扫码接入」**：调起内置 `ui/qrcode/QrCodeActivity` 扫码，解析 `fnreader-connect` payload 后自动填地址并换令牌
- `FnReaderRemote.pair()`：`POST /api/connect/pair` 换 token；`403` 提示配对码过期或已被使用、`429` 提示同 IP 10 分钟超 10 次限流、`404` 提示服务端低于 4.0.1
- 过渡期兼容：二维码里带 `token`（4.0.0 及更早）时直接写入地址与令牌；扫到纯地址二维码只填服务器，令牌另填
- 请求头改为令牌为空时不发 `X-Api-Token`，配对请求走无令牌通道

## 产物

- `yuedu_pro_app_4.0.2.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_4.0.2.1-armv7.apk`（armeabi-v7a）

包名 `io.legado.pro`，版号 `4.0.2.1` / versionCode `4000201`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。
