# 阅读Pro 4.0.5.2

本版不跟进新上游版本（FnReader 仍为 `v4.0.5`，main `b584ce3`，2026-11-29T21:45:30Z），修的是客户端自身缺陷：传书格式白名单写死，服务端已支持的 `md` / `nb` 传不上去。

## 本版内容

- 修 `FnReaderRemote.uploadEbook()` 的扩展名校验：原来用本地写死的 `UPLOAD_EXTS`（`pdf/mobi/prc/azw/azw3/epub/txt`）判断，`GET /api/ebook/upload` 返回的 `formats` 从来没被读过。服务端 `4.0.3` 起收 `md`、`4.0.5` 起收 `nb`（由服务端转 Markdown），客户端却在上传前就拦掉了，4.0.5.1 加的 `.nb→md` 回显分支实际走不到
- 改为 `allowedUploadExts(info)`：以服务端 `formats` 为准（去 `.` 前缀、统一小写），服务端没返回或返回空时回落到本地清单 `LOCAL_UPLOAD_EXTS`，`4.0.2` 及以下老服务端行为完全不变
- 拒绝提示改动态拼接：`服务端只接收 pdf / mobi / prc / azw / azw3 / epub / txt / md / nb，这个文件是 .xxx`，不再硬写 5 种
- 效果：`.nb` 可直接选文件上传，服务端转 Markdown 入库后状态里回显 `.md` 文件名；`.md` 也能直接传；以后服务端加格式，客户端自动跟上

## 下载

- `yuedu_pro_app_4.0.5.2-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_4.0.5.2-armv7.apk`（armeabi-v7a）

不确定选哪个：先装 arm64，闪退或提示「应用未安装」再换 armv7。

## 校验

包名 `io.legado.pro`，版号 `4.0.5.2` / versionCode `4000502`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。

## 说明

- 传书格式最终由服务端决定：`formats` 里没有的扩展名照样会被拒，客户端只是不再自作主张
- `.nb` 要服务端 `4.0.5` 及以上才会转 Markdown；更老的服务端会返回 400 `code:"nb-convert"` 或直接拒收
- 本版无接口、字段、鉴权变化，已配对设备升级后配置不变

