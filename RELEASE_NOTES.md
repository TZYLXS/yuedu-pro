# 阅读Pro 4.0.18.1

同步 FnReader `v4.0.18`（tag `93272eb`，2026-12-01T10:36:59Z）。**本版有客户端代码改动：目录接口 409 `needToc` 的自动重试。** 服务端把书源解析全部下放 worker 并加了 30 秒单任务超时，`/api/m/toc`、`/api/m/content` 在目录没解析好时由 `502` 改成 `409`。

## 本版内容

- 上游 4.0.18 变化（服务端）：
  - 超长单章不再卡死：`paragraphsToMarkdown` 由 O(n²) 改为线性拼接（6.9 万段的整本单章由几分钟降到 0.6 秒）
  - 书源解析全部下放 worker（原来只有含 JS 规则的才下放），单任务 30 秒超时，卡住即 `terminate` 重建 worker，主线程不再被一本书的规则拖死
  - `/api/m/toc`、`/api/m/content`（含 `/api/m/legado/toc`、`/api/m/legado/content`）在目录未就绪或上次解析失败（10 分钟冷却）时返回 `409` + `{error,needToc:true,retryAfter}`，原先是 `502`
- 客户端改动：
  - `FnReaderRemote` 新增 `TocProbe` 与 `probeToc`（`GET /api/m/toc` 直接探测一次，顺带让服务端把目录解析掉）；`needTocText` 把 409 needToc 翻成「目录还没解析好，约 N 秒后自动重试」，并接入 `explain` 的 409 分支
  - `FnReaderAutoSync.handleLoadTocError`：打开飞牛书「加载目录失败」时先探测服务端——`needToc` 按 `retryAfter`（3–600 秒）自动重试一次，目录已解析好则立刻重新加载；不是飞牛书或没配置服务器时交回原提示
  - `ReadBookViewModel.loadChapterList` 失败分支接入该处理
- 契约零变化的部分：`/api/m/cover` 的 `coverVer`、书架/进度、软总线任务类型与超时、鉴权均未改
- 文档：`README.md`、`docs/阅读Pro.md`、`docs/飞牛书库接入.md`、`docs/app回传接受规范.md`（新增 §42）、应用内 `updateLog.md` 已同步
- 版本：服务端 `4.0.18` → 客户端 `4.0.18.1` / versionCode `4001801`
- 产物：`yuedu_pro_app_4.0.18.1-arm64.apk`、`yuedu_pro_app_4.0.18.1-armv7.apk`
