# 阅读Pro 4.0.13.1

同步 FnReader `v4.0.13`（main `bb317e0d`，2026-11-30T01:07:58Z，`release(v4.0.13): 书架删除墓碑生效`）。**本版仅同步服务端版本，无客户端代码改动。**

## 本版内容

- 服务端在 4.0.10 之后连发三版，全部是服务端内部修复：
  - `v4.0.11`：代理 md 绑定收紧，`bookUrl` 存在时 `tocHash` 必填、不一致 409 且不覆盖旧正文、同名覆盖仅限已绑定 sha、`complete-exists` 不再返回已删 sha
  - `v4.0.12`：`complete=0` 部分上传判定前移到任何覆盖/删除之前；删除电子书时回退 `shelf.localMd`，避免悬空 404
  - `v4.0.13`：`linkLocalEbooksToShelf` 自动加书与 pending 升级尊重删除墓碑（bookUrl 与书名），删掉的书扫描后不再自动加回
- 客户端契约核对：`docs/APP同步接口.md` 未变（50,153 B，`7D7D53CC4F64…`），`/api/m/*` 路径、参数、回传字段、鉴权、软总线任务与超时全部不变；`docs/电子书解析引擎接入.md` 仅补充代理端上传 `tocHash` 说明。
- 安卓客户端不传 `bookUrl` / `tocHash` / `complete`，也不把 `.nb` 交给服务端，上述收紧对本端零影响；`4.0.10.1` 起的 `.nb` 客户端本地转 Markdown 保持不变（4 章 / 47 字，与服务端 `nb.js` 基准逐字节一致）。
- 版本：服务端 `4.0.13` → 客户端 `4.0.13.1` / versionCode `4001301`（两仓共用版号）。
- 产物：`yuedu_pro_app_4.0.13.1-arm64.apk`、`yuedu_pro_app_4.0.13.1-armv7.apk`