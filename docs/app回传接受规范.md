# APP 回传接受规范

> 服务端依据：FnReader `4.0.5`（`docs/APP同步接口.md` 第 4 / 8.3.2 / 9 / 11 / 13 / 14 / 15 / 16 / 17 / 18 章，含 §17.2.1、§17.2.2、§17.8、§17.9、§18）
> 客户端：阅读Pro `4.0.7.1`（`io.legado.pro`）、安卓4.0 版 `4.0.7.1`（`io.legado.api19`）
> 本文写的是**服务端接收侧**的规矩：APP 往飞牛回传什么、字段怎么填、什么会被拒、什么会被合并。

## 0 通用约定

| 项 | 规定 |
| --- | --- |
| 基址 | `http://<局域网IP>:1122`，反代后可为 `https://域名`（可带 path 前缀，如 `/app/legado-web`） |
| 鉴权 | 请求头 `X-Api-Token: <令牌>`。APP 自己发的请求**一律不把令牌拼进 URL**；仅「导入书源」交给 Legado 的链接（`legado://import/bookSource?src=…`）除外，因为第三方客户端无法自定义请求头 |
| 请求体 | `Content-Type: application/json; charset=utf-8`；UTF-8 编码 |
| 响应 | JSON；非 2xx 时正文可能是 `{"error":"…"}` 或纯文本（如 `token 无效`） |
| 大小上限 | 单个 JSON 请求体不宜超过 8 MB（封面 base64 内嵌时尤其注意，见 §1.3） |
| 错误码 | `401` 令牌缺失/无效 → 重新填令牌；`404` 书不在书架 / 章节不存在；`405` 方法不对；`502` 上游书源抓取失败（可对同一接口重试一次） |
| 实时反馈 | 推书成功、换封面成功后服务端通过 `GET /api/events`（SSE）广播，网页书架自动刷新，无需轮询 |

回传一共 5 类：**推书（含封面）**、**回传进度**、**单传封面**、**推书源**、**回传解析结果**。

## 1 推书：`POST /api/m/books`

### 1.1 单本

```http
POST /api/m/books      X-Api-Token: …
{
  "bookUrl": "https://…",
  "name": "书名",
  "author": "作者",
  "coverUrl": "https://…",
  "intro": "简介",
  "originName": "手机端",
  "totalChapterNum": 120,
  "index": 3,
  "title": "第三章 标题"
}
```

### 1.2 批量

```http
POST /api/m/books      X-Api-Token: …
{ "books": [ { … }, { … } ] }
```

也接受顶层直接是数组 `[ {…}, {…} ]`。**单批 ≤ 20 本**（内嵌 base64 封面时建议 10~15 本）。

响应：

```json
{ "ok": true, "added": 1, "updated": 0, "total": 11 }
```

### 1.3 字段表

| 字段 | 必填 | 类型 | 说明 |
| --- | --- | --- | --- |
| `bookUrl` | ✅ | string | 主键。**服务端按它合并**，不是按书名 |
| `name` | ✅ | string | 书名，空名会被当作无效记录 |
| `author` | — | string | 作者 |
| `coverUrl` | — | string | 在线封面地址（只要 http/https） |
| `coverMime` | — | string | `image/png` / `image/jpeg` / `image/webp` / `image/gif`，与 `coverData` 配对 |
| `coverData` | — | string | 封面 base64（可带 `data:image/png;base64,` 前缀，也可纯 base64）；落盘后该书 `coverUrl` 自动改指向 `/api/covers/<文件名>` |
| `intro` | — | string | 简介，建议 ≤ 500 字 |
| `origin` | ✅ | string | **书源真实地址**，取 `BookSource.bookSourceUrl`（如 `http://www.qiushu.info`）。服务端靠它取目录与正文，空 = 这本书没有来源（见 §10） |
| `originName` | — | string | 该源的 `bookSourceName`（如 `🎉 狗狗书籍`）。**不要写 `手机端` 之类占位** |
| `totalChapterNum` | — | int | 总章节数 |
| `index` | — | int | 当前读到的章节下标（从 0 起） |
| `title` | — | string | 当前章节标题 |

### 1.4 服务端处理规则

- **按 `bookUrl` 合并**：已存在 → `updated`，只覆盖**本次传上来的字段**，没传的字段保持原值；不存在 → `added`
- 同一本重复推是安全的（幂等），可以放心重试
- 封面：带 `coverData` 时落盘到应用数据目录 `covers/`，文件名取 `bookUrl` 的 **SHA1 前 16 位** + 扩展名；单张 ≤ **8 MB**
- 推书成功后广播 `{"type":"shelf","action":"add","bookUrl":"…","via":"app"}`

## 2 回传进度：`POST /api/m/progress/batch`

```http
POST /api/m/progress/batch      X-Api-Token: …
{ "items": [
  { "bookUrl": "https://…", "name": "书名", "author": "作者",
    "index": 45, "pos": 0, "title": "第46章 石清虚" }
] }
```

响应：

```json
{ "ok": true, "updated": 2, "total": 3, "missing": ["https://…"] }
```

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `bookUrl` | ✅ | 对应书架里的书 |
| `index` | ✅ | 章节下标（从 0 起） |
| `pos` | — | 章内字符位置 |
| `title` | — | 章节标题 |
| `name` | — | **带上它，服务端会在书不存在时自动建书**；不带则进 `missing` |
| `author` | — | 与 `name` 同时生效 |

规则：

- 书不存在的项：带 `name` → 走「建书 + 写进度」；不带 `name` → `missing` 里返回 `bookUrl`，APP 可据此补推
- 单条回传用 `POST /api/m/progress`，字段同上（`{bookUrl,index,pos,title}`）
- 每条成功的项都会广播 `{"type":"progress","bookUrl":…,"index":…,"title":…,"via":"app"}`

## 3 单传封面：`POST /api/m/cover`

**A. JSON + base64**

```http
POST /api/m/cover      X-Api-Token: …
{ "bookUrl": "https://…", "mime": "image/jpeg", "data": "<base64>" }
```

**B. 直接传二进制**（更省内存，推荐大图）

```http
POST /api/m/cover?bookUrl=https%3A%2F%2F…      X-Api-Token: …
Content-Type: image/png
<二进制>
```

响应：

```json
{ "ok": true, "coverUrl": "http://IP:1122/api/covers/5c1490be35afe31c.png",
  "size": 70, "book": true }
```

- `bookUrl` 命中书架里的书时自动改写该书 `coverUrl`（`book: true`）
- 读取：`GET /api/covers/<文件名>`，**无需令牌**，带 7 天缓存
- 单张 ≤ 8 MB；png / jpeg / webp / gif

## 4 推书源：`POST /api/m/sources`

```http
POST /api/m/sources      X-Api-Token: …
[ { "bookSourceName": "…", "bookSourceUrl": "…", "ruleSearch": { … } }, … ]
```

也接受 `{ "sources": [ … ] }`。按 `bookSourceUrl` 去重：已存在 → 用新字段覆盖（`enabled` 不传则保留原值），新源默认启用。响应 `{ "ok": true, "added": 1, "updated": 0, "total": 1253 }`。

## 5 领任务 / 回结果（软总线）

- 领任务：`GET /api/m/remote/pending?wait=15000&limit=5&id=<设备id>&name=<设备名>&model=<机型>&ver=<版本>`（长轮询，`wait` ≤ 30s）；也可用请求头 `X-Device-Id / X-Device-Name / X-Device-Model`
- 回结果：`POST /api/m/remote/result`，`{ "id": "<任务id>", "ok": true, "data": { … } }`；失败传 `{ "id": …, "ok": false, "error": "原因" }`
- 60 秒内有轮询算在线；服务端按 `id` 去重
- 任务类型：`search` / `toc` / `content`（本机书源规则）/ `rank`（代抓榜单，1.9 起支持）
  - `rank` 的 `payload` 是 `{ "url": "https://www.qidian.com/rank/recom/" }`，`data` 约定为
    `{ "source": "起点", "url": "…", "books": [ { "rank": 1, "name": "…", "url": "…", "author": "…", "cover": "…", "score": "…" } ] }`
  - 本客户端抓页面不足 10 KB（反爬挑战页）或解析 0 本时回 `{ok:false,error:"原因"}`，服务端自动降级到纵横 / 17K
  - `rank` 超时按 23 秒（与正文同档），单独协程执行，不阻塞其它任务
- 1.10.0 新增 `GET /api/daily`（每日推荐，6 小时缓存，`stale:true` 表示用的是旧结果），与回传无关，APP 只读

## 6 本项目 1.6 / 1.7 / 1.8 的落实方式

「③ 全部同步到飞牛书架」按钮 = 一次把 **推书 + 回传进度** 跑完：

1. `GET /api/m/sync`（带 `X-Api-Token`）拿飞牛书架，建三份索引：`bookUrl`、归一化书名、`bookUrl → coverUrl`
2. 本机书架按「有书名、非 `file:` 源」过滤；同名多源只留一本（记「本机重复」）
3. 分类：飞牛有同 `bookUrl` → 只回传进度；飞牛有同名但 URL 不同 → **跳过**（记「重名跳过」）；都没有 → 推书 + 回传进度
4. 飞牛有这本书但 `coverUrl` 为空、本机有封面 → 也推一次，服务端只覆盖所传字段，等于补封面（记「补封面」）
5. 推书按 §1.2 每批 **15 本**：`{ "books": [ … ] }`，每本带 `bookUrl/name/author/coverUrl|coverMime+coverData/intro/originName/totalChapterNum/index/title`
6. 封面两条通道：在线图给 `coverUrl`；本机缓存图读文件转 base64 给 `coverData`（跳过 `content://`，单张 > **3 MB** 不发，留余量给请求体）
7. 进度一次性 `POST /api/m/progress/batch`，每项带 `bookUrl/name/author/index/pos/title`；响应里的 `missing` 再补推一次对应书
8. 任何一步非 2xx 都报出**是哪一步**（读书架 / 推书 / 回传进度）+ 原因（令牌、超时、DNS、端口、证书分因提示）

与规范不一致、但按用户要求保留的差异：

- 规范建议「只推新增」，本客户端按需求**全量比对后推**（服务端按 `bookUrl` 合并，幂等，代价是多一次元数据覆盖）
- 规范 14.4 的**持久化重试队列（加书即同步）尚未实现**，仍由用户点 ③ 触发

## 7 上线前自测清单

- [ ] `POST /api/m/books` 单本 → `{ok:true,added:1}`，网页书架立刻出现（SSE 广播）
- [ ] 同 `bookUrl` 再推 → `updated:1`，不重复加书
- [ ] 带 `coverData` 推 → 该书 `coverUrl` 变 `…/api/covers/<16位>.png`，`GET` 该地址返回 200 且 `Content-Type` 为图片
- [ ] `POST /api/m/progress/batch` 带 `name` → `updated` 计数正确；不带 `name` 且书不存在 → `missing` 有值
- [ ] 同 `bookUrl` 但书名为空 → 服务端不建记录
- [ ] 令牌错 → 401 且提示「令牌不对或已被重置」
- [ ] 关掉服务端再点同步 → 提示「连不上端口」，不是一句「同步失败」
- [ ] `POST /api/m/cache` 推一本 → NAS `cache/<书名>/` 出现 `meta.json`、`0001 …txt`、`raw/`，网页能离线读正文
- [ ] 书源首次同步后服务端 `total` 不少于同步前（一次都不许掉源），`POST /api/m/sources/sync` 只落在增量上

## 8 缓存同步：`POST /api/m/cache`（1.10.1 起，1.10.2 改成传 Legado 原文）

```json
{
  "layout": "legado",
  "book": { "bookUrl": "…", "name": "…", "author": "…", "origin": "…", "originName": "…",
            "intro": "…", "durChapterIndex": 3 },
  "coverData": "<base64>", "coverMime": "image/png",
  "chapters": [ { "index": 0, "title": "特别篇－苏醒3", "file": "00002-31b6549c458e124e.nb",
                  "raw": "<.nb 文件原文>" } ],
  "images": [ { "name": "0001-xxx.jpg", "data": "<base64>" } ]
}
```

- `raw` 必须是客户端缓存文件**原文**：不去标签、不补缩进，服务端自己转码
- 单章 `raw` 上限 **32 MB**；整本一次推更推荐，太大就分多次
- 服务端落 `cache/<书名>/`：`meta.json`（`totalChapterNum` / `durChapterIndex` / 章节表）+ `0001 章节名.txt`（转码后正文）+ `raw/` 原文件 + `images/`；封面落 `covers/`
- 响应 `{ "ok": true, "layout": "legado", "dir": "…", "chapters": 45, "withText": 45, "images": 0, "bytes": 756736, "cover": "…" }`
- 落盘后网页阅读命中该书直接读本地文件，不再回源
- 重复上传同一本会另建 `书名 (2)`（服务端按目录去重），不会覆盖旧目录

## 9 书源双向同步：`GET|POST /api/m/sources/sync`（1.11.0）

```http
GET  /api/m/sources/sync?since=<毫秒>      X-Api-Token: …
POST /api/m/sources/sync                   X-Api-Token: …
{ "since": 1794148000000,
  "updated": [ { "bookSourceUrl": "…", "bookSourceName": "…", "lastUpdateTime": 1794149100000, … } ],
  "deleted": [ { "bookSourceUrl": "https://…", "lastUpdateTime": 1794149110000 } ] }
```

- LWW 判定：`lastUpdateTime` 大的赢；客户端没带时间戳按「刚刚修改」处理
- `GET`：`since=0` 回全量，否则只回 `lastUpdateTime > since` 的源；响应带 `serverTime`，客户端存下来当下次的 `since`
- `POST` 响应 `{ ok, applied, skipped, pull, pullDeleted, serverTime, truncated, total }`
  - `pull`：服务端更进的版本，客户端按 `bookSourceUrl` 覆盖本地
  - `pullDeleted`：服务端删掉的源，客户端同步删本地
  - 单次返回有上限，`truncated: true` 时再请求一次接着拉
- **实测坑（重要）**：把「本机全量 + `since: 0`」推给 `POST /api/m/sources/sync`，服务端会当成整库快照，把它自己那份里**本机没有的源删掉**（本机 835 条 + 服务端 1253 条 → 服务端掉到 995，丢 258 条；靠 `backup/sources-*.json` + `POST /api/m/sources` 才补回）
  - 首次接入改用 §4 的 `POST /api/m/sources`（按 `bookSourceUrl` 合并，幂等安全），只把 `GET …/sync?since=<now>` 返回的 `serverTime` 记成下次的 `since`
  - 之后只在本地确有 `lastUpdateTime > since` 的改动时 POST 增量；本地没改动就只 GET，不再每次重推上千条源

## 10 1.8：origin 必须是真实书源地址（客户端侧修复，服务端 ≥ 1.11.1 才软兜底）

1.7 出过一次真实事故：客户端加书时 `origin` 传空、`originName` 传 `手机端`，服务端靠 `book.origin`
取目录与正文，结果网页端打开提示「没有书源」、目录空、正文读不出。1.8 起按下列规矩发请求：

| 项 | 规定 |
| --- | --- |
| `origin` | **必填**，值 = 该书源的 `BookSource.bookSourceUrl`（如 `http://www.qiushu.info`）。禁止空串、禁止 `手机端` / `本地` / `未知` 之类占位 |
| `originName` | 该源的 `bookSourceName`（如 `🎉 狗狗书籍`）。不要写 `手机端` |
| `bookUrl` | 必须是书籍详情页。搜索页 / 临时跳转（`/search`、`?q=`、`&q=`、`?wd=`、`?keyword=`、`/so/`、`s?ie=`）不要推 |
| 拿不到 origin | 用 `bookUrl` 的 host 去书源列表匹配 `bookSourceUrl` 的 host，命中就填（多源取同名那条）；再退按源名唯一匹配；都不中才留空 |
| `POST /api/m/cache` | 除 `origin` 外必须带 `layout:"legado"`、`chapters[].file`、`chapters[].raw`（`.nb` 原文，不做 `Html.fromHtml` 之类处理） |
| 书源改/删 | 每次都写 `lastUpdateTime = System.currentTimeMillis()`；删除也带；服务端「时间戳大的赢、相等服务端赢」，`pull` 回本地要覆盖 |

### 自测清单（1.8 已逐条跑过）

- [x] 加书后看 `POST /api/m/books` 的 `origin` 是否等于书源 `bookSourceUrl`（服务端书架 9 本逐本核对，全部一致）
- [x] 网页端 / `GET /api/m/toc` + `/api/m/content` 打开该书：目录非空、能翻正文（6 本 5227/858/12/1674/1375/922 章）
- [x] `POST /api/m/cache` 的 `chapters[].raw` 是 `.nb` 原文（NAS `raw/*.nb` 与本地一致，未转义、未去标签）
- [x] 同步的书网页端有封面（`coverData` 有值，NAS `covers/*.jpg`，`coverUrl` 改指 `/api/covers/`）
- [x] 改一次书源 → 一轮同步 → 网页端出现同样改动；再让服务端改 → 本地被覆盖（`lastUpdateTime` 双向生效）

> 注：`gaysay.com` 这类纯 JS 渲染的站，详情页没有章节链接，书源规则取不到目录，
> 客户端与服务端表现一致（只有 1 章且无正文），属于书源规则问题，不是 origin 问题。

## 11 1.9：每日推荐（`GET /api/daily`）与 `rank` 代抓

服务端每天抓一次榜单落 `daily.json`，6 小时缓存；网页「搜索 → 每日推荐」直接读它。
抓取顺序 **起点 → 纵横 → 17K**，全失败则返回磁盘上一次结果并带 `stale:true`。
起点 `https://www.qidian.com/rank/recom/` 有反爬（202 挑战页），服务端直连基本拿不到，
所以在有在线手机时先下发 `rank` 任务（12 秒等结果），手机抓不到就继续走纵横。

客户端职责（1.9 实现）：

| 项 | 规定 |
| --- | --- |
| 领取 | 照旧 `GET /api/m/remote/pending`，`type=rank` 与 search/toc/content 同一队列 |
| 抓取 | 浏览器 UA + `Accept-Language: zh-CN`，8 秒连接 / 8 秒读取，跟随跳转 |
| 判定反爬 | 响应正文 < 10 000 字节直接判失败（挑战页只有几 KB，解析只会得到 0 本） |
| 解析 | 起点 `.book-img-text li` / `.rank-list li`（书名 `h2 a`、作者 `.author`、封面首个 `img`）；纵横 `.zh-modules-rank-book`；17K `a[href*="/book/"]` 且路径形如 `/book/<数字>.html` |
| 回传 | `{source,url,books:[{rank,name,url,author,cover,score}]}`，`rank` 按抓取顺序补 1..N，`url` 转绝对地址、按 url 去重 |
| 失败 | `{ok:false,error:"…"}`；服务端拿不到就不再等，改走自己的纵横 / 17K 解析 |

自测清单（1.9 已跑）：

- [x] 模拟器装 1.9 包，前台桥接服务连上 `1.11.2`，`GET /api/m/remote/pending` 能领到任务
- [x] `GET /api/daily` 返回 30 本、`source=纵横`（起点被反爬时由服务端降级，客户端此时回 ok:false）
- [x] 修正：`POST /api/remote/job {"type":"rank"}` 在 1.11.2 / 1.11.3 上均返回 `400 {"error":"不支持的任务类型"}`，`rank` 只能由服务端 `/api/daily` 内部的 `remoteRank` 触发；手机端只负责在长轮询队列里领 `type=rank`
- [x] 其余回传（推书 / 进度 / 封面 / 缓存 / 书源）字段未变，1.8 的 9 本实测结论继续有效

## 12 1.11.3（2026-11-10）：服务端内部修复，接口无变化

服务端 1.11.3 只改 legado-py：补 `applyReplaceRules`（正文净化）、`formatJs` 结果生效、脚本/测试目录名统一、日志写入 `docs`、README 版本自动同步。`docs/APP同步接口.md` 本轮未变（27 458 B / SHA256 `7b46d6a6…`），第 4 / 9 / 11 / 13 / 14 / 15 / 16 / 17 章的字段表与自测清单继续有效，客户端 1.11 未改 FnReader 对接代码（新增能力是 lean 订阅与 GitHub 许愿，与回传协议无关）。

实测补记：`POST /api/remote/job {"type":"rank"}` → `400 {"error":"不支持的任务类型"}`；`rank` 只能由服务端 `/api/daily` 内部 `remoteRank` 下发，外部不能直接下单。

## 13 2.0.2（2026-11-10）：`bookinfo` 简介补全 + 软总线两条队列

`docs/APP同步接口.md` 新增 **§18 简介补全：让手机把书籍详情带回来**，`docs/更新日志.md` 新增 2.0.2 / 2.0.1 / 2.0.0 / 1.11.4。

### 13.1 任务与回传字段（与文档逐一核对，客户端已一致）

| 方向 | 字段 | 说明 |
| --- | --- | --- |
| 下行 payload | `bookUrl` / `source` / `name` / `author` | `source` 可为空，空时客户端按 `bookUrl` 的 host 匹配本机书源 |
| 上行 data | `intro` / `author` / `coverUrl` / `kind` / `wordCount` / `lastChapter` / `totalChapterNum` | **全部可选**，拿不到就省略（回空串会被服务端当成「这书没简介」不再重试） |

`intro` 会先把富文本转纯文本（`<br>` 转换行、标签全去、压缩空行）。

### 13.2 服务端什么时候问手机

| 入口 | 触发条件 |
| --- | --- |
| `GET /api/intro?name=&author=&url=` | 本地书源 + 晋江都没拿到简介，且传了 `url` |
| `GET /api/detail?url=&origin=` | 详情页 `intro` 或 `coverUrl` 为空 |

成功响应带 `"via": "phone"` 并写回书架；**超时 10 秒**，拿不到按原样返回，不阻塞页面。

### 13.3 客户端落实（2.0.2）

- 超时：`bookinfo` 由 23 s 收到 **9 s**（`JOB_TIMEOUT_BOOKINFO`），保证比服务端 10 秒窗口早放手
- 队列：`bookinfo` 走独立 `infoQueue`（单并发）；`search` / `toc` / `content` / `rank` 走 `searchQueue`（2 并发），互不挤占
- 字段：`FnReaderRemote.bookInfo()` 按上表回传，`source` 为空时 `matchSource()` 按 host 兜底，`plainText()` 洗简介

自测清单：

- [x] 两仓 `FnReaderBridgeService.kt` 同构（双队列 + `JOB_TIMEOUT_BOOKINFO=9000L`），SHA256 一致
- [x] 首启更新日志首条为本版（`2026/11/10（2.0.2）`），老段落保留
- [x] 面板 ①–⑤ 与自动同步一致，无 ⑧⑨ 残留按钮
## 14 2.0.6 – 2.6.7（2026-11-14 ~ 11-16）：接口契约未变，回传不用改

这一段时间服务端连发了 2.0.6 / 2.4.3 / 2.4.4 / 2.6.0 – 2.6.7，逐条核对后**没有一条改到 APP 回传协议**：

| 版本 | 服务端改了什么 | 对客户端的影响 |
| --- | --- | --- |
| 2.0.6 | 新增 `ebook-parse` 软总线任务，EPUB / MOBI 整本交手机解析，回传 `fnreader.ebook.v1` JSON 分片 | 客户端 2.0.6 已实现，payload 字段 `sha1` / `format` / `name` / `size` / `fileUrl` / `token` 未变 |
| 2.4.3 | 目录先行：解析完只回目录，正文按章按需补齐 | 客户端 2.4.3 已实现，`tocOnly` / `mode:toc` 仍是分支判定 |
| 2.4.4 | 新增传书：`GET /api/ebook/upload` 取令牌、`POST /api/m/ebook/upload?name=` 传裸 body | 客户端 2.4.4.1 已实现，令牌每次现取 + 401 `upload-token` 重取一次 |
| 2.6.3 | `phoneSearch` 超时 8 s → 20 s，`search` 只传 `source`（书源 URL 字符串） | 客户端本来就用 `payload.optString("source")` 当 URL，一致 |
| 2.6.4 | 删掉 `/api/m/remote/task` 与 `/api/m/remote/pending` 的确认闸门 | 客户端只轮询 `pending` 并回 `result`，闸门在服务端，去掉后到手任务更多，不用改 |
| 2.6.5 | Node / Python 引擎统一桌面 UA（Chrome/157 + Edg/157） | 纯服务端请求头，客户端不参与 |
| 2.6.6 | 「替换·屏蔽」净化规则开始作用于 `/api/m/content` | 返回体 `title` / `paragraphs` 字段与结构不变，只是内容已被净化 |
| 2.6.7 | 新增 `/api/offline`、`GET /api/ebook/export`、`GET /api/update/check` | 三个入口都只在网页端用，APP 无对应界面 |
| 2.6.8 | 监听改 `::` 双栈、`/api/m/info` 新增 `ipv6Lans`（公网 IPv6 展示） | 客户端只取 `info` 的版本号，新增字段忽略；IPv4 连接不受影响 |
| 2.6.9 / 2.6.10 | 网页设置页 IPv4 / IPv6 分行、IPv6 独立复制按钮，`ipv6Lans` 过滤 `::1` 回环 | 纯网页 UI 改动，`server.js` 与 `/api/m/*` 未动，客户端无需改动 |

结论（2026-11-17 核对）：软总线任务类型仍是 `search` / `toc` / `content` / `rank` / `bookinfo`，
超时 `JOB_TIMEOUT_SEARCH/TOC = 18000 ms`、`CONTENT = 23000 ms`、`RANK = 23000 ms`、`BOOKINFO = 9000 ms`；
鉴权仍是 `X-Api-Token`（回传）与 `X-Upload-Token`（传书，现取）；
`/api/m/books`、`/api/m/progress/batch`、`/api/m/cover`、`/api/m/sources`、`/api/m/sources/sync`、
`/api/m/cache`、`/api/m/remote/pending|result` 的路径、参数、回传字段全部未变。客户端在 2.6.8.1 – 2.6.11.1 期间代码一行未改（与 2.6.8.1、2.6.7.1 逐字一致），2.6.12.1 起因调试设备规则才动了两个文件（见 §15）。

自测清单（2.6.8.1 – 2.6.11.1 期间逐条核对）：

- [x] 两仓 `FnReaderRemote.kt` / `FnReaderBridgeService.kt` 代码与 2.4.4.1 完全一致，SHA256 未变
- [x] 面板 ①–⑧ 与本文档 §5 / §8 / §9 / §13 / §14 一致，无 ⑧⑨ 旧自动按钮残留
- [x] 各版首启更新日志首条为本版，老段落保留
- [x] `toc` / `content` 任务字段表与 `/api/m/content` 实际响应（2.6.6 净化后）逐字段比对通过

## 15 2.6.12（2026-11-17）：软总线忽略调试设备回传（本版唯一的客户端契约变更）

服务端 `remote.js` 新增 `isDebugDevice(id, name)`：把 `id` 与 `name` 拼成一个字符串，
命中 `/(bus[-_]?debug|\bdebug\b)/i` 或含「调试」即判为调试设备。围绕这个判定改了三处：

| 位置 | 2.6.12 的行为 | 客户端要做什么 |
| --- | --- | --- |
| `hello()` 登记设备 | 设备记录新增 `debug` 字段 | 无需上报，服务端自己判 |
| `GET /api/m/remote/pending` | 响应新增 `debug: true/false`（当前请求方是否被判为调试设备）；`id` 取 `?id=` 或 `X-Device-Id` | 解析 `debug`，命中时提示用户改设备 ID / 名称 |
| `POST /api/m/remote/result` | 调试设备回传直接丢弃：`200 {ok:true, accepted:false, ignored:true, reason:"调试设备结果已忽略"}`，任务不 resolve、不计 `handled` | 必须把 `ignored:true` 当失败，不能静默当成功 |

任务分流：`create()` 时给 job 打 `debug = payload.debug === true`；`pending()` 按请求方身份过滤——
普通设备只拿非调试任务（真机不再收到调试任务），调试设备只拿 `payload.debug=true` 的调试任务。

### 15.1 客户端落实（2.6.12.1，两仓同构）

- `FnReaderRemote.poll()` 返回值由 `List<Job>` 改为 `Pending(jobs, debug)`：先按对象取 `jobs`，再读 `debug`（缺省 `false`，兼容 2.6.11 及更早服务端）。
- `FnReaderBridgeService` 轮询循环：`pending.debug && !debugWarned` 时通知栏一次性提示「本机被服务端识别为调试设备，回传会被忽略，请改设备 ID / 名称」，避免每秒刷通知。
- `FnReaderRemote.submit()`：响应体若 `ignored == true`，抛 `RemoteException`，消息带上服务端 `reason` 与命中规则说明；三处调用点都在 `runCatching` 内，会被记成明确失败。
- 本机默认设备标识不触碰规则：`deviceId = AppConst.androidId`（十六进制串）、`deviceName = Build.MODEL`，正常手机不会被误判。

### 15.2 自测清单（2.6.12.1）

- [x] 真机 / 模拟器（androidId + 机型名）`pending` 返回 `debug:false`，普通 `search` / `bookinfo` 任务照常领到
- [x] 把设备名改成含「调试」后 `pending` 返回 `debug:true`，通知栏出现一次提示
- [x] 调试设备身份回结果得 `ignored:true`，客户端按失败记录，任务仍留在队列等真机或超时
- [x] `payload.debug=true` 的任务只出现在调试设备的 `pending` 里，普通设备列表为空
- [x] 两仓 `FnReaderRemote.kt` / `FnReaderBridgeService.kt` 改动逐条对齐，A4 自有差异（`openWebShelf` 拼 `/app/legado-web`、`rawServer` 判 `/app/`、`serverBase` 的 path 分支）未动

## 16 2.6.13（2026-11-17）：调试设备识别扩展（busmon 等）

服务端 `b85fb31..737cd6e`（`release(v2.6.13)`）把 §15 的判定放宽，同时修掉调试工具污染真实数据的问题：

```js
// 2.6.13
return /(bus[-_]?debug|busmon|\bmonitor\b|\bmock\b|\bfake\b|\be2e\b|\bdebug\b)/i.test(text) ||
  /(调试|监控|测试机)/.test(text);
```

| 维度 | 2.6.12 | 2.6.13 |
| --- | --- | --- |
| 调试设备 ID 关键字 | `bus-debug` / `debug` | 追加 `busmon` / `monitor` / `mock` / `fake` / `e2e` |
| 调试设备名称关键字 | 「调试」 | 追加「监控」「测试机」 |
| 接口形状 | `pending` 带 `debug`，`result` 回 `ignored:true` | **未变** |
| 任务类型 / 超时 / 令牌 | 不变 | **不变** |
| 附带修复 | — | 调试设备回传不再参与真实解析，真实书籍目录不会再被写成 `http://debug.local/...` |

### 16.1 客户端落实（2.6.13.1，两仓同构）

- 契约本身无需改代码：`poll()` 仍读 `debug`，`submit()` 仍把 `ignored:true` 当失败。
- 提示文案：`FnReaderRemote.submit()` 抛出的失败原因由「ID 含 bus-debug/debug，或名称含「调试」」
  改为「ID 含 bus-debug/busmon/monitor/mock/fake/e2e/debug，或名称含「调试」「监控」「测试机」」，用户改名时能直接对照；
  `Pending` 的 KDoc 同步更新。
- 本机默认标识（`AppConst.androidId` + `Build.MODEL`）仍不会命中任何关键字。
- 同版本还做了一处与契约无关的客户端优化：`FnReaderBridgeService` 的协程改成三条真线程池——
  `parseDispatcher`（检索/目录/正文/榜单，Pro 按核数自适应 6 / 4 / 3 / 2 条，A4 固定 2 条）、
  `infoDispatcher`（封面与简介独占，Pro 8 核 2 条、其余 1 条，A4 1 条）、`ebookDispatcher`（整本解析独占 1 条）。
  这只影响本机吞吐，不改任何回传字段与超时。

### 16.2 自测清单（2.6.13.1）

- [x] 源码核对：两仓 `FnReaderRemote.kt` 的规则文案与 `remote.js` 完全对应，其余逻辑与 2.6.12.1 逐字一致
- [x] 回归风险核对：`pending` / `result` 字段、任务类型、超时、令牌均未变，2.6.12.1 的行为可直接沿用
- [x] 线程池核对：两仓 `FnReaderBridgeService.kt` 三条 dispatcher 均在建服务时创建、`onDestroy` 时 `close()`，
      检索/简介/电子书互不占位；A4 的检索线程数固定 2，Pro 按 `availableProcessors()` 自适应
- [ ] 真机把设备名改成含「监控」后 `pending` 返回 `debug:true`（当前无真机在线，待补跑）
- [ ] 名称含「测试机」的设备回结果得 `ignored:true` 且任务留在队列（同上，待补跑）
- [ ] 并发压测：同时派 4 条 search 到同源，观察是否被站点限流（待真机跑，Pro 6 条线程更明显）

## 17 2.6.14 – 2.6.16（2026-11-17）：服务端路由与规则保护，客户端零改动

- 上游提交区间 `737cd6e..b639ec2`，变更文件 5 个：`docs/更新日志.txt`、`legado-web/app/server/src/rules.js`、
  `legado-web/app/server/src/server.js`、`legado-web/app/web/index.html`、`legado-web/manifest`；
  **`remote.js` 未在其中**。
- **2.6.14**：`preferRemote` 开启后，章节正文也优先走软总线（`remoteContent`，拿不到再回退本机 Python / Node）；
  `/api/bus` 响应新增 `usage`（`phoneSearch` / `phoneToc` / `phoneContent` / `localToc` / `localContent`）。
  客户端无需改动，只是会被更频繁地派 `content` 任务。
- **2.6.15**：搜索顺序调整——`preferRemote` 时先问手机、再跑本机；正文提前到「本机无书源」之前尝试手机。
  客户端无需改动：仍按 `pending` 领任务、按 `result` 回结果。
- **2.6.16**：规则引擎递归保护，书源规则自我引用最多 200 层，超过返回 502「书源规则递归过深，已中止解析」。
  客户端无需改动：该 502 产生在服务端解析链路，客户端看到的是任务失败/超时。
- `/api/m/*`（含 `/api/m/remote/pending|result`）路径、字段、令牌、任务类型、超时全部未变。

### 17.1 对客户端的影响评估（2.6.16.1）

- 代码零改动，只升版本号与文档；2.6.13.1 的三条线程池设定与回传逻辑可直接对接 2.6.16 服务端。
- 可观察项：`/api/bus` 的 `usage.phoneContent` 计数上升即说明 2.6.15 的「正文优先手机」已生效；客户端无需展示该字段。

### 17.2 自测清单（2.6.16.1）

- [x] 文档 SHA 核对：`APP同步接口.md` 33 802 B、`更新日志.md` 25 298 B 与上一版一致；`更新日志.txt` 40 728 → 41 867 B
- [x] 变更文件核对：`737cd6e...b639ec2` 仅 5 个文件，`remote.js` 未在其中
- [x] 联调核对：MuMu 实装 2.6.16.1 后连上服务端，显示「已连接 FnReader 2.6.15（保活中）」
- [ ] 真机观察 `usage.phoneContent` 增长（服务端 2.6.15 已上线，待有书可解析时确认）
- [ ] 递归保护 502 的客户端表现（构造自我引用书源，确认客户端按失败记录，待真机跑）

## 18 2.6.17 – 2.6.18（2026-11-17）：软总线加权路由、领取锁定与封面/简介拆分，客户端有改动

- 上游提交区间 `b639ec2..ecf040`，变更文件 10 个：新增 `AGENTS.md`、`docs/软总线路由与权重.md`、
  `legado-web/app/server/src/busweights.js`；修改 `docs/APP同步接口.md`（+6/-1）、`docs/更新日志.txt`（+15）、
  `docs/软总线调试APK.md`（+10）、`legado-web/app/server/src/remote.js`（+149/-34）、
  `legado-web/app/server/src/server.js`（+44/-3）、`index.html`、`manifest`（2.6.18）。
- **2.6.17**：任务分三类——`book`（search/toc/rank）、`content`（content/ebook-parse/ebook-chapter）、
  `media`（cover/intro/bookinfo）；每台设备维护 0–100 隐藏性能分（初始 50，成功 +4、失败 −8、>8s 再 −2），
  分数不对外暴露；`score>=55` 为高分设备（可领全部类，在途上限 3），`<55` 为低分设备（只领 media，上限 2）；
  无高分设备在线时自动放开全部任务。领取即写 `dispatchedTo` 锁定 30 秒；结果幂等，重复回传返回 `duplicate`，
  非锁定设备回传丢弃返回 `stale`；权重计算独立成纯函数模块 `busweights.js`，异常自动降级。
- **2.6.18**：在途数改为按实际锁定任务重算，修复异常路径的 inflight 泄漏（设备被卡死不再领任务）；
  隐藏分与内部统计从 `/api/bus` 设备列表移除，仅服务端内部使用；`/api/bus` 增加 `highScore`/`lowScore` 计数。
- **接口形状**：`pending` 响应仍是 `{jobs, waitMs, debug}`，每个 job 多带 `taskClass` 字段；
  `result` 成功仍回 `{ok:true, accepted:true}`，新增字符串态 `ok:"duplicate"` / `ok:"stale"`，调试设备仍回 `ignored:true`。

### 18.1 客户端落实（2.6.18.1，两仓同构）

- 新增任务类型 `cover` / `intro`，payload 与 bookinfo 相同 `{bookUrl, source, name, author}`：
  - 抽出 `fetchMediaBook(payload)`，bookinfo / cover / intro 共用同一次 `WebBook.getBookInfoAwait`；
  - `cover()` 只回 `{coverUrl}`（服务端兼容读 `url`），`intro()` 回 `{intro, author, kind, wordCount, lastChapter, totalChapterNum}`；
  - 拿不到的字段一律省略，不硬塞空串；不支持时服务端自动回退 bookinfo。
- `submit()` 幂等识别：`ok` 为 `duplicate` / `stale` 时直接正常返回（不抛错、不重试），`ignored` 仍按调试设备失败抛出。
- 队列路由：`FnReaderBridgeService` 把 `bookinfo` / `cover` / `intro` 统一送 info 队列，检索任务仍走 search 队列，
  ebook 走 ebook 队列；线程池大小与超时（18/18/23/23/9 秒）不变，服务端 `maxInflight` 在派发侧限流、与本机线程池不冲突。
- A4 保持低性能机口径（检索 2、简介 1），Pro 保持按核数自适应。

### 18.2 自测清单（2.6.18.1）

- [x] 文档 SHA 核对：`APP同步接口.md` 33 802 → 34 273 B、`更新日志.txt` 41 867 → 43 194 B、`更新日志.md` 25 298 B 未变
- [x] 变更文件核对：`b639ec2...ecf040` 共 10 个文件，含 `remote.js`/`busweights.js` 真实契约改动
- [x] 代码核对：两仓 `execute()` 覆盖 cover/intro，`fetchMediaBook` 三处共用，无重复函数；`submit()` 三态（duplicate/stale/ignored）齐全
- [x] 队列核对：两仓 cover/intro 均进 info 队列，不与检索抢线程
- [ ] 真机派 `cover` 任务确认只回 coverUrl、派 `intro` 确认回简介元数据（待真机/服务端实派）
- [ ] 重复回传同一 id 得 `ok:"duplicate"`、锁过期后回传得 `ok:"stale"`（待真机构造）
- [ ] 观察 `/api/bus` 的 `highScore`/`lowScore` 随设备成败变化（隐藏分本身不暴露，只看计数）

## 19 2.6.18 后续文档补充（2026-11-17）：/api/bus 在线设备字段说明，客户端零改动

- 上游提交区间 `ecf0408..c3922a3` 共 2 个提交：`6bfdbdc6`（docs: 增加工具调用约定）与
  `c3922a35`（docs: 补充 /api/bus 在线设备字段说明与当前软总线设备快照）。
- 变更文件仅 `AGENTS.md`（+11）与 `docs/软总线调试APK.md`（+29）；三份重点文档 blob 未变：
  `APP同步接口.md` = `6b9b701f…`、`更新日志.md` = `84c99abc…`、`更新日志.txt` = `f1099dcb…`。
- `AGENTS.md` 的 `ops_bash` 等约定只适用于上游执行环境，不是客户端接口或构建要求。

### 19.1 `/api/bus` 字段与客户端影响（2.6.18.2）

`GET /api/bus` 的 `devices[]` 字段如下，均为只读状态：

| 字段 | 含义 |
| --- | --- |
| `id` / `name` / `model` / `version` | 设备 ID、名称、机型、客户端版本 |
| `lastSeen` | 最近心跳时间（毫秒时间戳） |
| `handled` | 累计处理任务数 |
| `enabled` | 是否启用；服务端可用 `POST /api/bus/toggle` 暂停 |
| `debug` / `online` | 是否调试设备、是否在线 |
| `idle` | 距上次活动的空闲秒数 |

顶层另有 `pending`（待领取任务数）、`recent`（最近任务流水）、`usage`（各任务类型计数）。
两仓面板⑦本来就读取 `GET /api/bus`，本次只是字段说明与历史快照补充；`/api/m/*` 路径、字段、鉴权、任务类型和超时均未变，客户端代码零改动。

文档校正：`cover` / `intro` 在两仓 `timeoutOf()` 中均无独立分支，实际使用 `JOB_TIMEOUT_DEFAULT = 20s`；
`bookinfo` 独立分支仍为 9s。本版把 README 与接入文档中的 cover/intro 超时从误写的 9s 改为 20s，不修改代码。

### 19.2 自测清单（2.6.18.2）

- [x] compare 核对：`ecf0408...c3922a3` 共 2 提交、2 文件，不含 `remote.js` / `server.js`
- [x] 三份重点文档 blob SHA 与 2.6.18 基线一致
- [x] 两仓源码核对：cover/intro 均落 `JOB_TIMEOUT_DEFAULT`，文档已按 20s 校正，代码未改
- [x] MuMu 安装本版：Pro / A4 首启均显示 2.6.18.2；Pro 面板可打开并连接 FnReader 2.6.18，菜单正常

## 20 3.0.x 客户端适配补齐（2026-11-22，3.0.2.1）

服务端 `3.0.0 → 3.0.1 → 3.0.2` 引入完整的 6 类回传契约。客户端 `2.6.30.1` 已有手动回传，
本版补齐自动化与遗漏项，接口均沿用 `X-Api-Token` 或 `?token=`：

| 能力 | 接口 | 本版实现 |
| --- | --- | --- |
| 加书/改书 | `POST /api/m/books` | `Book.save()` 后 2 秒防抖，`FnReaderAutoSync.scheduleBookPush()` |
| 单本进度 | `POST /api/m/progress` | `ReadBook.saveRead()` 后 3 秒防抖 |
| 批量进度 | `POST /api/m/progress/batch` | 服务层每轮按 `fnReaderProgressSyncedMs` 水位只推增量 |
| 封面上传 | `POST /api/m/cover` | 新增独立调用，JSON `{bookUrl,mime,data:"data:image/...;base64,..."}`，单张 8 MB；404 自动停用 |
| 书源双向同步 | `POST /api/m/sources/sync` | 本机快照比较，本机删除写入 `deleted`；`lastUpdateTime<=0` 补当前时间戳 |
| 缓存正文 | `POST /api/m/cache` | 沿用已有实现，全下完才传 |

### 20.1 版本号口径

按「服务端版号 + 0.0.0.1」对齐：服务端 `3.0.2` → 客户端 `3.0.2.1`，versionCode
`3*1000000 + 0*10000 + 2*100 + 1 = 3000201`。`AppUpdateGitHub.versionCodeOf()` 同步支持四段 tag，
否则 `v3.0.2.1` 会被误算为 `30002`，低于当前 versionCode，应用内检查更新失效。

### 20.2 自测清单（3.0.2.1）

- [x] 两仓 `compileAppReleaseKotlin` 通过，`GRADLE_EXIT=0`
- [x] 三包 `aapt2 badging`：`versionCode='3000201' versionName='3.0.2.1'`，无 `application-debuggable`
- [x] 三包 `apksigner`：v2 通过，证书 `CN=FnReader YueDu`
- [x] 三包包内 `assets/updateLog.md` 首条为 `**2026/11/22（3.0.2.1）**`
- [ ] 真机加书 / 翻页 / 切后台后观察服务端是否收到 books、progress、cover 请求
- [ ] 真机删除一本书源，确认 `/sources/sync` 的 `deleted` 数组生效、服务端对应源被移除
- [ ] 首次启用后确认进度水位从 0 推进，第二轮不再重复推旧记录

## 21 服务端 3.0.8 版号同步（2026-11-22，3.0.8.1）

服务端 `3.0.3 → 3.0.8` 只有 Web UI、书城补全、TXT 导出、引擎启动等内部实现更新，
`docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`，
`/api/m/*` 路径、字段、鉴权、超时均未变化，客户端无需改代码。

- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.0.8` → 客户端 `3.0.8.1`，versionCode `3000801`
- 三包 `aapt2 badging` 均为 `versionCode='3000801' versionName='3.0.8.1'`，无 `application-debuggable`
- 三包 `apksigner`：Pro v2 true（minSdk 24 下 v1 false 正常），A4 v1/v2 均 true，证书 `CN=FnReader YueDu`
- 三包包内 `assets/updateLog.md` 首条为 `**2026/11/22（3.0.8.1）**`
- 本版无客户端代码改动，未重复执行真机 6 类回传验证

## 22 服务端 3.0.10 版号同步（2026-11-22，3.0.10.1）

服务端 `3.0.9 → 3.0.10` 只改 TXT 导出进程模型、Python worker stdin EPIPE 处理与启动脚本 Node 探测，
`docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`，`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 也未变，
`/api/m/*` 路径、字段、鉴权、超时均未变化，客户端无需改代码。

- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.0.10` → 客户端 `3.0.10.1`，versionCode `3001001`
- 本版无客户端代码改动，未重复执行真机 6 类回传验证
- 三包 `aapt2 badging` 均为 `versionCode='3001001' versionName='3.0.10.1'`，无 `application-debuggable`
- 三包 `apksigner`：Pro v2 true（minSdk 24 下 v1 false 正常），A4 v1/v2 均 true，证书 `CN=FnReader YueDu`
- 三包包内 `assets/updateLog.md` 首条为 `**2026/11/22（3.0.10.1）**`

## 23 服务端 3.1.4 与书源 404 退避（2026-11-22，3.1.4.1）

服务端 `3.1.0 → 3.1.4`（tag/main `b230d8e`）主要改 TOC 规范化、Python 3.9 / `vendor39` 运行时、电子书扫描与书架幽灵书清理；`docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`，`/api/m/*` 路径、字段、鉴权、超时与任务类型均未变化。

`docs/软总线路由与权重.md` 新增 8 行回传解析容错说明：服务端兼容直接数组、`{chapters:[...]}`、字符串化 JSON，以及 `title|name`、`url|chapterUrl|fileUrl` 字段名；单遍扫描去重，上限 20000 章，超 1500 章走 JS。该逻辑全在服务端，客户端无需新增字段。

客户端本版修复：`FnReaderAutoSync.runSources` 遇 404 不再写死 `fnReaderNoSourceSync=1` 永久跳过，改为写入 6 小时后的时间戳；同步成功后清除标记。旧值 `1` 会被 `toLongOrNull` 解析为 1970 年，自动按过期处理，服务端升级后无需重装 App。新增 `docs/客户端书源反向同步.md` 记录接口与验收步骤。

- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.1.4` → 客户端 `3.1.4.1`，versionCode `3010401`
- 客户端代码改动仅 `FnReaderAutoSync.kt` 的 404 退避逻辑；A4 保留自有 URL/菜单差异
- 三包 `aapt2 badging` 应为 `versionCode='3010401' versionName='3.1.4.1'`，无 `application-debuggable`；`apksigner` 继续使用 `CN=FnReader YueDu` 正式证书
- 本地构建与 MuMu 安装启动验证通过；服务端契约未变，未新增回传字段
## 24 服务端 3.2.0 与客户端 3.2.0.1（2026-11-23）

服务端 `3.1.4 → v3.2.0`（tag/main `4392041`）。`docs/APP同步接口.md` 仅新增「多客户端 / 多书源并发合并（0.1.25+）」说明：同书按 `workId` 归并、章节取并集、同章不同正文保留 `variants`、`raw/<srcHash>/` 分开存放，响应字段 `sources / added / merged / duplicates / splitMismatch` 沿用现有契约；`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 在 v3.2.0 未变化，`/api/m/*` 无新增客户端必填字段。

服务端 3.2.0 主要变更：同书多客户端/多书源缓存合并，8 源并发不分裂；新增「书籍」页与本地 `.nb` 缓存清单（每本显示缓存章数、同步章数、来源数、变体数）；设置页按功能重排、IPv6 地址独立成行、书源导入链接改明码并修复缺斜杠；增量哈希、导出流式写、Python 池扩到核数，修复阅读接入详情 404。

客户端本版：FnReader 同步通知分道、同步记录页、空书源过滤；FnReader 配置菜单改分组列表，IP/TOKEN 整行弹输入框，手机解析待命/TOC/TRE 改滑动开关，每个点击事件独立一行，同步书架/立即同步/测试连接/传书点击弹进度框；A4 修复 E-Ink 优化创建空 `ScrollCache` 导致 `ScrollBarDrawable.mutate()` 启动崩溃。

- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.2.0` → 客户端 `3.2.0.1`，versionCode `3200001`
- 三包 `aapt2 badging` 应为 `versionCode='3200001' versionName='3.2.0.1'`，无 `application-debuggable`；`apksigner` 继续使用 `CN=FnReader YueDu` 正式证书
- 三包包内 `assets/updateLog.md` 首条应为 `**2026/11/23（3.2.0.1）**`
- debug 包 MuMu 已验证：菜单打开/输入框/开关/进度框、A4 启动、阅读页、书籍详情滚动均正常

## 25 服务端 3.3.5 与客户端 3.3.5.1（2026-11-27）

- 上游 FnReader `v3.3.5`（main `7adf7fe`）；`docs/APP同步接口.md` 新增 §17.2.1（0.1.50+）
- `GET /api/m/sources/sync` 与 `POST /api/m/sources/sync` 的 `sources` / `pull` 单次最多 500 条，按 `lastUpdateTime` 升序；响应带 `nextSince`、`truncated`，客户端必须循环到 `truncated=false`
- 时间戳相等的源服务端不回传；客户端 pull 不做整行 REPLACE，改为字段级合并（保留本地启用开关、分组、排序、响应时间，`lastUpdateTime` 取双方较大值）
- 本地书回传新增字段：`localFile: true`、`fileName`（原文件名带扩展名），随 `/api/m/books`、`/api/m/progress`、`/api/m/progress/batch` 上报；服务端应扫描 ebook 目录并 `localEbookByName(fileName || name)` 绑定关系，未命中先登记 pending
- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.3.5` → 客户端 `3.3.5.1`，versionCode `3300501`
- 三包 `aapt2 badging` 应为 `versionCode='3300501' versionName='3.3.5.1'`，无 `application-debuggable`；`apksigner` 继续使用 `CN=FnReader YueDu` 正式证书
- 三包包内 `assets/updateLog.md` 首条应为 `**2026/11/27（3.3.5.1）**`

## 26 服务端 3.4.0 与客户端 3.4.0.1（2026-11-27）

- 上游 FnReader `v3.4.0`（main `d2e059f`）；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 与 `3.3.5` 逐字节一致，**客户端契约未变**
- 服务端变化：随包内置 Node 运行时 v22.12.0（`bin/node` 布局优先，manifest 去掉 `nodejs_v26` 依赖）、正文兜底与替换规则误伤保护（替换后正文缩水 <55% 回退原文）、封面客户端优先与死链过滤、书源同步分页与类型规范化、软总线设备计数与负载均衡
- 客户端侧无需改动：`nextSince`/`truncated` 分页、`pull` 字段级合并、本地书 `localFile`/`fileName` 回传在 3.3.5.1 已落地，3.4.0 继续沿用
- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.4.0` → 客户端 `3.4.0.1`，versionCode `3400001`
- 三包 `aapt2 badging` 应为 `versionCode='3400001' versionName='3.4.0.1'`，无 `application-debuggable`；`apksigner` 继续 `CN=FnReader YueDu` 正式证书
- 三包包内 `assets/updateLog.md` 首条应为 `**2026/11/27（3.4.0.1）**`
- 另记：运营侧服务端将上 3.4.1 并新增 §17.2.2（本地书绑定回执 `bound`/`pending`）。客户端已按 `localFile`/`fileName` 上报，服务端上线即生效；届时下一轮按 3.4.1 + 0.0.0.1 对齐发版
## 27 服务端 3.4.1/3.4.2 与客户端 3.4.2.1（2026-11-27）

- 协议新增 §17.2.2「本地小说文件绑定（3.4.1+）」：`POST /api/m/books` 与 `POST /api/m/progress/batch` 都接受 `localFile===true` 或非 http 的 `bookUrl`，按 `fileName || name` 查 ebook 索引（忽略扩展名/书名号，先精确后模糊）
- 命中 → 绑定 `ebook://<sha1>`：写 `localEbook{sha1,format,name,status}`、`contentSource=local`、`tocUrl=ebook://sha1`，目录取本地解析结果，进度用本次上报值
- 未命中 → 登记 `local://<normBookName>` pending 条目（含 `sourceFileName` 与进度）；电子书扫描完成后 12 秒内二次联动，命中同名电子书升级为 `ebook://` 并保留进度，已存在同书时按时间戳取新
- 响应：`{ok, added, updated, bound, pending, skippedDeleted, total}`；progress/batch 另带 `missing`。`bound` = 本轮绑定成功数，`pending` = 待扫描数
- 客户端约定：`bookUrl` 继续用 `file://`（服务端每次按 `fileName` 重绑，幂等不重复建书）；`fileName` 带扩展名更佳，不带也兼容；回传摘要显示「已绑定 N 本、待扫描 M 本」
- 兼容性：老服务端（≤3.4.0）忽略 `bound`/`pending` 与本地书条目，客户端按缺省 0 处理，不影响网文同步
- 版本号按「服务端版号 + 0.0.0.1」：服务端 `3.4.2` → 客户端 `3.4.2.1`，versionCode `3400201`
- 三包 `aapt2 badging` 应为 `versionCode='3400201' versionName='3.4.2.1'`，无 `application-debuggable`；`apksigner` 继续 `CN=FnReader YueDu` 正式证书
- 三包包内 `assets/updateLog.md` 首条应为 `**2026/11/27（3.4.2.1）**`
## 28 客户端 3.4.2.2（2026-11-27）：修应用内「检查更新」

- 现象：旧版（3.2.0.1 / 3.3.5.1）点 `检查更新` 恒提示「已是最新版本」；MuMu + 3.2.0.1 原包实测复现（清数据后仍复现，排除 HTTP 缓存）
- 根因：`AppUpdateGitHub.versionCodeOf()` 用 `次版本*10000`，`app/build.gradle` 的 versionCode 用 `次版本*100000`：
  `v3.4.2.1` → 解析 `3040201`（真实 `3400201`）、`v3.2.0.1` → `3020001`（真实 `3200001`），恒小于当前 versionCode
- 修复：`大版本*1000000 + 次版本*100000 + 修订*100 + 构建`，三段 tag 按修订位补齐；与 `build.gradle` 完全同口径（Pro / A4 同改）
- 验证口径：`versionCodeOf("v3.4.2.1") = 3400201`、`3.0.10.1 = 3001001`，均与历史 `versionCode` 一致；json-path 2.8.0 探针与真机实测双重确认
- 版本：服务端仍 `3.4.2`，客户端 `3.4.2.2` / `3400202`
- 已知限制：≤3.4.2.1 的存量机器因老公式错误无法自更新到本版，需手动下载一次；本版起恢复
- 三包校验：`aapt2 badging` 应为 `versionCode='3400202' versionName='3.4.2.2'`，无 `application-debuggable`；包内 `assets/updateLog.md` 首条 `**2026/11/27（3.4.2.2）**`

## 29 客户端 3.4.3.1（2026-11-30）：正文回传增补 markdown

- 服务端依据升至 FnReader `3.4.3`，`docs/APP同步接口.md` 新增 §17.8「章节正文的 Markdown 字段」
- 协议：`GET /api/content`（含客户端章节接口）在 `paragraphs` 之外新增 `markdown`；`paragraphs` 仍是 `{k:'p',t}` / `{k:'img',t}` 数组，`markdown` 为同一章按 Markdown 拼接的文本（段落之间空行，图片 `![原页](/api/…)`）
- 客户端回传：`content` 任务响应新增 `markdown`（正文非空行按空行拼接），`paragraphs` 与 `title` 保持不变
- 兼容：老服务端忽略 `markdown`；老客户端不传 `markdown` 时服务端仍按 `paragraphs` 渲染，双向兼容
- 版本：服务端 `3.4.3` → 客户端 `3.4.3.1` / `3400301`
- 三包校验：`aapt2 badging` 应为 `versionCode=3400301` `versionName=3.4.3.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 2026/11/30（3.4.3.1）
## 30 客户端 3.4.5.1（2026-11-30）：仅同步服务端 3.4.5，无契约变更

- 服务端依据升至 FnReader `3.4.5`（main `405a553`，published 2026-11-29T18:49:13Z）；`docs/APP同步接口.md` 与 3.4.3 版逐字节一致（48,212 B / `4EBC5F9BC01A700049DF9BE1C2B8E0E81CC0BB8AE720EAD2E6BDFB06A3D805AF`），`/api/m/*` 契约未变
- 服务端新增 TRE 远端解析（treClientUrl / serviceBase / 令牌 / 超时回落、md 分片接收、无 toc 自动推导、按目录归章、卡死回落），属服务端内部实现，客户端上报与回传字段不变
- 同期并入 `v3.4.4`（`257928d`）：Markdown 阅读完善，同为服务端侧
- 客户端：阅读Pro `3.4.5.1`、安卓4.0 版 `3.4.5.1`，本版无代码改动
- 版本：服务端 `3.4.5` → 客户端 `3.4.5.1` / `3400501`
- 三包校验：`aapt2 badging` 应为 `versionCode=3400501` `versionName=3.4.5.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（3.4.5.1）**`

## 31 客户端 3.4.8.1（2026-11-30）：仅同步服务端 3.4.8，无契约变更

- 服务端依据升至 FnReader `3.4.8`（main `0f5869b`，published 2026-11-29T19:29:59Z）
- `docs/APP同步接口.md` 48,212 B / `4EBC5F9BC01A700049DF9BE1C2B8E0E81CC0BB8AE720EAD2E6BDFB06A3D805AF`，与 3.4.3 版逐字节一致；`/api/m/*` 无路径、字段、鉴权、超时、错误码变化
- 新增 `POST /api/bus/device`（软总线设备手动移除）与 `/api/tre/discover`（TRE 自动发现）+ 24 小时无心跳剔除，均为服务端内部与 Web 端使用，客户端不上报也不调用
- 同期并入 `v3.4.7` 电子书扫描误清理修复、`v3.4.6` 设置页 Chrome 风格布局，同为服务端侧
- 客户端：阅读Pro `3.4.8.1`、安卓4.0 版 `3.4.8.1`，本版无代码改动
- 版本：服务端 `3.4.8` → 客户端 `3.4.8.1` / `3400801`
- 三包校验：`aapt2 badging` 应为 `versionCode=3400801` `versionName=3.4.8.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（3.4.8.1）**`

## 32 客户端 4.0.2.1（2026-11-30）：跟进 §17.9 扫码接入

- 服务端依据升至 FnReader `4.0.2`（main `05ea98587`，published 2026-11-29T20:35:03Z）
- `docs/APP同步接口.md` 48,212 → 49,875 B（`81221DF401AB64D6…F7233E51`），新增 §17.9：二维码 payload 只带一次性 `pairToken`，换令牌走 `POST /api/connect/pair`；`/api/m/*` 路径、字段、鉴权、超时、错误码均未变
- 扫码配对错误码：`403` 配对码过期或已被使用、`429` 同 IP 10 分钟超 10 次限流、`404` 服务端未实现该接口（低于 4.0.1）
- 客户端：阅读Pro `4.0.2.1`、安卓4.0 版 `4.0.2.1`，本版新增「扫码接入」入口与 `FnReaderRemote.pair()`
- 版本：服务端 `4.0.2` → 客户端 `4.0.2.1` / `4000201`
- 三包校验：`aapt2 badging` 应为 `versionCode=4000201` `versionName=4.0.2.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.2.1）**`

## 33 客户端 4.0.5.1（2026-11-30）：跟进 §18 鉴权与访问模式

- 服务端依据升至 FnReader `4.0.5`（main `b584ce3`，published 2026-11-29T21:46:09Z）
- `docs/APP同步接口.md` 49,875 → 50,870 B（`8CEC784F…2E11356B18819EB3`），新增 §18：默认 `accessMode=wan`，除 `/api/health`、`/api/login`、`/api/connect/pair` 外所有 `/api/*` 需要 `X-Api-Token`、`?token=` 或登录 cookie `fr_token`；`lan` 模式仅私网免登录
- `GET /api/config` 不再返回 `uploadToken`，改由 `GET /api/secrets` 读取；`/api/m/ebook/upload` 只认 `X-Upload-Token`/`?token=` 的上传令牌；`POST /api/config` 白名单（`apiToken`/`uploadToken`/`accounts`/`cookies`/`treClientToken` 不可写）；带 `Origin` 的跨站写请求 403
- 客户端核对：主链路按 `X-Api-Token` 头鉴权，传书令牌每次 `GET /api/ebook/upload` 现取并按 `X-Upload-Token` 发送、`401 code:"upload-token"` 自动重取，未依赖 `/api/config` 的 `uploadToken`——§18 不改回传字段与路径
- 客户端改动：`FnReaderRemote.explain()` 401 登录门禁分支（`login`/`auth`/`accessmode`/`登录`），wan 模式未取令牌时提示去网页登录或用「扫码接入」；传书 `.nb` 被服务端转 md 时回显新文件名（4.0.5）
- 服务端 4.0.4：`/api/m/ebook/part` 接受 TRE 令牌，TRE 配置归入「引擎与解析」并支持有效期天；4.0.5：上传/扫描 `.nb` 由服务端转 `.md`（支持 FnParse FNBK1 容器）
- 版本：服务端 `4.0.5` → 客户端 `4.0.5.1` / `4000501`
- 三包校验：`aapt2 badging` 应为 `versionCode=4000501` `versionName=4.0.5.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.5.1）**`

## 34 客户端 4.0.5.2（2026-11-30）：传书格式改跟服务端 formats

- 服务端未变：FnReader `4.0.5`（main `b584ce3`，published 2026-11-29T21:46:09Z），`docs/APP同步接口.md` 50,870 B（`8CEC784F…2E11356B18819EB3`）
- 客户端缺陷：`FnReaderRemote.UPLOAD_EXTS` 写死 7 种扩展名，`GET /api/ebook/upload` 的 `formats` 从未读取；服务端 `4.0.3` 起收 `md`、`4.0.5` 起收 `nb`（转 md），客户端却在上传前就拦掉，4.0.5.1 的 `.nb→md` 回显分支不可达
- 改法：`allowedUploadExts(info)` 优先解析服务端 `formats`（去 `.`、小写），为空回落 `LOCAL_UPLOAD_EXTS`；拒绝提示按实际清单拼接
- 回传影响：无。`/api/m/*` 路径、字段、鉴权口径均未变，只是客户端不再限制服务端已支持的格式
- 版本：服务端 `4.0.5`（未变）→ 客户端 `4.0.5.2` / `4000502`
- 三包校验：`aapt2 badging` 应为 `versionCode=4000502` `versionName=4.0.5.2`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.5.2）**`

## 35 客户端 4.0.7.1（2026-11-30）：仅同步服务端 4.0.7，无客户端代码改动

- 服务端：`v4.0.7`（`2026-11-29T22:08:29Z`）→ main `c2daa33fe81fa85e1a37e537349c50ab72fcac36`（`22:07:50Z`，`release(v4.0.7): 搜索同名优先 + 阅读页换源按钮`），合并 4.0.6（阅读页正文动态 Markdown、目录空/书源失效保留外壳）
- 文档：`docs/APP同步接口.md` 未变 50,870 B（`8CEC784F…2E11356B18819EB3`）；`docs/软总线路由与权重.md` 7,111 B、`docs/AI构建指南.md` 13,563 B 未变；`docs/更新日志.md` 47,383 → 47,871 B（`437BB8A5…A4DD51276`）新增 4.0.6/4.0.7 两段；`docs/3.0.x更新与客户端适配清单.md` 补 4.0.6 一行
- `/api/m/search` 仅返回顺序调整（书名同名/前缀优先、包含其次、稳定排序），字段与结构不变；`server.js`、`app.js`、`index.html`、`style.css`、`manifest` 均为 Web UI 改动
- 客户端：无代码改动（本版仅同步版号）；4.0.5.2 的传书白名单修复包含在内
- 版本：服务端 `4.0.7` → 客户端 `4.0.7.1` / `4000701`
- 三包校验：`aapt2 badging` 应为 `versionCode=4000701` `versionName=4.0.7.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.7.1）**`
## 36 客户端 4.0.8.1（2026-11-30）：跟进 4.0.8 传书改传整本 md

- 服务端：`v4.0.8`（`2026-11-29T22:24:04Z`）→ main `92ef5898fbd90a91bc3d207e1eb49c94d04c6f1b`（`22:23:26Z`，`release(v4.0.8): 客户端 md 上传替代 nb；同名去重/覆盖`）
- 文档：`docs/APP同步接口.md` 未变 50,870 B（`8CEC784F…2E11356B18819EB3`）；`docs/更新日志.md` 47,871 → 49,421 B 新增 4.0.8 段；`docs/电子书解析引擎接入.md` 新增「客户端直接上传 Markdown（替代 .nb，4.0.8+）」20 行
- 契约变化：`POST /api/m/ebook/upload?name=<书名>.md` 裸 body 即一等格式，服务端扫描后 `mdToChapters` 按 `#/##` 分章；同名同 size 返回 `duplicate:true` 不重复建书，不同 size 覆盖旧条目，不再生成「书名 (2).md」；`.nb` 保留兼容（`nb.js` 转 md）；上限仍由 `uploadMaxMB` 控制
- 客户端：`postEbookFile` 按扩展名给 `Content-Type`（`.md/.markdown` → `text/markdown; charset=utf-8`，其余 `application/octet-stream`）；`UPLOAD_MIMES` 增 `text/markdown`、`text/x-markdown`；入口文案改为「md 最稳，nb 由服务端转换」
- 客户端：完成提示按真实状态分支 —— `duplicate` 显示「未重复上传」；`sha1` 为空且 `status=discovered` 提示「已接收但未入库，改传 .md 更稳」；`.nb` 只有 `sha1` 非空才提示已转 md
- 实测：本机基于 `92ef5898` 起 4.0.8 隔离实例 —— `.md` 首传 200 / `format:md` / 入库 `chapters:3`；同 size 重传 `duplicate:true`；改内容同名覆盖为单条新 sha1；`.nb` 转换分支存在上游缺陷（判重命中自己刚写的文件 → 孤儿文件 + 假路径 + 不入库），客户端因此改为优先传 md
- 版本：服务端 `4.0.8` → 客户端 `4.0.8.1` / `4000801`
- 三包校验：`aapt2 badging` 应为 `versionCode=4000801` `versionName=4.0.8.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.8.1）**`

## 37 客户端 4.0.10.1（2026-11-30）：`.nb` 改由客户端本地转 Markdown

- 服务端：`v4.0.10`（main `2a38f005`，2026-11-29T23:13:20Z，`release(v4.0.10): 部分 md 不覆盖完整版本`）；前一版 `v4.0.9`（`a513420e`，23:01:27Z，`代理 md 上传按 TOC 绑定`）
- 上游变化仅限代理上传路径：新增 `bookUrl/sourceUrl/tocHash/taskId/complete` 查询参数与 `bind` 响应字段；`complete=0` 且已有完整版本时返回 `{ok:true,skipped:true,reason:'complete-exists'}` 并删除新条目；`docs/APP同步接口.md` 新增 §19
- 对客户端影响：本端 `POST /api/m/ebook/upload` 不带 `complete` 参数，该判定分支不触发，契约零变化；本版不改代理上传逻辑
- 客户端新增 `app/src/main/java/io/legado/app/model/FnReaderNb.kt`（两仓逐字节一致，4934 B）：`toMarkdown { InputStream -> }` 按上游 `nb.js` 同构解析 8 字节 magic `FNBK1\0\0\0` + int32LE version + int32LE gzip 标志 + 40 字节 bookId + payload（gzip / 未压缩 JSON 双支持），拼成 `# 书名` / `> 来源` / `> 地址` / 逐章 `## 标题`
- 客户端 `FnReaderConfigDialog.startUploadEbook`：判定 `.nb` 后先本机转 md，再以 `<书名>.md` 走原 `FnReaderRemote.uploadEbook`；上传长度取转换后 md 字节数（顺带避开媒体库元数据长度不符导致的 `expected N bytes but received M`）
- 客户端完成提示分流：`.nb` 显示「已转 Markdown 上传」+「N 章 / M 字」；其余格式仍「已传」；旧文案「服务端已把 .nb 转成 Markdown 入库」「4.0.8 起服务端推荐直接传 .md」删除；入口行改「nb 由客户端转 md 再传，不用服务端兜底」
- 实测：本机基于 `2a38f005` 起 4.0.10 隔离实例（端口 1129）—— gzip 样本 392 B 与未压缩样本 552 B 各传一次，客户端提示「4 章 / 47 字」，服务端 `扫描完成 发现=1 新增=1`、`本地解析完成 手机转码验证书 章=4`，第二次同内容样本命中 `duplicate` 复用旧条目；入库 md 357 B，与服务端 `nb.js` 基准 SHA256 前 16 位同为 `BF9C1B2F7423FB87`
- 版本：服务端 `4.0.10` → 客户端 `4.0.10.1` / `4001001`
- 三包校验：`aapt2 badging` 应为 `versionCode=4001001` `versionName=4.0.10.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.10.1）**`

## 38 客户端 4.0.13.1（2026-11-30）：仅同步服务端 4.0.11–4.0.13，无客户端代码改动

- 服务端：`v4.0.13`（`bb317e0d`，main，2026-11-30T01:07:58Z，`书架删除墓碑生效`）；其前 `v4.0.12`（`6acfbf05`，2026-11-29T23:57:32Z）与 `v4.0.11`（绑定收紧，未单独打 tag）
- 文档：`docs/APP同步接口.md` 未变 50,153 B（`7D7D53CC4F64…`，§19 代理 md 目录绑定仍在）；`docs/更新日志.md` 49,392 B、`docs/更新日志.txt` 68,146 B 新增三版段；`docs/电子书解析引擎接入.md` 33,443 B，+2 行明确 `bookUrl` 存在时 `tocHash` 必填（缺失 400 `tocHash-required`、不一致 409 `toc-mismatch` 且不覆盖旧正文）
- 服务端改动（`server.js` +89/−40）：代理 md 同名覆盖仅限该书已绑定 sha；`complete-exists` 不再返回已删 sha；`complete=0` 判定前移到任何覆盖/删除之前；删除电子书时回退 `shelf.localMd` 防悬空 404；`linkLocalEbooksToShelf` 自动加书与 pending 升级尊重删除墓碑（bookUrl 与书名）。`web/index.html`、`manifest` 仅 Web UI
- 契约结论：`/api/m/*` 路径、参数、回传字段、鉴权、软总线任务与超时全部不变；安卓客户端 `POST /api/m/ebook/upload` 不传 `bookUrl/tocHash/complete`，上述收紧零影响
- 客户端改动：无代码改动，仅版号与 md 同步；`4.0.10.1` 的 `FnReaderNb` 本地转 md 保持
- 版本：服务端 `4.0.13` → 客户端 `4.0.13.1` / `4001301`
- 三包校验：`aapt2 badging` 应为 `versionCode=4001301` `versionName=4.0.13.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.13.1）**`

## 39 客户端 4.0.15.1（2026-11-30）：仅同步服务端 4.0.14–4.0.15，无客户端代码改动

- 服务端：`v4.0.15`（`4d79f8fe`，main，2026-11-30T01:33:34Z，`墓碑宽松匹配与加书清墓碑`）；其前 `v4.0.14`（`79fb9f31`，2026-11-30T01:19:58Z，`换源弹窗空书名/Undefined 修复`）
- 文档：`docs/APP同步接口.md` 未在本次变更清单内（§19 代理 md 目录绑定仍在）；`docs/更新日志.md` +12、`docs/更新日志.txt` +13/−1 新增两版段
- 服务端改动：`tombstone.js` 重写（+82/−57）新增 `normName`（去空白/标点/书名号/常见前缀与扩展名并小写）、`removeByName`、`matchesName`；`server.js`（+2/−5）`linkLocalEbooksToShelf` 改用 `tombstone.matchesName`，网页显式加书按书名清墓碑；`web/app.js` 换源弹窗只在对象带 `bookUrl` 与 `name` 时当书，避免事件对象误用；`index.html`、`manifest` 仅 Web UI
- 契约结论：`/api/m/*` 路径、参数、回传字段、鉴权、软总线任务与超时全部不变；书名墓碑宽松匹配只影响服务端自动加书与网页显式加书两个入口，安卓客户端 `POST /api/m/ebook/upload` 不带 `bookUrl/tocHash/complete`，零影响
- 客户端改动：无代码改动，仅版号与 md 同步；`4.0.10.1` 的 `FnReaderNb` 本地转 md 保持
- 版本：服务端 `4.0.15` → 客户端 `4.0.15.1` / `4001501`
- 三包校验：`aapt2 badging` 应为 `versionCode=4001501` `versionName=4.0.15.1`，无 debuggable；包内 `assets/updateLog.md` 首条为 `**2026/11/30（4.0.15.1）**`

## 40 客户端 4.0.16.1（2026-12-01）：本地墓碑双向同步与 addedBy

- 上游：`v4.0.16`（`4e37042e`）与 `docs/APP同步接口.md` §20
- `/api/m/books`：`localFile=true` / `local://` 条目受删除墓碑约束，响应 `skippedDeleted`；恢复用 `force:true`
- `/api/m/progress/batch`：新建本地书同样受墓碑约束，响应新增 `skippedDeleted`
- 客户端行为：自动同步（5 分钟一轮）永不回推墓碑书；手动「同步书架」同样守墓碑；「恢复已删的书」清墓碑后 force 重推
- 请求头：`/api/m/books`、`/api/m/progress/batch`、`/api/m/progress` 均带 `X-Device-Id`
- 自测：Pro / A4 编译通过；三包 aapt2 dump badging、apksigner verify 通过
## 41 客户端 4.0.17.1（2026-12-01）：手动换封面同步与 coverVer

- 上游：服务端 `v4.0.17`（tag `62fc680`），按本端需求单实现
- `POST /api/m/cover`：JSON 方式新增可选 `coverVer` 字段；二进制方式支持 `?v=<coverVer>`。服务端文件名 `sha1(bookUrl+"|"+coverVer).slice(0,16)`，不带时退回 `sha1(bookUrl)`；响应 `{ok,coverUrl,size,book,coverVer}`
- `POST /api/m/books`：内嵌 `coverData` 同样可带 `coverVer`；覆盖已有书的封面并删除旧 `/api/covers/<file>`
- 广播：换封面成功广播 `{type:"cover",bookUrl,coverUrl,coverVer}`，Web 书架重绘并提示；`GET /api/books` 新增 `coverAt` / `coverSource`
- 客户端：封面取值 `customCoverUrl` 优先（手动换封面写的就是它），`coverSig` 指纹（本地文件 `size:mtime`、在线地址取 URL）变了才重推；`scheduleCoverPush` 2 秒去抖直推 `/api/m/cover`；已同步过的书不再被「服务端有 /api/covers/ 就跳过」挡住
- 自测：Pro / A4 编译通过；三包 aapt2 dump badging、apksigner verify 通过

## 42 客户端 4.0.18.1（2026-12-01）：目录 409 needToc 自动重试

- 上游：服务端 `v4.0.18`（tag `93272eb`，2026-12-01T10:36:59Z）——超长单章线性拼接、书源解析全下放 worker（30 秒单任务超时、失效重建）、失败书 10 分钟冷却
- 契约变更：`/api/m/toc`、`/api/m/content`（书源走 `/api/m/legado/toc`、`/api/m/legado/content`）在目录未就绪时由 `502` 改为 `409` + `{error,needToc:true,retryAfter}`；成功响应结构不变
- 客户端：`FnReaderRemote.probeToc` 在加载目录失败时直探 `/api/m/toc`；`needTocText` 把 409 needToc 翻成用户能懂的话；`FnReaderAutoSync.handleLoadTocError` 按 `retryAfter`（夹 3–600 秒）自动重试一次，目录已解析好则立即重新加载；`ReadBookViewModel.loadChapterList` 接入
- 其它契约零变化：`/api/m/cover` 的 `coverVer`、书架/进度、软总线任务类型与超时、鉴权均未改
- 自测：Pro 关增量编译后 `:app:compileAppDebugKotlin` 通过；A4 `:app:assembleAppRelease` 通过；三包 aapt2 dump badging、apksigner verify 通过

## 43 客户端 4.0.19.1（2026-12-01）：仅同步服务端版本（4.0.19 p0/pn 单章分段，客户端无改动）

- 上游：FnReader `v4.0.19`（`80072ea`，2026-12-01T10:59:07Z），改动为 `server.js` 的 `/api/content` 分段 + `web/app.js` / `index.html` / `manifest` / 三份更新日志
- 契约：`/api/content` 新增可选 `p0`/`pn`（默认 800 段或约 12 万字），响应补 `paraTotal`/`paraStart`/`paraCount`/`hasMore`/`nextPara`；不传即老行为
- 客户端：`/api/m/toc`、`/api/m/content`、`/api/m/legado/*`、`/api/m/refreshToc` 未变，`409` + `{needToc,retryAfter}` 语义不变；App 代码零改动，仅版号 4.0.19.1 / `4001901`
- 回传口径：无新增字段或任务类型；客户端 `content` 任务仍整章回传，不加 `p0`/`pn`
## 44 客户端 4.0.20.1（2026-12-01）：封面契约跟进

- 上游：FnReader `v4.0.20`（`0552310`），`/api/m/sync?full=1` 的 `shelf[].coverUrl` 改为绝对地址（响应另带 `base`）；封面接口 `coverVer` 只收 0..2^53-1、JSON/二进制两条路径均限 8 MB（`413 too-large`）、按魔数只收 png/jpeg/webp/gif（`400 cover-mime`）、`bookUrl` 不在书架 `400 book-not-found` 不落盘、只删本书旧封面、`/api/covers` 加 `nosniff`
- 客户端（Pro+A4）：`FnReaderAutoSync.absCover()` 归一封面地址（绝对透传 / 相对补 `serverBase`）+ 纠正本地历史相对地址；`FnReaderRemote.explain()` 补 413/400 三条封面错误码提示
- 验收要点：服务端书架导入的书封面能直接显示（不再被误判缺封面反复补推）；>8 MB 图、svg/html 伪图、不在书架的书换封面时 App 回传结果给出对应中文原因；`/api/m/toc`、`/api/m/content`、`/api/m/progress`、`/api/m/books` 行为与 4.0.19 一致，`409 needToc` 重试不变
## 45 客户端 4.0.24.1（2026-12-02）：仅同步服务端版本（4.0.21–4.0.24 连续四版，客户端无改动）

- 上游：FnReader `v4.0.24`（Latest，`d9fbf12`，2026-12-01T19:44:55Z）与文档提交 `b40b793`；中间 `v4.0.21`（`ff01181`）、`v4.0.22`（`bcf7c84`）、`v4.0.23`（`b3fe322`）
- 服务端变化：4.0.21 的 P0/P1/P2（更新包白名单与自动安装默认关闭、SSRF、请求池与预取限流、目录 SWR + `tocAt`、段落级进度、失败重试、目录分页、键盘翻页、`POST /api/cache/book`、`/api/image` 代理、登录令牌 timing-safe + IP 限流、进度改存 `progress.json`）；4.0.22 修 `/api/health` 崩溃；4.0.23 书架发起 TOC（`POST /api/toc/remote` 下发 `toc` 任务）；4.0.24 加书即预热目录
- 契约核对：`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/cover`、`/api/m/bus` 与 4.0.20 逐行一致；`/api/m/books` 仍返回 `{ok,added,updated,bound,pending,skippedDeleted,total}`，`/api/m/progress/batch` 仍返回 `{ok,updated,bound,pending,skippedDeleted,total,missing}`，仅服务端内部改写 `progress.json` 并对新建书预热目录；`/api/toc` 的 `tocAt`/`stale` 只影响 Web 端
- 回传口径：无新增字段与任务类型；客户端 `toc` 任务（18s 超时、独立双线程队列）可直接接住 4.0.23/4.0.24 下发与预热的目录任务；`content` 仍整章回传，不带 `p0`/`pn`
- 客户端：零改动，仅版号 4.0.24.1 / `4002401`；封面契约与 `409 needToc` 重试沿用 4.0.20.1 / 4.0.18.1
## 50 客户端 4.5.0.1（2026-12-10）：接入 /api/m/client/update，客户端更新走服务端

- 上游：FnReader `v4.1.4`（`546d3b4`）与 `v5.0.0`（`d51494b`，main 同提交，服务端 `5.0.0`）；本版一并补上未单独发版的 4.1.4
- 新增只读端点：`GET /api/m/client/update`，免令牌，`?arch=arm64|armv7|a4` 取单项、不带 `arch` 返回 `{variants:[...]}`；单项字段 `arch/name/version/file/size/sha256/url/fallback/checkedAt`，取包失败时单项带 `error`
- 取包：`GET /api/m/client/apk/<arch>` 返回 `application/vnd.android.package-archive`；未知架构 404 `code=arch`，取不到包 404 `code=apk-unavailable`，内部异常 500
- 客户端行为：设置页「检查客户端更新」调用该端点，比对服务端版本与本机 `versionName`，展示体积与 SHA256；下载交给系统浏览器，不申请安装权限；服务端 404 视为低于 5.0.0，不做自动升级
- 兼容：`/api/m/*` 其余路径、回传字段、软总线任务类型与超时、错误码均未变；4.1.4 的 `safeUserDir` 修复全在服务端（显式允许根先放行，再判 `/@app` 黑名单），客户端零改动

## 49 客户端 4.1.3.1（2026-12-06）：仅同步服务端 4.1.1–4.1.3，契约无变化

- 版本：服务端 `4.1.3`，客户端 `4.1.3.1` / `4010301`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：新增 `v4.1.1`（`020ce1c`）、`v4.1.2`（`bfae22c`）、`v4.1.3`（`211d494`），main 同 `211d494`
- 契约核对：`/api/m/*` 路径与参数、回传字段、软总线任务类型与超时、鉴权、错误码全部未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未新增客户端要求
- 服务端内部变化（不改回传口径）：`/api/m/content` 对本地 md/电子书直返正文（`via`、`markdown`）；toc 合并按回传顺序 + URL 主键去重、本地独有章按相邻位插入；重启后 toc 任务重挂；同书 toc 任务复用 `reused:true`；`deviceSecret` 宽限仅对未携带生效
- 客户端：零改动，仅版号 `4.1.3.1` / `4010301`

## 48 客户端 4.1.0.1（2026-12-06）：设备密钥、停用书源、目录缓存合并、PDF 不跨端、ReaderProvider 权限

- 版本：服务端 `4.0.25 → 4.0.27`，客户端 `4.1.0.1` / `4010001`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：main `2a2d539 → 6e83285`，新增 tag `v4.0.26`（`2d8e084`）与 `v4.0.27`（`dce4114`）；`57d1f06` 只加 `tools/auto-release.sh`
- 新增鉴权字段：`GET /api/m/remote/pending`（hello）首次为设备签发 `deviceSecret`（24 字节 hex），仅在首次响应返回；此后 `pending`、`result` 均校验请求头 `X-Device-Secret`
- 错误码新增：HTTP 401 `{"error":"设备密钥无效或缺失","code":"device-secret-required","needDeviceSecret":true}`；宽限期内缺密钥按 `legacySecret` 放行（默认 7 天）
- 回传口径：`result` 的 deviceId 取 `body.deviceId || x-device-id`；任务类型、`toc` 18s 超时、整章 `content`、封面契约、`409 needToc` 重试均未变；`/api/content` 仍未接 `p0`/`pn`
- 客户端：`FnReaderRemote.Pending` 增 `deviceSecret`/`deviceSecretRequired`/`legacySecret`，`poll()`、`submit()` 增密钥并下发头；`FnReaderBridgeService` 落盘 `fnReaderDeviceSecret` 并对三处回传携带；401 提示删设备重连

- 4.1.0 新增：`/api/m/sync` 的 `disabledSources`（客户端跳过）、`toc` 任务的 `chapters`/`mode:"cache-merge"`（客户端回传并集 + `merged:true`）、本地 PDF 不同步（`skippedPdf`）、`/api/client/apk[/info]` 客户端 APK 缓存（客户端未接 UI）
- 4.1.0 客户端实现：`FnReaderRemote.setDisabledSources()`/`isSourceDisabled()` 派发前拦截；`toc()` 合并「请求目录 + 本机 chapters 缓存 + 线上目录」；`FnReaderAutoSync` 下发禁用源并跳过 PDF 推送
- 安全：`ReaderProvider` 原 `android:exported="true"` 且无任何权限保护，任意应用可读取书架/书籍/阅读进度并写入删除书源；本版声明 signature 级权限 `${applicationId}.permission.READER` 并挂 `readPermission`/`writePermission`，同签名应用可用，第三方调用抛 `SecurityException`，`exported` 保留 `true`

## 47 客户端 4.0.25.1（2026-12-05）：跟进 4.0.25 鉴权收紧，并收口封面源迁移到豆瓣

- 版本：服务端 `4.0.24 → 4.0.25`，客户端 `4.0.25.1` / `4002501`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：main `218bdcd → 3a5c126`，提交 `5509d82`（空提交，tag `v4.0.25`）与 `3a5c126 docs: 4.0.25 title/security/libatomic`；代码树仅 `docs/API接口清单.md` +7/−1
- 鉴权：`?token=` 查询串令牌只对 `/api/m/*` 旧客户端保留，新接口统一 `X-Api-Token` 头；静态页面响应加 `Content-Security-Policy: frame-ancestors 'self'`、`X-Content-Type-Options: nosniff`、`Referrer-Policy: same-origin`；令牌不再出现在网页与配置接口查询串
- 契约核对：`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/cover`、`/api/m/bus`、`/api/m/books`、`/api/m/progress/batch` 与 4.0.24 一致；回传字段、软总线任务类型与超时、错误码均未变（上游本次未改 `server.js`）
- 回传口径：无新增字段与任务类型；`toc` 18s 超时双线程队列、整章 `content` 回传、封面契约、`409 needToc` 重试全部沿用 4.0.24
- 客户端联网层：未改；全部请求走 `X-Api-Token`，仅 `/api/m/sources.json`、`/api/m/booksource` 用 `?token=`，属文档保留的过渡通道
- 封面源：优书网 `api.yousuu.com` 停用 → 豆瓣 `book.douban.com/j/subject_suggest`；`BookCover` 旧 yousuu 规则自动迁移、搜索空串按无封面；`AnalyzeUrl` 对 `doubanio.com` 图床补 `Referer`
## 46 客户端 4.0.24.2（2026-12-05）：同步服务端发布签名工具链，客户端无改动

- 上游：FnReader main `b40b793 → 218bdcd`，新增 `ab2b0eb docs: signing and release checklist`、`218bdcd build: fnpack 1.3.4 signing, setup script, ignore dev key`；无新 tag，服务端版本仍 `4.0.24`，`v4.0.24` Release 资产于 2026-12-05T04:27:30Z 按新签名流程重发
- 服务端变化：`tools/build-fpk.sh`、`tools/build-debug.sh` 强制开发者证书签名（无证书默认拒绝打包，`FNREADER_ALLOW_UNSIGNED=1` 仅限本地调试）；新增 `tools/setup-signing.sh`、`docs/签名与发布.md`；CI 走 `FNPACK_CERT`/`FNPACK_KEY`
- 契约核对：`server.js` 未改，`/api/m/*` 路径与参数、回传字段、鉴权、超时、错误码全部未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 无变化
- 回传口径：无新增字段与任务类型；`toc`（18s 超时、双线程队列）、`content` 整章回传、封面契约、`409 needToc` 重试全部沿用 4.0.24.1
- 客户端：零改动，仅版号 4.0.24.2 / `4002402`（同一服务端版本不重复使用 4.0.24.1，按构建位递增）

## 51 客户端 5.0.0.1（2026-12-10）：叠版号对齐服务端 5.0.0，代码同 4.5.0.1

- 上游不变：FnReader `v5.0.0` / main `d51494b`（服务端 `5.0.0`），与本轮 4.5.0.1 相同
- 代码：零改动，与 4.5.0.1 同源构建，仅 versionName `5.0.0.1` / versionCode `5000001` 变化
- 契约：`GET /api/m/client/update`（`?arch=`）、`GET /api/m/client/apk/<arch>` 与 4.5.0.1 完全一致；其余 `/api/m/*`、回传字段、软总线任务类型与超时、错误码未变
- 用途：客户端版本号与服务端 `5.0.0` 对号，`/api/m/client/update` 返回的 `version` 与本版一致后，客户端会判定「已是最新」
- 自检：badging 5.0.0.1（5000001）、apksigner 通过、无 debuggable、包内日志首条为本版

## 52 客户端 5.1.1.1（2026-12-14）：跟进服务端 5.1.1 客户端包异步下发

- 上游：FnReader `v5.1.0`（`5e2847f`）、`v5.1.1`（`6be34f5`，main 同提交），服务端 `legado-web/manifest` `5.0.0` → `5.1.1`（`platform=x86`，`changelog=5.1.1：修正 Node22 兜底启动…`）
- 契约：`GET /api/m/client/update?arch=arm64|armv7|a4` 只读免令牌；响应单项字段 `arch / name / url / cached / downloading / startedAt? / version? / file? / size? / sha256? / fallback? / checkedAt? / error? / retryAfter?`。未缓存时没有 `version`、`file`、`size`、`sha256`，只有 `downloading=true`
- 语义：服务端单飞下载（同一 arch 只跑一个任务）、流式落盘、200MB 上限、失败进 30 分钟负缓存（`error` + `retryAfter=1800`）；客户端应按 pending 轮询，不要当成取包失败
- `GET /api/m/client/apk/<arch>`：缓存在且非空 → 200 二进制；否则 503 `{error, code:"apk-downloading", status:{...}}`；架构非法 → 404 `code=arch`
- 兼容：4.x 服务端无该端点（404），客户端提示「服务端低于 5.0.0」；5.0.0 服务端旧语义（404 `apk-unavailable`）仍按失败处理
- 自测：① 服务端首次查询返回 downloading → 客户端轮询后拿到 version；② 断网或 GitHub 限流时显示 error/retryAfter，并保留 GitHub 直链；③ 缓存命中后 version 与本机一致时提示「已是最新」


## 53 客户端 5.1.3.1（2026-12-14）：跟进服务端 5.1.2 局域网写鉴权与 5.1.3 客户端包定时刷新

- 上游：FnReader `v5.1.2`（`8dac00b`）、`v5.1.3`（`acba6c8`，main 同提交），服务端 `legado-web/manifest` `5.1.1` → `5.1.3`
- 鉴权变更（5.1.2）：`accessGate` 的局域网免登录条件由 `mode==='lan' && isPrivateClient(req)` 改为再叠加 `!mutating`，`mutating = POST/PUT/PATCH/DELETE`。局域网内读接口（`/api/m/info`、`/api/m/sync`、`/api/m/toc`、`/api/m/content`、`/api/m/client/update`）仍免令牌，写接口必须带 `X-Api-Token` 或 `fr_token` 登录 cookie
- 401 语义：局域网缺令牌 → `{ok:false,status:401,error:"仅允许局域网访问"}`；广域网仍是「需要登录或令牌」。客户端 `explain()` 据此新增分支，提示到网页端「设置 → 手机接入」复制访问令牌；回传入口原本就强制校验令牌，流程不变
- 安全加固（服务端内部，回传契约不变）：`realOrResolve` 在叶子不存在时回溯最近已存在祖先做 realpath 再拼回、`dav.safeJoin` 改 `path.relative` 边界、更新包安装前复制到 `updates/.install` 隔离（防 TOCTOU）、下载前 `accessSync(R_OK)`，下载 404 文案改为「文件不存在或当前服务无权读取」
- 客户端包接口：5.1.3 在 `client-apk.js` 增加 `startScheduler`（启动 1 分钟后首查，随后每 `CLIENT_APK_REFRESH_HOURS`（默认 6）小时整轮重跑）；`GET /api/m/client/update` 字段与 `GET /api/m/client/apk/<arch>` 的 200 / 503 `apk-downloading` / 404 `arch` 语义不变
- 文档：`docs/APP同步接口.md` 本轮上游未改（只增 `docs/更新日志.md/.txt`），`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未变
- 自测：① 局域网不填令牌点「同步书架」→ 应提示补令牌而不是泛化「HTTP 401」；② 填令牌后回传正常；③ 局域网仅读检查客户端更新仍可用；④ 服务端 5.1.3 下轮询 `client/update` 仍能拿到 `version`
## 54 客户端 5.2.0.1（2026-12-14）：跟进服务端 5.1.4 软总线优先 X86 与 5.2.0 缓存任务页

- 上游：FnReader `v5.2.0`（`c99c685`，main 同提交），服务端 `legado-web/manifest` `5.1.3` → `5.2.0`；5.1.4～5.2.0 合并为一个 tag，累计提交
- 调度变更（5.1.4）：`remote.js` 的 `pending()` 在处理某台设备的领任务请求时，先看在线设备里有没有 X86 桌面（`busweights.deviceKind` 按 `name/model/version` 匹配 `windows|x86|x64|desktop|macos|linux`）；若本机是 Android 且存在在线 X86，直接 `return []`，任务只在 X86 全部离线时才派给 Android 兜底
- 回传口径：`GET /api/m/remote/pending` 响应字段（`jobs`/`waitMs`/`serverTime`/`debug`/`deviceSecret`/`deviceSecretRequired`/`legacySecret`）未变，`bus-http.js` 本轮未改；空队列是正常结果，不是错误，也不产生 401/5xx
- 客户端改动：`FnReaderConfigDialog.showBus()` 读 `/api/bus` 的 `devices` 时判断是否有在线 X86，命中就在面板末尾追加「桌面端（X86）在线，本机作为 Android 设备只做离线兜底，暂不领新任务」，其余任务处理、超时、回传逻辑沿用 5.1.3.1
- 服务端 Web UI（与客户端无关）：5.1.5 新增「缓存任务」页与 `GET /api/toc/tasks`（返回 `{tasks:[{bookUrl,name,origin,total,tocAt,via,status,device,jobId}],running}`，不属于 `/api/m/*` 契约）、5.1.6～5.1.10 入口改名与 Kindle 主题/底部导航修复
- 文档：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮均未改，仅 `docs/更新日志.md/.txt` 增加 5.1.4～5.2.0 条目
- 自测：① 网页端软总线同时有 X86 与安卓在线时，安卓 `pending` 持续返回空 `jobs` 且面板出现调度提示；② X86 全部离线后安卓能重新领到 `search`/`toc`/`content` 任务；③ 只开安卓时领任务与回传与 5.1.3.1 一致；④ 服务端 `/api/toc/tasks` 只影响网页，不改变任何 `/api/m/*` 响应

## 55 客户端 5.3.0.1（2026-12-15）：仅同步服务端 5.3.0，`/api/m/*` 契约零变化

- 上游：FnReader `v5.3.0`（`3819930`，main 同提交），服务端 `legado-web/manifest` `5.2.0` → `5.3.0`；中间 5.2.1 为安装向导下拉选择，无客户端影响
- 调度变更（服务端内部）：`store.js` 新增 `preferRemote`（默认 `false`）；开启后 Web 端搜索/目录/正文优先派发给软总线上的独立解析引擎，失败再回退本机。这只是服务端派发策略，`remote.js` 零改动，客户端领任务口径不变
- 新增内部错误码 `SOURCE_CHALLENGE`：`util.js` 的 `isChallengeResponse` 命中 Cloudflare/风控/人机验证页（强特征或 403/429/503 且文本带风控词）时抛出，按书源冷却 30 分钟，避免两端反复空等。该码只在服务端内部使用，不进入 `/api/m/*` 响应，客户端无需解析
- 回传口径：`GET /api/m/remote/pending` 响应字段（`jobs`/`waitMs`/`serverTime`/`debug`/`deviceSecret`/`deviceSecretRequired`/`legacySecret`）不变；`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync` 响应结构不变；`bus-http.js` 零改动
- 文档：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮均未改，仅 `docs/更新日志.md/.txt` 增加 5.2.1、5.3.0
- 自测：① 服务端 5.3.0 下安卓端领任务/回传与 5.2.0.1 一致（`pending` 空队列为正常）；② 网页端开启 `preferRemote` 后客户端仍能正常回传结果；③ 书源被 Cloudflare 拦截时网页端提示冷却，客户端侧不出现新的 4xx/5xx；④ 5.2.0.1 的软总线 X86 调度提示在新服务端下仍正确显示

## 56 客户端 5.3.0.2（2026-12-16）：修复「检查客户端更新」下载鉴权（纯客户端，`/api/m/*` 契约零变化）

- 现象：App 内「接入 FnReader 服务器 → 检查客户端更新 → 下载安装包」跳到浏览器，页面只回 `{"error":"需要登录或令牌","needLogin":true}`（HTTP 401）
- 根因：`GET /api/m/client/update` 返回的下载地址是相对路径 `/api/m/client/apk/<arch>`；客户端拼绝对地址后交给系统浏览器，浏览器不带 `X-Api-Token` 头，`accessGate` 在 `accessMode=wan`（默认）下直接 401，返回体带 `needLogin:true`
- 客户端修复：新增 `FnReaderConfigDialog.downloadClientApk()`，用 App 内置 `DownloadManager` 带 `X-Api-Token` / `X-Device-Id` 请求头下载（令牌只走请求头，不进 URL，落 external files 的 Download 目录）；`DownloadManager` 被系统禁用或未填令牌时回退浏览器，并给 `/api/m/*` 地址补 `?token=`（服务端 `checkApiToken` 对该路径保留查询参数令牌兼容）
- 回传口径：`/api/m/client/update`、`/api/m/client/apk/<arch>` 的字段与鉴权规则未改；`/api/m/remote/*`、`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/ebook/*` 通道全部不变；`bus-http.js` / `remote.js` 零改动
- 自测：① `accessMode=wan` 下点「下载安装包」走内置下载器，通知栏出现进度且不再出现 needLogin 页面；② 未填令牌或下载器不可用时回退浏览器仍能拿到包（URL 带 `?token=`）；③ `accessMode=lan` 下与旧版行为一致；④ 书架/进度/封面/书源/缓存/远程结果回传无变化

## 57 客户端 5.3.2.1（2026-12-16）：仅同步服务端 5.3.2，`/api/m/*` 契约零变化

- 上游：FnReader `v5.3.2`（`c7322c9`，main 同提交；`v5.3.0` / `v5.3.1` 两个 tag 已重指到修复提交 `504cf23`），服务端 `legado-web/manifest` `5.3.0` → `5.3.2`
- 服务端配置面：`/api/config` 允许把 `downloadDir` / `ebookDir` 指到 `/vol1`–`/vol4` 下 `1000` 目录、`/vol1/@appshare` 与 `/home`（fnOS 用户目录），其余路径仍受白名单约束
- 升级行为：`install-wizard.cjs` 在目标目录不可写但已存在自定义 `downloadDir` 时直接沿用，不回退默认目录
- 送审构建：5.3.2 起送审包在源码级剥离 `/* SPECIAL:BEGIN */`…`/* SPECIAL:END */` 块（`tools/strip-special.js`），并由 `tools/assert-review.js` 校验包内不含 `SPECIAL:`、`client-apk`、`/api/m/client/`、`storeLinks` 且 bundle 可 `--check`；正式包不受影响，`/api/m/*` 仍在
- 回传口径：`/api/m/client/update`、`/api/m/client/apk/<arch>`、`/api/m/remote/*`、`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/ebook/*` 全部不变；`bus-http.js` / `remote.js` 零改动
- 客户端：无代码改动（沿用 5.3.0.2 的内置下载器与 `?token=` 兜底）
- 自测：① 5.3.2 服务端下书架/进度/封面/书源/缓存/远程结果回传与 5.3.0.2 一致；② 网页端把下载/缓存位置设到 `/vol2/1000` 等目录能保存且重启后保留；③ App 内「检查客户端更新」仍走内置下载器；④ 送审版（剥离 `client-apk` 后）不影响正式包的任何 `/api/m/*` 调用

## 58 客户端 5.3.3.1（2026-12-19）：仅同步服务端 5.3.3，`/api/m/*` 契约零变化

- 上游：FnReader `v5.3.3`（`760814e`，main 同提交，2026-12-18），服务端 `legado-web/manifest` `5.3.2` → `5.3.3`；本轮仅 1 个提交 `fix(security): IPv6 listen off by default, opt-in with warning`
- 监听行为：`tcp.listen` 默认绑定 `0.0.0.0`（仅 IPv4），IPv6 改为配置 `ipv6Listen`（默认 `false`），Web 端设置新增开关，开启后写入 `store.config` 并需重启应用生效，界面附公网暴露风险提示
- 回传口径变化：设备/局域网信息里的 `ipv6Lans` 在关闭 IPv6 监听时返回空数组 `[]`，开启后恢复 `http://[ip]:<port>` 列表；`lanIp` / `lanIps` / `directBase` 未变，字段结构不变
- 回传口径不变：`/api/m/client/update`、`/api/m/client/apk/<arch>`、`/api/m/remote/*`、`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/ebook/*` 全部不变；`bus-http.js` / `remote.js` 零改动
- 客户端：无代码改动
- 自测：① 5.3.3 服务端（默认 IPv4）下书架/进度/封面/书源/缓存/远程结果回传与升级前一致；② 客户端读到空 `ipv6Lans` 不报错、正常展示 IPv4 局域网地址；③ 网页端开启 IPv6 监听并重启后，`ipv6Lans` 重新出现 IPv6 条目；④ 送审包构建与语法校验仍通过
## 59 客户端 5.3.4.1（2026-12-19）：仅同步服务端 5.3.4，`/api/m/*` 契约零变化

- 上游：FnReader `v5.3.4`（`b22a8b9`，main 同提交，2026-12-19），服务端 `legado-web/manifest` `5.3.3` → `5.3.4`；本轮仅 1 个提交 `fix(softbus): adopt client secret on device record rebuild`
- 设备密钥：`remote.js` 在设备记录丢失/重建（`prev.secret` 为空）时，先校验客户端本次携带的 `X-Device-Secret`（正则 `^[A-Za-z0-9_-]{16,96}$`），合法就直接作为新记录密钥且不再下发 `issuedSecret`；只有缺失或格式不符才生成 24 字节新密钥，并在 `pending` 响应回 `deviceSecret`
- 回传口径不变：`/api/m/remote/pending`、`/api/m/remote/result` 的请求头（`X-Device-Id` / `X-Device-Secret` / `X-Device-Name` / `X-Device-Model`）与响应字段（`jobs` / `waitMs` / `serverTime` / `debug` / `deviceSecret` / `deviceSecretRequired` / `legacySecret`，结果侧 `ok` / `accepted` / `ignored`）全部未变，401 仍是 `device-secret-required` 系；`/api/m/client/update`、`/api/m/client/apk/<arch>`、`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/ebook/*` 无改动
- 客户端：无代码改动
- 自测：① 5.3.4 服务端下领任务/回传与升级前一致；② 服务端删除设备记录或清配置重启后，客户端持原密钥可继续领任务，不再被 401 逼去网页端删设备重连；③ 未带密钥的新设备首次 `pending` 仍下发 `deviceSecret` 并按其落盘；④ 5.3.3 及更早服务端行为不变，可回退

## 60 客户端 5.3.5.1（2026-12-28）：仅同步服务端 5.3.5，`/api/m/*` 契约零变化

- 上游：FnReader `v5.3.5`（`6c6a24b`，main 同提交，2026-12-20），服务端 `legado-web/manifest` `5.3.4` → `5.3.5`，并新增 `os_min_version=1.1.3100`；本轮 1 个提交 `release(v5.3.5): search/detail UI, os_min_version`
- Web 端 / 内部实现：搜索页支持返回上一层并调整布局；「手机解析」更名为「外置解析」，并区分结果「来自手机 / 来自引擎」；详情页起点样式调整；内置引擎增加章节数校验，避免 TOC 解析卡住
- 新增可选字段（向后兼容）：`remote.js` 的 `complete()` 在成功与失败分支都追加 `by: deviceId || ''`（结果侧多带一个设备 ID）；`server.js` 新增 `viaSourceOf(deviceId, fallback='phone')`，用设备列表 + `busweights.deviceKind` 判定（`android → phone`，其它 `→ engine`），并在 `handleSearchSSE` 手机搜索的 `result` 事件与 `books` 条目上增发 `viaSource`
- 回传口径不变：`/api/m/remote/pending` / `result` 的请求头（`X-Device-Id` / `X-Device-Secret` / `X-Device-Name` / `X-Device-Model`）与响应字段全未变，401 仍 `device-secret-required` 系；`/api/m/client/update`、`/api/m/client/apk/<arch>`、`/api/m/search`、`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/ebook/*` 无改动；`by` / `viaSource` 仅体现在服务端内部与 `/api/m/search` 的 SSE 结果，本端不消费
- 客户端：无代码改动
- 自测：① 5.3.5 服务端下书架/进度/封面/书源/缓存/远程结果回传与升级前一致；② 网页端搜索能区分「来自手机 / 来自引擎」，客户端搜索结果展示不变；③ 客户端忽略 `by` / `viaSource` 不报错；④ 5.3.4 及更早服务端行为不变，可回退

## 61 客户端 5.3.5.2（2026-12-29）：新增视频/短剧源播放，`/api/m/*` 契约零变化

- 变更范围：仅客户端本地播放能力。新增 `bookSourceType=4` 与 `BookType.video`（位 1024）识别，新增 `VideoPlayActivity` 与 media3 HLS/RTSP/RTMP 依赖；正文规则输出的 `直链,{headers}` 由播放页解析，不经过 `/api/m/content` 回传结构改造。
- 回传口径不变：`/api/m/remote/pending`、`/api/m/remote/result`、`/api/m/content`、`/api/m/toc`、`/api/m/sync` 等路径、请求头、响应字段、鉴权与错误码全部未变；视频章节仍按普通章节参与目录与进度同步，服务端无需适配。
- 客户端：视频类型在书架/详情/继续阅读/切源四个入口直达播放器；不支持 DRM 与私有加密 HLS。
- 自测（构建侧）：编译、badging 版本、apksigner、无 debuggable、包内 updateLog 首条为 5.3.5.2；真机播放需自备持续推流与局域网可达地址（`127.0.0.1` 在手机上指向手机自身）。