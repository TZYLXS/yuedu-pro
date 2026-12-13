# 阅读Pro 5.1.3.1

> 对齐 FnReader `v5.1.3`（`acba6c8`，服务端 `legado-web/manifest` = `5.1.3`）。上一版 5.1.1.1 对齐 `v5.1.1`（`6be34f5`）。

## 本版说明

- 服务端 5.1.2：路径安全加固——不存在的叶子路径回溯 realpath 再拼回、WebDAV `safeJoin` 改相对路径判定、更新包安装前先复制到应用控制目录（防 TOCTOU）、下载前检查读权限、局域网写操作需令牌
- 服务端 5.1.3：客户端 APK 增加内置定时刷新，默认每 6 小时检查 GitHub 最新客户端，版本变化才重新缓存（`CLIENT_APK_REFRESH_HOURS` 可调）
- 客户端契约同步：局域网免登录由「全部请求」收窄为「仅非写请求」，`POST /api/m/*` 回传在局域网下若不带令牌会返回 401 `仅允许局域网访问`；客户端把该 401 明确翻译为「请填访问令牌」，写入入口仍强制校验令牌
- `GET /api/m/client/update`、`GET /api/m/client/apk/<arch>` 字段与状态码（含 503 `apk-downloading`）未变，本端轮询逻辑沿用 5.1.1.1
- `docs/APP同步接口.md`、软总线任务类型与超时、其余错误码未变

## 版本与产物

- versionName `5.1.3.1` / versionCode `5010301`（两仓共用，对齐服务端 `5.1.3`）
- `yuedu_pro_app_5.1.3.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.1.3.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
