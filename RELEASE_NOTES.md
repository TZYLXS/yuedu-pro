# 阅读Pro 3.4.3.1

同步 FnReader `3.4.3`：正文接口新增 Markdown 字段，客户端 `content` 任务同步回传 `markdown`。两仓共用版号 `3.4.3.1` / versionCode `3400301`。

## 上游变化
- FnReader `v3.4.3`（main `2c033cc`，2026-11-29T17:43:45Z）：阅读界面改 Markdown 排版（标题、引用、列表、代码块、强调、链接、分隔线，Aa 可一键关闭）
- `docs/APP同步接口.md` 新增 §17.8「章节正文的 Markdown 字段」：`GET /api/content` 在 `paragraphs` 之外新增 `markdown`

## 客户端改动
- `FnReaderRemote.content` 回传新增 `markdown`：正文非空行按空行拼接；`paragraphs` 与 `title` 保持原样
- 老服务端忽略 `markdown`；老客户端不传 `markdown` 时服务端回退 `paragraphs`，双向兼容
- 未改阅读排版逻辑，Markdown 渲染由服务端阅读页承担，本机阅读体验不变

## 产物
- `yuedu_pro_app_3.4.3.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_3.4.3.1-armv7.apk`（armeabi-v7a）

包名 `io.legado.pro`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。