# 阅读Pro 4.0.15.1

同步 FnReader `v4.0.15`（main `4d79f8fe`，2026-11-30T01:33:34Z，`release(v4.0.15): 墓碑宽松匹配与加书清墓碑`）。**本版仅同步服务端版本，无客户端代码改动。**

## 本版内容

- 上游在 4.0.13 之后又连发两版，全部落在 Web/服务端内部：
  - `v4.0.14`（`79fb9f31`）：换源弹窗空书名 / Undefined 修复 —— `openSwitchSource` 只在传入对象带 `bookUrl` 与 `name` 时才当作书籍，避免把点击事件对象误当书
  - `v4.0.15`（`4d79f8fe`）：删除墓碑改为宽松书名匹配。`tombstone.js` 新增 `normName`（去空白、标点、书名号、常见前缀与扩展名并小写）、`removeByName`、`matchesName`；`linkLocalEbooksToShelf` 改用 `tombstone.matchesName`；网页显式加书时按书名清墓碑，重新加进来的书不会被同名墓碑挡住
- 本轮变更文件核对：`server.js`（+2/−5）、`tombstone.js`（+82/−57）、`web/app.js`（+4/−2）、`web/index.html`、`manifest`、两篇更新日志；**`docs/APP同步接口.md` 未在变更清单内**
- 客户端契约核对：`/api/m/*` 路径、参数、回传字段、鉴权、软总线任务与超时全部不变；安卓客户端不传 `bookUrl` / `tocHash` / `complete`，也不把 `.nb` 交给服务端，上述墓碑与弹窗逻辑对本端零影响
- `4.0.10.1` 起的 `.nb` 客户端本地转 Markdown 保持不变（4 章 / 47 字，与服务端 `nb.js` 基准逐字节一致）
- 版本：服务端 `4.0.15` → 客户端 `4.0.15.1` / versionCode `4001501`（两仓共用版号）
- 产物：`yuedu_pro_app_4.0.15.1-arm64.apk`、`yuedu_pro_app_4.0.15.1-armv7.apk`
