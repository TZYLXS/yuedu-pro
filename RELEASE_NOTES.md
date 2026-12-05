# 阅读Pro 4.0.25.1

> 跟进 FnReader 4.0.25（tag `5509d82`，main `3a5c126`）的鉴权收紧与安全响应头；同时收口封面搜索源从优书网迁到豆瓣。联网层未改，`/api/m/*` 契约不变。

## 服务端变化（4.0.25）

- `docs/API接口清单.md` 新增「鉴权与安全头（4.0.25）」：`?token=` 查询串令牌只对 `/api/m/*` 旧客户端保留，新接口统一用 `X-Api-Token` 请求头
- 静态页面响应加 `Content-Security-Policy: frame-ancestors 'self'`、`X-Content-Type-Options: nosniff`、`Referrer-Policy: same-origin`
- 令牌不再出现在网页与配置接口的查询串里，避免代理日志与 Referer 泄漏
- 代码树对比 `218bdcd..3a5c126` 仅 `docs/API接口清单.md` 变化（+7/−1）；`/api/m/*` 路径参数、回传字段、软总线任务类型与超时、错误码均未变

## 客户端

- 联网层未改：全部请求走 `X-Api-Token` 头；仅 `/api/m/sources.json`、`/api/m/booksource` 两个接口沿用 `?token=`，属于文档明确保留的旧客户端过渡通道，与 4.0.25 收紧兼容
- 封面源迁移：优书网 `api.yousuu.com` 封面接口已停用，默认封面规则改为豆瓣 `book.douban.com/j/subject_suggest`，按 `author_name` 模糊匹配、无命中取首条、`/s/public/` 换 `/l/public/`，请求带 `Referer: https://book.douban.com/`
- 旧封面规则缓存（含 `yousuu.com`）自动迁移到新默认；搜索返回空串按「无封面」处理，不再出现裂图
- `doubanio.com` 图床补 `Referer`，规避 418 防盗链

## 版本与产物

- versionName `4.0.25.1` / versionCode `4002501`（两仓共用，对齐服务端 `4.0.25`）
- `yuedu_pro_app_4.0.25.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_4.0.25.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
