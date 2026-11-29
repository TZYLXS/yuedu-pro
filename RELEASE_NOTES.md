# 阅读Pro 4.0.8.1

同步 FnReader `v4.0.8`（main `92ef5898`，2026-11-29T22:24:04Z，`release(v4.0.8): 客户端 md 上传替代 nb；同名去重/覆盖`）。本版跟进「传书改传整本 Markdown」的规范变化，并修正传书完成提示对服务端真实状态的误报。

## 本版内容

- 服务端把 `.md` 升为一等传书格式：`POST /api/m/ebook/upload?name=<书名>.md` 裸 body 上传后扫描、按 `#/##` 分章入库
- 同名重传：同 size 返回 `duplicate:true` 不重复建书；不同 size 覆盖旧条目与文件，不再产生「书名 (2).md」
- `.nb` 仍兼容（服务端 `nb.js` 转 md），但 4.0.8 官方推荐客户端直接传整本 `.md`
- 客户端：传书 `Content-Type` 按扩展名给 —— `.md` / `.markdown` 用 `text/markdown; charset=utf-8`，其余仍 `application/octet-stream`
- 客户端：文件选择器补 `text/markdown`、`text/x-markdown`，`.md` 直接可选
- 客户端：传书完成提示按真实状态分支 —— `duplicate` 显示「未重复上传」；`sha1` 为空 / `discovered` 时提示「已接收但未入库，改传 .md 更稳」，不再谎报「已入库可直接读」
- 入口文案改为「md 最稳，nb 由服务端转换」

## 下载

- `yuedu_pro_app_4.0.8.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_4.0.8.1-armv7.apk`（armeabi-v7a）

不确定选哪个：先装 arm64，闪退或提示「应用未安装」再换 armv7。

## 校验

包名 `io.legado.pro`，版号 `4.0.8.1` / versionCode `4000801`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。

## 说明

- 传 `.md` 需服务端 ≥4.0.8 才有去重/覆盖；更低版本仍按老规则加 `(2)` 后缀
- `APP同步接口.md` 未变，书架 / 书源 / 正文 / 缓存通道契约不受影响
- 已配对设备升级后配置不变
