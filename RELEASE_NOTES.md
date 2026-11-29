# 阅读Pro 4.0.7.1

同步 FnReader `v4.0.7`（main `c2daa33`，2026-11-29T22:07:50Z，`release(v4.0.7): 搜索同名优先 + 阅读页换源按钮`，合并 4.0.6 的阅读页改进）。**本版仅同步服务端版本，无客户端代码改动。**

## 本版内容

- 上游 `v4.0.7` 合并 4.0.6：阅读页中间正文区动态 Markdown（头/尾保持静态）；目录为空或书源失效时保留阅读器外壳，显示「换源 / 重试 / 返回书架」
- `/api/m/search` 只改了返回顺序：书名与搜索词同名优先、前缀其次、包含再次，稳定排序。**字段与结构不变**，客户端无需适配
- 服务端其余改动都在 Web UI（`server.js` 搜索排序、`app.js`、`index.html`、`style.css`、`manifest`）
- 保留上一版（4.0.5.2）的修复：传书扩展名改跟服务端 `GET /api/ebook/upload` 的 `formats`，`nb` / `md` 可直接上传，`.nb` 由服务端 4.0.5 转 Markdown

## 下载

- `yuedu_pro_app_4.0.7.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_4.0.7.1-armv7.apk`（armeabi-v7a）

不确定选哪个：先装 arm64，闪退或提示「应用未安装」再换 armv7。

## 校验

包名 `io.legado.pro`，版号 `4.0.7.1` / versionCode `4000701`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。

## 说明

- 搜索排序变化只影响结果顺序，不影响客户端解析
- `.nb` 转 Markdown 仍需服务端 ≥4.0.5；`md` 上传需 ≥4.0.3
- 本版无接口、字段、鉴权变化，已配对设备升级后配置不变

