# 阅读Pro 4.0.17.1

同步 FnReader `v4.0.17`（tag `62fc680`，1122 已升级）。**本版有客户端代码改动：修「App 内手动换封面不同步到服务端/Web」整条链路。** 服务端接口按我方需求单实现，客户端按新契约对接。

## 本版内容

- 原先断在三处，本版逐个补齐：
  - 采集层只读 `coverUrl`，而 App 内手动换封面写的是 `customCoverUrl`（`BookInfoActivity.coverChangeTo` / `BookInfoEditActivity` / `BookInfoViewModel.upCoverByRule`）——现在 `coverSourceOf` 按 `customCoverUrl` 优先取值，`localCoverData`、`hasCover`、手动「同步书架」全部同源
  - 已同步过的书只进进度分支，补封面又被「服务端封面含 `/api/covers/` 就判不用修」挡住——现在 `runPush` 的补封面条件放宽为「服务端缺 或 本机封面指纹变了」，新增 `coverSig`（本地文件 `size:mtime`、在线地址取 URL）与 `fnReaderCoverSig` 快照
  - 换封面不触发同步——新增 `scheduleCoverPush`（2 秒去抖，只打 `POST /api/m/cover`），接到换封面、编辑保存、自动搜封面三处
- 服务端 4.0.17 契约（我方需求单，已实现）：
  - `POST /api/m/cover` 的 JSON 方式新增可选 `coverVer` 字段；二进制方式支持 `?v=<coverVer>`
  - 文件名 `sha1(bookUrl+"|"+coverVer).slice(0,16)`，不带 `coverVer` 时行为同 4.0.16（`sha1(bookUrl)`）——每次换封面都是新文件名，绕开 `/api/covers/` 的 `max-age=604800`
  - 响应 `{ok,coverUrl,size,book,coverVer}`；换封面后删除旧 `/api/covers/<file>`
  - 广播 `{type:"cover",bookUrl,coverUrl,coverVer}`，Web 书架自动重绘并提示「App 已更新封面」
  - `GET /api/books` 新增 `coverAt`（毫秒）与 `coverSource`（`client` / `server` / 空）
- 客户端发送：`pushCovers` 与 `/api/m/books` 内嵌 `coverData` 都带 `coverVer=System.currentTimeMillis()`；响应不带 `coverVer` 时只记「服务端未升级」，不阻断
- 文档：`README.md`、`docs/阅读Pro.md`、`docs/飞牛书库接入.md`（新增第九节）、`docs/app回传接受规范.md`（新增 §41）、应用内 `updateLog.md` 已同步
- 版本：服务端 `4.0.17` → 客户端 `4.0.17.1` / versionCode `4001701`
- 产物：`yuedu_pro_app_4.0.17.1-arm64.apk`、`yuedu_pro_app_4.0.17.1-armv7.apk`
