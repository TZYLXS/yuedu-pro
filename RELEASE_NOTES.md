# 阅读Pro 4.0.16.1

同步 FnReader `v4.0.16`（tag `4e37042e`，2026-12-01T00:29:37Z）及 main `fee48296`（2026-12-01T01:06:02Z）。**本版有客户端代码改动：落实本地书墓碑双向同步与设备归属。**

## 本版内容

- 上游契约（`docs/APP同步接口.md` §20，4.0.16 起生效）：
  - `POST /api/m/books` 中 `localFile=true` / `local://` 条目受删除墓碑约束，重复上报返回 `skippedDeleted+1`，恢复需 `force:true`
  - 墓碑匹配覆盖 `local://` URL、按文件名生成的 pending URL、`ebook://sha1` 与宽松书名
  - `addedBy`：`/api/m/books` 与 `/api/m/progress/batch` 都记录 `x-device-id`（缺失记 `unknown`），书架接口原样返回
- 客户端改动（Pro 先改，A4 逐条对齐）：
  - 新增远端墓碑：服务端书架上消失过的 `bookUrl` 记入 `fnReaderShelfRemoteDeleted`，自动同步不再把它推回去，解决「网页端删了又被 App 推回来」
  - 本机墓碑增强：本机删过的书按 `bookUrl` + 规范书名双重拦截，同名不同源的副本也顶不回已删的书
  - 响应解析：`/api/m/books`、`/api/m/progress/batch` 读取 `skippedDeleted`，同步摘要显示「已删不回推 N 本」「服务端墓碑拦截 N 本」
  - 设备归属：`FnReaderRemote.deviceHeaders` 统一附带 `X-Device-Id = AppConst.androidId`
  - 恢复路径：设置页新增「恢复已删的书」，清空本机墓碑后按 `force:true` 重推；用户重新加回单本时该书自动 force 推送
- 上游同时把电子书章节上限改为可配（默认不限）、增加 `/api/m/bus` 别名与设备 24h TTL —— 纯服务端，客户端无需改动
- 版本：服务端 `4.0.16` → 客户端 `4.0.16.1` / versionCode `4001601`
- 产物：`yuedu_pro_app_4.0.16.1-arm64.apk`、`yuedu_pro_app_4.0.16.1-armv7.apk`