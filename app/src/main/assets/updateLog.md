# 更新日志

* 关注公众号 **[开源阅读]** 菜单•软件下载 提前享受新版本。
* 关注合作公众号 **[小说拾遗]** 获取好看的小说。

## **必读**

【温馨提醒】 *更新前一定要做好备份，以免数据丢失！*

* 阅读只是一个转码工具，不提供内容，第一次安装app，需要自己手动导入书源，可以从公众号 **[开源阅读]**
  、QQ群、酷安评论里获取由书友制作分享的书源。
* 正文出现缺字漏字、内容缺失、排版错乱等情况，有可能是净化规则或简繁转换出现问题。
* 漫画源看书显示乱码，**阅读与其他软件的源并不通用**，请导入阅读的支持的漫画源！

**2026/12/29（5.3.5.2）**

新增：
1. 支持视频/短剧书源（`bookSourceType=4`），可播放 HLS、RTSP、RTMP 及常见 HTTP 视频直链。
2. 播放器支持上下集切换、集标题展示、播放进度保存和 UA/Referer/Cookie 等请求头透传。

修复：
1. 修复视频源被当作文本正文解析，导致导入或打开时提示加载失败的问题。

**2026/12/28（5.3.5.1）**

* 跟进 FnReader `v5.3.5`（`6c6a24b`，main 同提交，2026-12-20），服务端 `legado-web/manifest` 由 `5.3.4` 升到 `5.3.5` 并新增 `os_min_version=1.1.3100`；本版仅同步服务端版本，无客户端代码改动
* 服务端 / Web 层变更：搜索页支持返回上一层、布局调整；「手机解析」更名为「外置解析」并区分「来自手机 / 来自引擎」；详情页起点样式调整；内置引擎增加章节数校验，避免 TOC 解析卡住
* 服务端附加字段（向后兼容）：`remote.js` 的 `complete()` 在成功与失败分支都追加 `by: deviceId || ''`；`server.js` 新增 `viaSourceOf(deviceId, fallback='phone')`，用 `remote.listDevices()` + `busweights.deviceKind` 判定 `android → phone`、其它 `→ engine`，并在搜索 SSE 的 `result` 与 `books` 条目增发 `viaSource: "phone" | "engine"`
* 契约：`/api/m/*` 路径、参数、鉴权头、超时、错误码与软总线任务类型/超时均未变；`by` / `viaSource` 属可选新增字段，客户端不消费，缺省行为与上一版一致
* 上游本轮改 8 个文件：`docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/remote.js`、`server.js`、`app/web/app.js`、`app/web/index.html`、`app/web/style.css`、`legado-web/manifest`；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未改
* 实测结论：客户端零代码改动，界面与回传行为与 5.3.4.1 一致

**2026/12/19（5.3.4.1）**

* 跟进 FnReader `v5.3.4`（`b22a8b9`，main 同提交，2026-12-19），服务端 `legado-web/manifest` 由 `5.3.3` 升到 `5.3.4`；本版仅同步服务端版本，无客户端代码改动
* 服务端变更（设备密钥死锁修复）：`remote.js` 在设备记录丢失/重建时，若客户端本次请求带的 `X-Device-Secret` 合法（16–96 位 `A-Za-z0-9_-`），新记录直接沿用该密钥，不再生成新密钥；只有未带或格式不符才签发新密钥并在 `pending` 响应回 `deviceSecret`。`bus-http.js` 仅把该密钥传入 `hello()` 参与判定
* 契约：`/api/m/*` 路径、参数、回传字段、鉴权、超时、错误码与软总线任务类型均未变，`pending` / `result` 响应字段与状态码一个都没改；修复后服务端重装/丢记录不会再把已配对客户端锁成 401 `device-secret-required`
* 上游本轮只改 `docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/bus-http.js`、`legado-web/app/server/src/remote.js`、`legado-web/app/web/index.html`、`legado-web/manifest`；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 均未改
* 客户端：无代码改动，仍按 `X-Device-Secret` 带头领任务与回传
* 自检：编译、签名与包内日志校验通过

**2026/12/19（5.3.3.1）**

* 跟进 FnReader `v5.3.3`（`760814e`，main 同提交，2026-12-18），服务端 `legado-web/manifest` 由 `5.3.2` 升到 `5.3.3`；本版仅同步服务端版本，无客户端代码改动
* 服务端变更：默认只监听 IPv4（`tcp.listen(PORT, '0.0.0.0')`），IPv6 改为 Web 端配置 `ipv6Listen`（默认 `false`，开启后写入 `store.config` 并需重启应用才生效，开关附公网暴露风险提示）；`store.js` 增加该配置项并做旧配置迁移，`web/app.js` / `web/index.html` 增加开关与提示，`manifest` 升到 `5.3.3`
* 关联字段（取值变化、结构不变）：`ipv6Lans` 在 IPv6 监听关闭时返回空数组 `[]`，开启后恢复为 `http://[ip]:<port>` 列表；`lanIp` / `lanIps` / `directBase` 逐项未变，客户端按空数组处理即可，无需改码
* 契约：`/api/m/*` 路径、参数、回传字段结构、鉴权、超时、错误码与软总线任务类型均未变；上游本轮只改 `docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/server.js`、`store.js`、`legado-web/app/web/app.js`、`web/index.html`、`legado-web/manifest`、`tools/release.py`，`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 均未改
* 客户端：无代码改动，行为与 5.3.2.1 一致；服务端未开启 IPv6 监听时，「查看软总线 / 局域网地址」不再出现 IPv6 条目
* 自检：编译、签名与包内日志校验通过
**2026/12/16（5.3.2.1）**

* 跟进 FnReader `v5.3.2`（`c7322c9`，main 同提交；上游同时把 `v5.3.0` / `v5.3.1` 两个 tag 重指到修复提交 `504cf23`），服务端 `legado-web/manifest` 由 `5.3.0` 升到 `5.3.2`（含 `5.3.1`）；本版仅同步服务端版本，无客户端代码改动
* 服务端变更一（5.3.1）：`/api/config` 的 `downloadDir` / `ebookDir` 目录白名单新增 fnOS 的 `/vol1`–`/vol4` 下 `1000` 目录、`/vol1/@appshare` 与 `/home`，允许在这几处自定义下载与电子书目录；安装向导升级时若已存在自定义 `downloadDir` 就直接沿用，不再回退默认目录
* 服务端变更二（5.3.2）：送审包改为源码级剥离 `/* SPECIAL:BEGIN */`…`/* SPECIAL:END */` 块并做 `--check` 语法校验（新增 `tools/strip-special.js`、`tools/assert-review.js`）；`cmd/install_callback` 追加兼容旧布局的 `runtime/node/lib` 路径；Web 端版本戳同步 `5.3.2`
* 契约：`/api/m/*` 路径、参数、回传字段、鉴权、超时、错误码与软总线任务类型均未变；`sync.js` 只新增剥离标记与换行整理，`buildSyncPayload` 的 `shelf` / `progress` / `sources` / `disabledSources` / `endpoints` 字段逐项一致；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮均未改，仅 `docs/更新日志.md` / `.txt` 增加 5.3.1、5.3.2 条目
* 客户端：无代码改动，仍沿用 5.3.0.2 的内置下载器与浏览器 `?token=` 兜底
* 自检：编译、签名与包内日志校验通过

**2026/12/16（5.3.0.2）**

* 修复「检查客户端更新」下载鉴权：此前查到新包后把 `/api/m/client/apk/<arch>` 直接丢给系统浏览器，浏览器不带 `X-Api-Token`，服务端 `accessMode=wan` 时 `accessGate` 返回 401 `{"error":"需要登录或令牌","needLogin":true}`，表现就是「跳转网站要求登录或令牌」
* 客户端改动（Pro 与 A4 同步）：`FnReaderConfigDialog.downloadClientApk()` 改用 App 内置 `DownloadManager`，带 `X-Api-Token` 与 `X-Device-Id` 请求头，令牌只走请求头不进 URL，通知栏点一下即可安装
* 兜底：`DownloadManager` 被系统禁用或无令牌时回退浏览器，并给 `/api/m/*` 地址补 `?token=`（服务端 5.x 对 `/api/m/*` 仍保留查询参数令牌兼容）；GitHub 直链兜底不变
* 服务端契约未变：上游 main 仍为 `3819930`（`v5.3.0`），`/api/m/client/update`、`/api/m/client/apk/<arch>` 的参数与返回字段、鉴权规则均未变；本版为纯客户端缺陷修复
* Pro 差异：`clientArch()` 仍按 `SUPPORTED_ABIS` 判 `arm64` / `armv7`
* 自检：编译、签名与包内日志校验通过；真机点按需在有 `accessMode=wan` 的服务端上复核一次

**2026/12/15（5.3.0.1）**

* 跟进 FnReader `v5.3.0`（`3819930`，main 同提交；上版基线 `v5.2.0` `c99c685`），服务端 `legado-web/manifest` 由 `5.2.0` 升到 `5.3.0`；本版仅同步服务端版本，无客户端代码改动
* 服务端变更（全部在服务端与网页端）：新增 `preferRemote` 配置项（默认 `false`，开启后搜索/目录/正文优先派发给软总线上的独立解析引擎，失败再回退本机）；`util.js` 新增 `isChallengeResponse`，书源返回 Cloudflare/风控/人机验证页时抛内部错误码 `SOURCE_CHALLENGE`，并按书源冷却 30 分钟；新增安装向导 `install-wizard.cjs`、`wizard/install`、`cmd/install_callback` 非阻塞安装回调与 `libatomic` 探测
* 契约：`/api/m/*` 路径、参数、回传字段、鉴权、超时、错误码与软总线任务类型均未变；`bus-http.js`、`busweights.js`、`remote.js` 本轮零改动，`GET /api/m/remote/pending` 响应字段沿用 5.2.0
* 文档：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮均未改，仅 `docs/更新日志.md/.txt` 增加 5.2.1 与 5.3.0 条目
* 客户端：继续沿用 5.2.0.1 的「查看软总线」调度提示（在线 X86 时本机只做离线兜底）；本轮无代码改动，设置页无新增项
* Pro 差异：`clientArch()` 仍按 `SUPPORTED_ABIS` 判 `arm64` / `armv7`

**2026/12/14（5.2.0.1）**

* 跟进 FnReader `v5.2.0`（`c99c685`，main 同提交；上版基线 `v5.1.3` `acba6c8`），服务端 `legado-web/manifest` 由 `5.1.3` 升到 `5.2.0`；本版是 5.1.4～5.2.0 的累计提交
* 服务端 5.1.4：软总线调度优先 X86——`remote.js` 的 `pending()` 新增「Android 设备在存在在线 X86 桌面设备时直接返回空队列」，Android 仅在全部 X86 离线时兜底；`busweights.js` 新增 `deviceKind` / `isAndroidDevice` / `hasX86Online`
* 服务端 5.1.5～5.1.10：Web UI 新增「缓存任务」页与 `GET /api/toc/tasks`（服务端内部接口，不在 `/api/m/*` 契约内）、Kindle 书城主题入口、底部导航 5 项错位修复；5.2.0 为累计打包
* 契约：`GET /api/m/remote/pending` 响应字段（`jobs` / `waitMs` / `serverTime` / `debug` / `deviceSecret` / `deviceSecretRequired` / `legacySecret`）与 `/api/m/bus`、其余 `/api/m/*` 路径参数、回传字段、鉴权、超时、错误码均未变，`bus-http.js` 本轮未改；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未改
* 客户端改动：`FnReaderConfigDialog.showBus()` 解析 `/api/bus` 设备清单时判断是否有在线 X86 桌面设备，命中就在面板末尾加一行「桌面端（X86）在线，本机作为 Android 设备只做离线兜底，暂不领新任务」，避免把「没任务」误判成连接故障
* Pro 差异：`clientArch()` 仍按 `SUPPORTED_ABIS` 判 `arm64` / `armv7`
* 自检：badging 5.2.0.1（5020001）、apksigner 通过、无 debuggable、包内日志首条为本版；体积与 SHA256 见 dist


**2026/12/14（5.1.3.1）**

* 跟进 FnReader `v5.1.2`（`8dac00b`）与 `v5.1.3`（`acba6c8`，main 同提交；上版基线 `v5.1.1` `6be34f5`），服务端 `legado-web/manifest` 由 `5.1.1` 升到 `5.1.3`
* 服务端 5.1.2：路径安全加固——叶子不存在时回溯最近已存在祖先做 realpath 再拼回缺失段、WebDAV `safeJoin` 改 `path.relative` 边界判定、更新包安装前先复制到 `updates/.install` 隔离（防 TOCTOU）、下载前 `accessSync(R_OK)` 检查读权限，并把「局域网免登录」收窄为仅非写请求
* 服务端 5.1.3：`client-apk.js` 新增 `startScheduler`，启动 1 分钟后先查一次，之后每 6 小时（`CLIENT_APK_REFRESH_HOURS` 可调）对全部架构重跑下载，版本变化才重缓存
* 契约：`GET /api/m/client/update`、`GET /api/m/client/apk/<arch>` 字段与状态码（200 / 503 `apk-downloading` / 404 `arch`）未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 本轮均未改
* 客户端改动：`FnReaderRemote.explain()` 新增 401 分支——服务端返回「仅允许局域网访问」时提示「5.1.2 起局域网只对读取免登录，同步书架/进度、封面与回传必须带令牌，到网页端设置 → 手机接入复制访问令牌」；写入入口原本就强制校验令牌，无需改流程
* Pro 差异：`clientArch()` 仍按 `SUPPORTED_ABIS` 判 `arm64` / `armv7`
* 自检：badging 5.1.3.1（5010301）、apksigner 通过、无 debuggable、包内日志首条为本版；体积与 SHA256 见 dist


**2026/12/14（5.1.1.1）**

* 跟进 FnReader `v5.1.1`（`6be34f5`，main 同提交；上一版基线为 `v5.0.0` `d51494b`），服务端 `legado-web/manifest` 从 `5.0.0` 升到 `5.1.1`
* 服务端变更：`5.1.0` 出 x86 与 ARM64/x86 共存包、内置 Node22/26 双运行时，送审版同签名；`5.1.1` 修 Node22 兜底启动，自动补 `--experimental-sqlite`（Node26 仍为默认且不加实验参数）
* 契约变更（`legado-web/app/server/src/client-apk.js`）：`GET /api/m/client/update` 改为「单飞下载 + 流式落盘 + 200MB 上限 + 30 分钟负缓存」，请求不再阻塞，首个响应通常是 `downloading=true` 且不带 `version`；`GET /api/m/client/apk/<arch>` 未就绪时由 404 `apk-unavailable` 改为 503 `apk-downloading`，并带 `status` 子对象
* 客户端改动：`ClientUpdate` 增加 `fallback / cached / downloading / retryAfter` 字段；`clientUpdate()` 改为短轮询（最多 8 次、间隔 2.5 秒）等服务端 meta 落盘，遇到负缓存报错立即返回；设置页「检查客户端更新」按 ok / pending / error 三态提示，pending 提示「服务端正在后台下载安装包，稍后重试」，未取到包时「从 GitHub 下载」直接用 `fallback`
* Pro 差异：`clientArch()` 仍按 `SUPPORTED_ABIS` 判 `arm64` / `armv7`
* 自检：badging 5.1.1.1（5010101）、apksigner 通过、无 debuggable、包内日志首条为本版；体积与 SHA256 见 dist


**2026/12/10（5.0.0.1）**

* 本版只叠版号：客户端代码与 4.5.0.1 完全相同，版号对齐服务端 `5.0.0`（`5.0.0.1` / `5000001`），便于服务端 `/api/m/client/update` 比对版本
* 功能与契约变更见下一条 4.5.0.1；三包与 4.5.0.1 同源构建，仅 versionName / versionCode 不同
* 自检：badging 5.0.0.1（5000001）、apksigner 通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.15

**2026/12/10（4.5.0.1）**

* 跟进 FnReader `v4.1.4`（`546d3b4`）与 `v5.0.0`（`d51494b`，main 同提交，服务端版本 `5.0.0`）：本版是中继版本，先把客户端更新能力落地（4.5.0.1），随后的 5.0.0.1 只叠版号对齐服务端 5.0.0；同时补上未单独发版的 4.1.4
* 新增「检查客户端更新」（设置 → 接入 FnReader → 工具）：查询 `GET /api/m/client/update?arch=arm64|armv7`（只读、免令牌），显示服务端版本、包名、体积、SHA256 与本机版本，「下载安装包」交给系统浏览器
* 服务端配套：`GET /api/m/client/apk/<arch>` 直接下发客户端包，服务端按架构缓存 6 小时（`checkedAt`），取不到包时 `fallback` 指向 GitHub Releases 原始资产；4.x 服务端没有该端点，提示「服务端低于 5.0.0」并保持原行为
* 4.1.4 服务端修复：`safeUserDir` 先放行显式允许根（自身数据目录、`dataDir/downloads`、`downloadDir`）再判 `/@app` 黑名单，fnOS `/volN/@appdata` 在「首次确认缓存位置」不再被误拒
* 契约核对：`/api/m/*` 其余路径与参数、回传字段、软总线任务类型与超时、错误码未变；联网层仍走 `X-Api-Token` 与 `X-Device-Secret`
* 实测：`/api/m/client/update`、`/api/m/client/apk` 已按 5.0.0 的 `client-apk.js` 实现核对字段与 404 码；App 内点按与下载安装需在真机复验
* 自检：badging 4.5.0.1（4000501）、apksigner 通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.14

**2026/12/06（4.1.3.1）**

* 仅同步服务端 `v4.1.1`–`v4.1.3`（`020ce1c`、`bfae22c`、`211d494`，服务端版本 `4.1.3`）：客户端代码零改动
* 服务端修复：`/api/m/content` 对本地 md/电子书直接返回正文（`via: local-md | local-ebook`，附 `markdown`）；toc 合并改为按客户端回传顺序、URL 主键去重（忽略 `http(s)` 与尾斜杠），本地独有章按相邻位置插入；重启后未完成的 toc 任务重挂处理；同书 toc 任务复用（响应带 `reused:true`）；`deviceSecret` 宽限只对「未携带」生效，带错值立即 401 `device-secret-required`
* 契约核对：`/api/m/*` 路径与参数、回传字段、任务类型与超时、错误码均未变；本端 `FnReaderRemote.toc()` 的合并顺序（任务目录 → 本机缓存 → 线上）与新版服务端口径一致，`X-Device-Secret` 仅在拿到密钥后附带，均无需调整
* 沿用：4.1.0 的 `disabledSources`、toc 缓存合并回传、本地 PDF 不跨端、`/api/client/apk` 探测；4.0.27 设备密钥；`ReaderProvider` signature 级权限
* 自检：badging 4.1.3.1（4010301）、apksigner 通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.13

**2026/12/06（4.1.0.1）**

* 跟进 FnReader `v4.1.0`（tag `cf1b90b`，`release(v4.1.0): batch enable, disabledSources, toc merge, offline lock, pdf sync skip, apk cache`；main `0817347` 为文档收尾）：`/api/m/sync` 新增 `disabledSources`；`toc` 任务改为目录缓存合并回传；本地 PDF 不再跨端同步；新增 `/api/client/apk`、`/api/client/apk/info`；书源批量启用与离线任务锁释放均在服务端
* 协议：`GET /api/m/sync` 返回 `disabledSources: [bookSourceUrl…]`，软总线派发前应跳过；`toc` 任务 payload 带 `chapters` 与 `mode:"cache-merge"`，客户端回传 `{chapters:[…], normalized:true, merged:true}`，服务端按 `url`/`title` 去重、本地顺序优先、新章节追加；`POST /api/m/books` 推本地 PDF 被忽略并计入 `skippedPdf`；`endpoints` 增 `apk`/`apkInfo`/`apkFallback`
* 客户端：`FnReaderRemote` 增 `setDisabledSources()`/`isSourceDisabled()`，`execute()` 派发前命中停用源即抛 `SkipJobException` 跳过（不回传失败、不刷解析失败通知）；`toc()` 改为「请求里的目录 → 本机 `chapters` 缓存 → 线上目录」去重合并，回传 `merged:true`；`FnReaderAutoSync` 收到同步即下发禁用源清单，推书与批量进度两处跳过本地 PDF
* 未接入：`/api/client/apk` 系服务端给网页端/安装器用的缓存通道，客户端仍从 GitHub Releases 侧载，本版不加 UI
* 沿用 4.0.27 设备密钥：`deviceSecret` 落盘 `fnReaderDeviceSecret`，`pending`/`result` 带 `X-Device-Secret`，401 `device-secret-required` 提示到网页端「设置 → 软总线」删设备重连
* 安全：修复 `ReaderProvider` 对外导出且无任何权限保护（任意应用可 `content query` 读取书架、书籍信息、阅读进度，并可写入/删除书源与书籍）；本版声明 signature 级权限 `io.legado.pro.permission.READER` 并挂到 provider 的 `readPermission`/`writePermission`，仅同签名应用可访问，非同签名第三方调用抛 `SecurityException`；`exported` 保持 `true` 以兼容同证书对接，无同证书对接需求时可再改 `false`
* 实测：Pro arm64 18,848,997 B / armv7 18,804,018 B / A4 20,007,875 B；aapt2 badging 4.1.0.1（4010001）、minSdk 与 ABI 正确、apksigner 校验通过、manifest 无 debuggable、包内 updateLog 首条为本版

**2026/12/05（4.0.25.1）**

* 跟进 FnReader `v4.0.25`（tag `5509d82`，main `3a5c126`）：`docs/API接口清单.md` 新增「鉴权与安全头（4.0.25）」，`?token=` 查询串令牌只对 `/api/m/*` 旧客户端保留；静态页面响应加 `Content-Security-Policy: frame-ancestors 'self'`、`X-Content-Type-Options: nosniff`、`Referrer-Policy: same-origin`；令牌不再出现在网页与配置接口查询串。
* 服务端其它变化（阅读Pro 网页 title、令牌收敛）均在服务端内完成，客户端契约未变。本端全部请求走 `X-Api-Token` 头，仅 `sources.json`、`booksource` 两个 `/api/m/*` 接口沿用 `?token=` 过渡通道，与 4.0.25 收紧完全兼容，联网层未改。
* 同时收口封面源迁移：优书网封面接口停用，默认 `coverRule.json` 改豆瓣 `book.douban.com/j/subject_suggest`，按 `author_name` 模糊匹配、无命中取首条、`/s/public/` 换 `/l/public/`，请求带 `Referer`；`BookCover.getCoverRule()` 检测到缓存里是 yousuu 旧规则时自动迁移，`searchCover()` 空串按无封面处理；`AnalyzeUrl.getGlideUrl()` 对 `doubanio.com` 图床补 `Referer`，规避 418 防盗链。
* 实测：两仓 debug 编译通过（Pro 16:57、A4 17:00）；本版 release 三包按 4.0.25.1 重建并校验签名、包名、版号与包内日志首条。

**2026/12/05（4.0.24.2）**

* 跟进 FnReader main 新提交 `ab2b0eb`（`docs: signing and release checklist`）与 `218bdcd`（`build: fnpack 1.3.4 signing, setup script, ignore dev key`）；同一天 `v4.0.24` Release 资产按新签名流程重发（atom 更新时间 2026-12-05T04:27:30Z），服务端版本号仍为 `4.0.24`，无新 tag。
* 本版仅同步服务端发布链路，无客户端代码改动。
* 服务端变化：FPK 打包改为强制开发者证书签名——`tools/build-fpk.sh`、`tools/build-debug.sh` 检测不到证书默认拒绝打包（`FNREADER_ALLOW_UNSIGNED=1` 仅限本地调试），命中 `build-tools/developer.key` 自动 `cert import`；新增 `tools/setup-signing.sh` 一次性导入证书；CI 走 `FNPACK_CERT`/`FNPACK_KEY` secrets；新增 `docs/签名与发布.md`（FPK / APK / Git 提交三处签名约定与发布检查清单）。
* 契约核对：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 无变化，`/api/m/*` 与客户端回传字段、鉴权、超时、错误码全部未动；`server.js` 本次未被修改。
* 客户端核对：三个 FnReader 源文件（`FnReaderConfigDialog.kt`、`FnReaderRemote.kt`、`FnReaderBridgeService.kt`）与 4.0.24.1 一致，零改动；封面契约沿用 4.0.20.1，`409 needToc` 沿用 4.0.18.1。
* 实测结论：三包 `aapt2 badging` 均 `4002402 / 4.0.24.2`，包名与 ABI 正确，`apksigner` 证书一致，manifest 无 debuggable，包内 `updateLog.md` 首条为本版；A4 自有差异（`/app/legado-web`、rawServer 判 `/app/`、serverBase 的 path 分支、negativeButton 文案）全部保留。
**2026/12/02（4.0.24.1）**

* 跟进 FnReader `v4.0.24`（Latest，tag/commit `d9fbf12`，`release(v4.0.24): 4.0.24 加书即预热目录`；文档提交 `b40b793`）。自上一版 `v4.0.20` 以来上游连续发了 4.0.21 / 4.0.22 / 4.0.23 / 4.0.24 四个版本。
* 本版仅同步服务端版本，无客户端代码改动。
* 服务端变化：4.0.21 一批 P0/P1/P2（更新包白名单与自动安装默认关闭、SSRF 校验、请求池与预取限流、目录 SWR 与 `tocAt`、段落级进度、失败重试、目录分页、键盘翻页、`POST /api/cache/book` 按书清缓存、外链图片走 `/api/image` 代理、登录令牌 timing-safe 比较 + IP 失败限流 429、进度改存 `progress.json` 5 秒合批原子写）；4.0.22 修 `/api/health` 崩溃；4.0.23 网页书架「更多 → 发起 TOC（大屏/客户端）」经 `POST /api/toc/remote` 下发 `toc` 任务；4.0.24 加书即预热目录（`POST /api/m/books`、`POST /api/books`、`POST /api/m/progress/batch` 新建书时自动派 `toc` 任务，30s/90s/300s 退避重试，`local://`/`ebook://` 跳过）。
* 契约核对：`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/cover`、`/api/m/bus` 与 4.0.20 逐行比对完全一致；`/api/m/books` 响应仍为 `{ok,added,updated,bound,pending,skippedDeleted,total}`、`/api/m/progress/batch` 仍为 `{ok,updated,bound,pending,skippedDeleted,total,missing}`，只是服务端内部把进度写进 `progress.json` 并对新建书预热目录；`/api/toc` 新增的 `tocAt`/`stale` 只作用于 Web 端，APK 走 `/api/m/toc` 不受影响。
* 客户端核对：`FnReaderBridgeService` 已通告并处理 `toc` 任务（超时 18s、独立两条线程的 `tocQueue`），4.0.23/4.0.24 下发或预热的目录任务可直接接住，无需改代码；封面契约（`absCover()`、`413 too-large`、`400 cover-mime`、`400 book-not-found`）沿用 4.0.20.1，`409 needToc` 目录保护沿用 4.0.18.1。
* 实测结论：三包 `aapt2 badging` 均 `4002401 / 4.0.24.1`，包名与 ABI 正确，`apksigner` 证书一致，manifest 无 debuggable，包内 `updateLog.md` 首条为本版；客户端未新增任何网络请求与协议字段，A4 自有差异全部保留。
**2026/12/01（4.0.20.1）**

* 跟进 FnReader `v4.0.20`（commit `0552310`，`release(v4.0.20): cover hardening + sync absolute cover`）。
* 服务端契约变化：`/api/m/sync?full=1` 的 `shelf[].coverUrl` 改成**绝对地址**（服务端按请求 Host 拼 directBase，与 `/api/books` 一致）；封面接口加固——`coverVer` 只收 0..2^53-1 的安全整数、JSON 与二进制两条路径都限 8 MB（超限 `413 too-large`）、按魔数只收 png/jpeg/webp/gif（否则 `400 cover-mime`）、`bookUrl` 不在书架返回 `400 book-not-found` 且不落盘、只删本书旧封面、`/api/covers` 响应加 `nosniff`；`/api/m/toc`、`/api/m/content`、`/api/m/progress` 等路径与字段未变。
* 客户端改动（Pro+A4 同构）：`FnReaderAutoSync` 新增 `absCover()`，同步书架时把 `coverUrl` 统一成绝对地址（4.0.20 直接透传，老服务端给的相对 `/api/covers/...` 自动补 base），并顺带把本机历史遗留的相对封面地址修成绝对，封面才真正能加载出来；`FnReaderRemote.explain()` 增加 4.0.20 三个新错误码的提示（8 MB 超限、封面格式按魔数校验、书不在书架）。
* 实测结论：封面 URL 绝对化后，服务端书架导入的书不再被当成「缺封面」反复补推；413/400 三类失败在 App 回传结果里能直接看到原因。A4 自有差异（`/app/legado-web`、`/app/` 判定、`serverBase` path 分支、negativeButton 文案）全部保留。
**2026/12/01（4.0.19.1）**

- 本版仅同步服务端版本，无客户端代码改动
- 上游 FnReader `v4.0.19`（tag/commit `80072ea`，2026-12-01T10:59:07Z）：Web 端 `/api/content` 支持 `p0`/`pn` 分段下发，单段默认 800 段或约 12 万字，响应补 `paraTotal`/`paraStart`/`paraCount`/`hasMore`/`nextPara`，网页首屏只取 800 段、滚动续拉，修掉超长单章（6.9 万段）打开后浏览器卡死的黑屏
- 契约核对：`/api/m/toc`、`/api/m/content`（含 `/api/m/legado/toc|content`）未改；不带 `p0`/`pn` 时行为与 4.0.18 完全一致，App 与第三方书源接口不受影响；4.0.18.1 的 `409 needToc` 自动重试继续有效
- 实测结论：三包 badging / 签名 / 无 debuggable / 包内日志首条均校验通过，版号与两仓、`D:\iot\VERSION` 一致；客户端未新增任何网络请求与协议字段
**2026/12/01（4.0.18.1）**

- 上游服务端 `v4.0.18`（tag `93272eb`，2026-12-01T10:36:59Z）：超长单章不再卡死（`paragraphsToMarkdown` 由 O(n²) 改线性拼接）；书源解析全部下放 worker 并加 30 秒单任务超时、卡住即重建 worker
- 契约变更：目录没解析好时 `/api/m/toc`、`/api/m/content`（含 `/api/m/legado/toc` 等）由 `502` 改成 `409` + `{error,needToc:true,retryAfter}`，失败书 10 分钟内不再自动重试
- 客户端改动：`FnReaderRemote` 新增 `TocProbe` 与 `probeToc`（直接问 `/api/m/toc` 要一次目录），并把 409 needToc 翻成「目录还没解析好，约 N 秒后自动重试」的人话
- 客户端改动：`FnReaderAutoSync.handleLoadTocError` —— 打开飞牛书「加载目录失败」时先探测服务端：`needToc` 按 `retryAfter` 自动重试（3–600 秒），目录已解析好则立即重新加载，不再只弹「加载目录失败」
- 客户端改动：`ReadBookViewModel.loadChapterList` 失败分支接入上述处理，非飞牛书或未配置服务器时保持原提示
- 实测：Pro 暂关增量编译后 `:app:compileAppDebugKotlin` 通过；A4 release 构建隐式编译通过；三包 aapt2 / apksigner 校验通过
- 版本：服务端 `4.0.18` → 客户端 `4.0.18.1` / versionCode `4001801`
**2026/12/01（4.0.17.1）**

- 上游服务端 `v4.0.17`（tag `62fc680`，1122 已升级）：按本端需求单实现封面版本化
- 契约：`POST /api/m/cover` 与 `/api/m/books` 内嵌 `coverData` 接受可选 `coverVer`，文件名 `sha1(bookUrl+"|"+coverVer)`；响应回 `coverVer`；换封面删旧文件；广播 `{type:"cover",bookUrl,coverUrl,coverVer}`；`GET /api/books` 新增 `coverAt` / `coverSource`
- 客户端改动：修「App 内手动换封面不同步到服务端」——`localCoverData` / `hasCover` 改为 `customCoverUrl` 优先（手动换封面写的就是它，原来完全没采集）
- 客户端改动：新增封面指纹（本地文件 `size:mtime`、在线地址取 URL），`runPush` 的补封面条件从「服务端缺封面」放宽为「服务端缺 或 本机换过」，已同步过的书也能换封面
- 客户端改动：`pushCovers` 与内嵌封面都带 `coverVer=System.currentTimeMillis()`，服务端据此换文件名，绕开 `/api/covers/` 的 7 天缓存
- 客户端改动：新增 `scheduleCoverPush`（2 秒去抖、只打 `/api/m/cover`），换封面 / 保存编辑 / 自动搜封面后立即同步；手动「同步书架」同样按 `customCoverUrl` 优先并带 `coverVer`
- 实测：Pro / A4 `compileAppDebugKotlin` 通过；三包 aapt2 / apksigner 校验通过；服务端四条验收见发版记录
- 版本：服务端 `4.0.17` → 客户端 `4.0.17.1` / versionCode `4001701`
**2026/12/01（4.0.16.1）**

- 上游 `v4.0.16`（tag `4e37042e`，`2026-12-01T00:29:37Z`）之后 main 推进到 `fee48296`（`2026-12-01T01:06:02Z`，文档同步 4.0.x 适配清单与 API 接口清单）
- 契约变更（`docs/APP同步接口.md` 新增 §20）：`localFile=true` / `local://` 的本地书同步也受删除墓碑约束，重复上报返回 `skippedDeleted`，恢复必须显式 `force:true`（服务端同时清墓碑）；书架与进度上报按 `x-device-id` 记录 `addedBy`
- 客户端改动：本地墓碑双向同步 —— 服务端书架上一轮有、这一轮消失的书记成远端墓碑，自动同步不再推回；本机删过的书连同同名副本一起挡；`/api/m/books` 与 `/api/m/progress/batch` 解析 `skippedDeleted` 写进同步摘要；`FnReaderRemote.deviceHeaders` 统一带 `X-Device-Id`
- 新增设置项「恢复已删的书」：清空本机墓碑后按 `force:true` 重推一次；用户重新加回单本时该书自动 force 推送并清本地墓碑
- 服务端其余变更（电子书章节上限可配、`/api/m/bus` 别名、设备 24h TTL）纯服务端，不影响本端契约
- 实测：两仓 `:app:compileAppReleaseKotlin` 均通过；三包 aapt2 / apksigner 校验通过
- 版本：服务端 `4.0.16` → 客户端 `4.0.16.1` / versionCode `4001601`
**2026/11/30（4.0.15.1）**

- 上游在 4.0.13 后再连发 `v4.0.14`（`79fb9f31`，Web 换源弹窗空书名 / Undefined 修复）、`v4.0.15`（`4d79f8fe`，main，`2026-11-30T01:33:34Z`，墓碑宽松匹配与加书清墓碑）
- 服务端改动：`tombstone.js` 新增 `normName`（去空白/标点/书名号/常见前缀与扩展名并小写）、`removeByName`、`matchesName`；`linkLocalEbooksToShelf` 改用 `tombstone.matchesName`；网页显式加书时按书名清墓碑；`openSwitchSource` 只在对象带 `bookUrl` 与 `name` 时当作书籍
- 客户端判定：`docs/APP同步接口.md` 未在变更清单内，`/api/m/*` 契约零变化 —— 本版仅同步服务端版本，无客户端代码改动
- `4.0.10.1` 起的 `.nb` 客户端本地转 md（4 章 / 47 字，与服务端基准逐字节一致）保持不变

**2026/11/30（4.0.13.1）**

- 上游连发 `v4.0.11`（代理 md 绑定安全修复，未单独打 tag）、`v4.0.12`（`6acfbf05`）、`v4.0.13`（`bb317e0d`，main，`2026-11-30T01:07:58Z`，书架删除墓碑生效）
- 服务端改动：`bookUrl` 存在时 `tocHash` 必填、不一致返回 409 且不覆盖旧正文；`complete=0` 判定前移到覆盖/删除之前；删除电子书时回退 `shelf.localMd`；`linkLocalEbooksToShelf` 与 pending 升级尊重删除墓碑
- 客户端判定：`docs/APP同步接口.md` 未变 50,153 B，`/api/m/*` 契约零变化 —— 安卓客户端不传 `bookUrl/tocHash/complete`，不受上述收紧影响；本版仅同步版号，无客户端代码改动
- `4.0.10.1` 起的 `.nb` 客户端本地转 md（4 章 / 47 字，与服务端基准逐字节一致）保持不变
- 版本：服务端 `4.0.13` → 客户端 `4.0.13.1` / versionCode `4001301`
**2026/11/30（4.0.10.1）**

- 上游连发 `v4.0.9`（`23:02:05Z`）与 `v4.0.10`（`23:13:58Z`，main `2a38f00`）：阅读器性能优化 + 代理 md 按 TOC 绑定（`bookUrl/sourceUrl/tocHash/taskId/complete` 查询参数，响应新增 `bind`）；`complete=0` 的部分上传不再覆盖已有完整版本，返回 `skipped/complete-exists`
- 客户端判定：这两版对安卓客户端无强制变化（不传 `complete` 时行为与 4.0.9 一致），仅按版号规则跟到 `4.0.10.1`
- **`.nb` 改由客户端本地转 md**：新增 `FnReaderNb`，按 `FNBK1` 容器解析（magic + version + gzip 标志 + 40B bookId + JSON），段落兼容 `paras`/`paragraphs`/`text` 三种写法，拼装规则与服务端 `nb.js` 逐条对齐；传书时 `.nb` 先在本地转成 Markdown，按 `<书名>.md` 上传，不再走服务端 nb 分支（服务端该分支有已知缺陷：孤儿文件、假路径、不入库）
- 传书提示按真实结果给：`.nb` 显示「已转 Markdown 上传：书名.md（N 章 / M 字）」；`duplicate` 提示未重复上传；未入库时提示稍等重扫
- 版本：服务端 `4.0.10` → 客户端 `4.0.10.1` / versionCode `4001001`
**2026/11/30（4.0.8.1）**

- 上游 `v4.0.8`（`2026-11-29T22:24:04Z`，main `92ef5898`，`release(v4.0.8): 客户端 md 上传替代 nb；同名去重/覆盖`）
- 服务端把 `.md` 升为一等传书格式：`POST /api/m/ebook/upload?name=<书名>.md` 裸 body 上传 → 扫描 → `mdToChapters` 按 `#/##` 分章入库；同名同 size 重传返回 `duplicate:true` 不重复建书，不同 size 覆盖旧条目，不再生成「书名 (2).md」
- `.nb` 仍兼容：上传/扫描由服务端 `nb.js` 转 md；4.0.8 起官方推荐客户端直接传整本 `.md`（`docs/电子书解析引擎接入.md` 新增「客户端直接上传 Markdown（替代 .nb，4.0.8+）」）
- 客户端传书 `Content-Type` 改为按扩展名给：`.md` / `.markdown` → `text/markdown; charset=utf-8`，其余仍 `application/octet-stream`
- 客户端文件选择器补 `text/markdown`、`text/x-markdown`，`.md` 能直接选到；传书入口文案改为「md 最稳，nb 由服务端转换」
- 传书完成提示按服务端真实状态分支：`duplicate` 显示「未重复上传」；`sha1` 为空 / `discovered` 时明确提示「已接收但未入库，改传 .md 更稳」，不再谎报「已入库可直接读」；`.nb` 只有真正入库才提示已转 md，否则提示 4.0.8 推荐改传 `.md`
- 接口文档未变：`docs/APP同步接口.md` 仍 50,870 B；本次为传书通道路由与重名策略调整，`/api/m/*` 其余契约不变
- 自检：两仓编译通过，三包 `versionCode=4000801` `versionName=4.0.8.1`、无 debuggable
- 版本：服务端 `4.0.8` → 客户端 `4.0.8.1` / versionCode `4000801`
**2026/11/30（4.0.7.1）**

* 上游 `v4.0.7`（`2026-11-29T22:08:29Z`，main `c2daa33`，`release(v4.0.7): 搜索同名优先 + 阅读页换源按钮`），合并 4.0.6（阅读页中间正文区动态 Markdown、目录空/书源失效保留外壳）
* 接口文档未变：`docs/APP同步接口.md` 仍 50,870 B；`/api/m/search` 只调整返回顺序（书名同名优先、前缀其次、包含再次、稳定排序），字段与结构不变
* 服务端其余改动都在 Web UI（`server.js` 搜索排序、`app.js`、`index.html`、`style.css`、`manifest`），与客户端无关
* 本版仅同步服务端版本，无客户端代码改动；上版 4.0.5.2 的传书格式白名单修复（跟服务端 `formats` 走，`nb` / `md` 可传）已包含在内
* 自检：两仓编译通过，三包 `versionCode=4000701` `versionName=4.0.7.1`、无 debuggable
* 版本：服务端 `4.0.7` → 客户端 `4.0.7.1` / versionCode `4000701`

**2026/11/30（4.0.5.2）**

* 修传书格式白名单：原 `UPLOAD_EXTS` 写死 `pdf/mobi/prc/azw/azw3/epub/txt`，服务端 `GET /api/ebook/upload` 返回的 `formats` 从未被读取——服务端 `4.0.3` 起收 `md`、`4.0.5` 起收 `nb`（由服务端转 md），客户端却在上传前就拦掉了，4.0.5.1 的 `.nb→md` 回显分支因此不可达
* 改为以服务端 `formats` 为准：新增 `allowedUploadExts(info)`，解析 `formats` 数组（去前缀 `.`、统一小写）；服务端没返回或为空时回落到 `LOCAL_UPLOAD_EXTS`（原 7 种），老服务端行为不变
* 拒绝提示改成动态文案：`服务端只接收 pdf / mobi / … / md / nb，这个文件是 .xxx`，不再硬写 5 种格式
* 效果：`.nb` 可直接选文件上传，服务端转 Markdown 入库后回显 `.md` 文件名；`.md` 也能直接传；以后服务端加格式客户端自动跟上
* 自检：两仓编译通过，三包 `versionCode=4000502` `versionName=4.0.5.2`、无 debuggable
* 版本：服务端 `4.0.5`（未变）→ 客户端 `4.0.5.2` / versionCode `4000502`

**2026/11/30（4.0.5.1）**

* 跟进上游 `v4.0.3` → `v4.0.4` → `v4.0.5`（main `b584ce3`，2026-11-29T21:45:30Z，`release(v4.0.5): 服务端 .nb→md 内置转换`）
* 协议新增 §18「鉴权与访问模式（4.0.3+）」：默认 `accessMode=wan`，除 `/api/health`、`/api/login`、`/api/connect/pair` 外所有 `/api/*` 需 `X-Api-Token`、`?token=` 或登录 cookie `fr_token`；`lan` 模式仅私网免登录
* 鉴权变更点：`GET /api/config` 不再返回 `uploadToken`（改由 `GET /api/secrets` 读）；`/api/m/ebook/upload` 只认 `X-Upload-Token`/`?token=` 的上传令牌；`POST /api/config` 白名单（`apiToken`/`uploadToken`/`accounts`/`cookies`/`treClientToken` 不可写）；带 `Origin` 的跨站写请求 403
* 核对结论：客户端主链路本就按 `X-Api-Token` 头鉴权，传书令牌每次 `GET /api/ebook/upload` 现取并按 `X-Upload-Token` 发送、遇 `401 code:"upload-token"` 自动重取一次，未依赖 `/api/config` 的 `uploadToken`，§18 不改接口与字段
* 代码：`FnReaderRemote.explain()` 增加 401 登录门禁分支（正文含 `login`/`auth`/`accessmode`/`登录`），wan 模式没令牌时提示去网页登录取令牌或用「扫码接入」，不再笼统报「令牌不对」
* 代码：传书完成提示补齐 4.0.5——上传 `.nb` 后服务端已转 Markdown 入库时，状态里回显转换后的 `.md` 文件名
* 服务端同期（客户端契约不变）：4.0.4 `/api/m/ebook/part` 接受 TRE 令牌、TRE 配置归入「引擎与解析」并支持令牌有效期（天）；4.0.5 上传/扫描 `.nb` 由服务端转 `.md`（支持 FnParse FNBK1 容器），不再依赖大屏端转换
* 自检：两仓编译通过，三包 `versionCode=4000501` `versionName=4.0.5.1`、无 debuggable；4.0.3+ 的 wan 登录门禁尚未连实机验证（灰度端 1124 仍为 4.0.2）
* 版本：服务端 `4.0.5` → 客户端 `4.0.5.1` / versionCode `4000501`

**2026/11/30（4.0.2.1）**

* 跟进上游 `v4.0.0` → `v4.0.1` → `v4.0.2`（main `05ea98587`，2026-11-29T20:34:25Z，`release(v4.0.2): md 链路收口`）
* 协议新增 §17.9 扫码接入：二维码 payload 改为 `{v,type:"fnreader-connect",base,pairToken,expiresAt,caps}`，不再带 apiToken；App 扫码后调用 `POST /api/connect/pair` 用一次性配对码换令牌（10 分钟过期、单次使用、同 IP 10 分钟最多 10 次）
* 代码：设置 → 手机解析 新增「扫码接入」入口（复用内置 `ui/qrcode/QrCodeActivity`）；`FnReaderRemote.pair()` 负责换令牌，403 提示过期/已用、429 提示限流、404 提示服务端低于 4.0.1；4.0.0 及更早二维码仍带 `token`，扫到直接写入（过渡期兼容）；纯地址二维码只填地址
* 软总线：`/api/bus` 起返回每台设备 `score`（仅服务端计算），客户端只读展示
* 自检：两仓编译通过，三包 `versionCode=4000201` `versionName=4.0.2.1`、无 debuggable；配对流程尚未连 4.0.1 实例端到端联调，待灰度端升级后验证
* 版本：服务端 `4.0.2` → 客户端 `4.0.2.1` / versionCode `4000201`

**2026/11/30（3.4.8.1）**

* 同步服务端 FnReader `v3.4.8`（main `0f5869b`，2026-11-29T19:28:06Z）：软总线设备清理——24 小时无心跳自动剔除，新增 `POST /api/bus/device` 手动移除；TRE 自动发现把已连上的软总线设备按 `windows/tre@ip:port` 作为候选，不必再扫网段
* 同期并入 `v3.4.7`（`478bd10`）：修电子书扫描误清理——扫描根目录本身位于 `downloads/ebook` 时，不再把根目录内条目当误收录清掉，避免已 complete 的书每轮被删、重新登记、重复下发 TRE 解析
* 同期并入 `v3.4.6`（`f691550`）：设置页改 Chrome 风格左导航 + 卡片布局；TRE 解析端改为自动发现（局域网扫 8790 + 历史发现 + 手动优先），新增 `/api/tre/discover`
* 契约核查：`docs/APP同步接口.md` 48,212 B 与上版逐字节一致，软总线与构建指南文档亦未变；本版仅同步服务端版本，无客户端代码改动
* 版本：服务端 `3.4.8` → 客户端 `3.4.8.1` / versionCode `3400801`

**2026/11/30（3.4.5.1）**

* 同步服务端 FnReader `v3.4.5`（main `405a553`，2026-11-29T18:49:13Z）：TRE 远端解析接入（FnParse）——treClientUrl / serviceBase / 令牌 / 超时回落与测试按钮；扫描时下发解析、按 md 分片接收、无 toc 自动推导、按目录标题归章落库、卡死自动回落本机
* 同期并入 `v3.4.4`（`257928d`）：Markdown 阅读完善——本地 TXT 按 Markdown 标题分章、段落智能拼接、本地电子书返回 markdown、目录标题清理 `#`
* 契约核查：`docs/APP同步接口.md` 48,212 B 与 3.4.3 版逐字节一致，无字段变化；本版仅同步服务端版本，无客户端代码改动
* 版本：服务端 `3.4.5` → 客户端 `3.4.5.1` / versionCode `3400501`
**2026/11/30（3.4.3.1）**

* 同步服务端 FnReader `v3.4.3`（main `2c033cc`，2026-11-29T17:43:45Z）：阅读界面改 Markdown 排版，`docs/APP同步接口.md` 新增 §17.8「章节正文的 Markdown 字段」
* 协议：`GET /api/content`（含客户端章节接口）在 `paragraphs` 之外新增 `markdown`——同一章按 Markdown 拼接，段落之间空行，图片为 `![原页](/api/…)`；`paragraphs` 结构不变，旧客户端忽略该字段不受影响
* 客户端改动：`content` 任务回传在原 `paragraphs` 外增补 `markdown`（正文非空行按空行拼接），服务端「正文优先手机」时可直接落 Markdown；老服务端忽略新字段
* 兼容性：老客户端不传 `markdown` 时服务端仍按 `paragraphs` 渲染；本版未改阅读排版逻辑，Markdown 渲染由服务端阅读页与 Aa 开关负责
* 版本：服务端 `3.4.3` → 客户端 `3.4.3.1` / versionCode `3400301`
**2026/11/27（3.4.2.2）**

* 修复应用内「检查更新」永久提示「已是最新版本」：`AppUpdateGitHub` 解析 Release tag 时次版本乘 `10000`，而 `build.gradle` 的 versionCode 次版本乘 `100000`，导致 `v3.4.2.1` 只算出 `3040201`（真实 `3400201`），任何新版本都判成比当前小
* 修复后公式统一为 `大版本*1000000 + 次版本*100000 + 修订*100 + 构建`，与 `build.gradle` 完全同口径；`versionCodeOf("v3.4.2.1") = 3400201`，能正确提示更新
* 实测：MuMu 装 3.2.0.1 原包（清数据）复现「已是最新」；json-path 2.8.0 探针复算确认公式差异
* 服务端仍为 FnReader `3.4.2`，客户端构建号顺延 `3.4.2.2` / versionCode `3400202`
* 注意：已装 ≤3.4.2.1 的机器因老代码公式错误无法自更新到本版，需手动下载一次；本版起恢复正常

**2026/11/27（3.4.2.1）**

* 同步服务端 FnReader `v3.4.1`（main `fa03949`，线上运行 `3.4.2`）：`docs/APP同步接口.md` 新增 §17.2.2「本地小说文件绑定（3.4.1+）」
* 客户端改动：本地书回传的 `bound`/`pending` 计数回显，回传摘要显示「已绑定 N 本、待扫描 M 本」；老服务端缺省按 0 处理，不影响原有逻辑
* 绑定口径：服务端按 `fileName || name` 查 ebook 索引（忽略扩展名/书名号），命中绑 `ebook://<sha1>`，未命中登记 `local://<normBookName>` pending，电子书扫描完成后自动升级并保留进度；`bookUrl` 继续用 `file://`，每次按文件名重绑、幂等不重复建书
* 服务端 3.4.0/3.4.2 变化：内置 Node 运行时 v22.12.0（去 nodejs_v26 依赖）、正文替换误伤保护（缩水 <55% 回退原文）、封面客户端优先/死链过滤、书源同步分页与类型规范化、软总线负载均衡
* 书源同步分页（`nextSince`/`truncated`）与 `pull` 字段级合并沿用 3.3.5.1
* 版本号按服务端 `3.4.2` 对齐为 `3.4.2.1` / versionCode `3400201`（3.4.0.1 为过渡版，已由 prune 清退）
* 校验：Pro arm64/armv7 与 A4 三包本地构建，包名/版本/签名/debuggable/包内日志静态校验通过

**2026/11/27（3.3.5.1）**

* 同步服务端 FnReader `v3.3.5`（main `7adf7fe`）：`docs/APP同步接口.md` 新增 §17.2.1「同步细节（0.1.50+）」，`docs/软总线路由与权重.md` 补高低分设备分担口径，`/api/m/*` 无新增客户端必填字段
* 书源同步改分页循环：从 `since` 起拉，`truncated=true` 时用 `nextSince` 继续，GET 与 POST 两条路径都拉到 `truncated=false`（服务端单次最多 500 条）
* `pull` 落库改字段级合并，不再整行 REPLACE：源定义字段取服务端，`enabled`/`enabledExplore`/`enabledCookieJar`/`customOrder`/`respondTime`/`bookSourceGroup` 保留本地，`lastUpdateTime` 取双方较大值
* 新增本地书回传：导入的 txt/epub/pdf（`origin=loc_book` 或 `file:`/`content:` 路径）不再被过滤，推送带 `localFile=true` 与 `fileName`，由服务端扫 ebook 目录按文件名绑定关系；老服务端会忽略这类条目，不影响网文同步
* 服务端 3.3.0–3.3.5 变更：封面链路重构（客户端封面优先、只存相对路径、按请求 Host 返回绝对地址、死链过滤、批量刷新跳过客户端封面）、书源同步加固（时间戳相同不回传、类型与布尔规范化、坏源过滤）、软总线低分设备参与分担、正文抽取兜底（本地结果过短回退通用抽取，仍失败明确报错）
* 版本号按服务端 `3.3.5` 对齐为 `3.3.5.1` / versionCode `3300501`
* 校验：Pro arm64/armv7 与 A4 三包本地构建，包名/版本/签名/debuggable/包内日志静态校验通过

**2026/11/23（3.2.0.1）**

* 同步服务端 FnReader `v3.2.0`（main `4392041`）：`/api/m/*` 无新增客户端必填字段，`docs/APP同步接口.md` 仅补 0.1.25+ 多源缓存合并规则说明；`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未变
* 服务端 3.2.0：同书多客户端/多书源缓存合并，章节取并集、正文留多版本，8 源并发不分裂；新增「书籍」页与本地 .nb 缓存清单；设置页重排、IPv6 独立成行、书源导入链接修复；增量哈希/流式导出/Python 池扩核，修复阅读接入详情 404
* 客户端跟进：FnReader 同步通知分道、同步记录页、空书源过滤；配置菜单改分组列表，IP/TOKEN 弹框、TOC/TRE 滑动开关、单行动作与进度框
* 版本号按服务端 `3.2.0` 对齐为 `3.2.0.1` / versionCode `3200001`
* 校验：Pro arm64/armv7 与 A4 三包本地构建、包名/版本/签名/debuggable/包内日志静态校验通过；debug 包 MuMu 启动、阅读、书籍详情滚动通过

**2026/11/22（3.1.4.1）**

* 同步服务端 FnReader `v3.1.4`（main `b230d8e`）：客户端 `/api/m/*` 契约未变，`docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`
* 服务端 3.1.0–3.1.4 主要变更：TOC 规范化转 Python（兼容 Python 3.9 / `vendor39`）、电子书扫描跳过 cache/covers/tmp、失效书架电子书清理、索引为空时先清幽灵书再补索引；`docs/软总线路由与权重.md` 仅补服务端回传解析容错，无新增客户端必填字段
* 客户端修复：`FnReaderAutoSync.runSources` 遇 404 从永久跳过改为 6 小时时间戳退避，成功同步后自动清除；旧值 `1` 自动按过期处理，服务端升级后无需重装
* 新增 `docs/客户端书源反向同步.md`：`/api/m/sources` / `/api/m/sources/sync` 字段、5 分钟同步预期与验收步骤
* 版本号按服务端 `3.1.4` 对齐为 `3.1.4.1` / versionCode `3010401`
* 校验：Pro arm64/armv7 与 A4 三包本地构建通过；MuMu Android 12（x86_64 + ARM 翻译）安装启动通过；服务端契约未变，未新增字段

**2026/11/22（3.0.10.1）**

* 同步服务端 FnReader `v3.0.10`（main `255c51c`）：本版仅同步服务端版号，无客户端代码改动
* 服务端本段变更：`3.0.9` 修复 TXT 导出占用 Python 进程池导致分章超时，导出改独立一次性进程、60s 硬超时、超 4000 章回 JS，stdin EPIPE 不再触发 uncaughtException；`3.0.10` 启动脚本逐个探测 nodejs v22/v24/v20/v26 与系统 node 并校验，跳过损坏运行时，修复全新安装启动失败
* 上述均为 Web UI / 服务端内部实现，`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` blobs 均未变；`/api/m/*` 契约不变，客户端回传、软总线、封面/书源/缓存通道沿用 3.0.2.1
* 版本号按服务端 `3.0.10` 对齐为 `3.0.10.1` / versionCode `3001001`
* 校验：三包版本、签名、包内日志静态校验通过；本版无客户端代码改动，未重复做真机实发回传验证

**2026/11/22（3.0.8.1）**

* 同步服务端 FnReader `v3.0.8`（main `eb15a61`）：本版仅同步服务端版号，无客户端代码改动
* 服务端本段变更：书城缺封面/简介/评分自动补全；TXT 导出改由 Python 处理；导出全部改为异步任务并新增 `/api/export/books-txt/status` 进度接口；TOC 客户端代理解析优先级最高；引擎探测带超时并后台启动
* 上述均为 Web UI / 服务端内部实现，`docs/APP同步接口.md` 与 `/api/m/*` 契约未变；客户端回传、软总线、封面/书源/缓存通道沿用 3.0.2.1
* 版本号按服务端 `3.0.8` 对齐为 `3.0.8.1` / versionCode `3000801`
* 校验：三包版本、签名、包内日志静态校验通过；本版无客户端代码改动，未重复做真机实发回传验证

**2026/11/22（3.0.2.1）**

* 按 `3.0.x更新与客户端适配清单.md` 补齐自动回传：加书/改书 2 秒防抖回传书架，翻页/退出/切后台 3 秒防抖回传进度
* 新增独立封面上传 `POST /api/m/cover`：`bookUrl/mime/data:image/...;base64,...`，单张上限 8 MB；接口 404 时自动停用
* 书源自动同步加入本机删除 `deleted` 队列与快照比较，旧书源 `lastUpdateTime<=0` 自动补当前时间戳
* 自动补推服务端缺失的本地书，按书名归一化去重，同名不同源跳过；服务层每轮按水位批量补进度
* 版本号按服务端 `3.0.2` 对齐为 `3.0.2.1` / versionCode `3000201`

**2026/11/22（2.6.30.1）**

* 修复书架中 `origin` 为空的书（显示为「手机缓存」）打开报「未找到书源」：新增 `BookSourceResolver`，按 `bookUrl` 的 host 匹配已启用书源的主域，命中后回写 `origin/originName` 并落库
* `ReadBook.upWebBook` 改用解析器；`FnReaderAutoSync.mergeShelf` 对空 `origin` 或找不到源的书先解析，仍为空则跳过导入，避免把坏数据写进书架
* 修复书源自带 Referer 被 `bookUrl` 覆盖导致的接口书 `incorrect referer`
* 软总线跟进 2.6.19 / 上游 3.0.0：领任务时上报 `cores` / `mem` / `inflight` / `supports`，服务端据此算能力初值分并按 `book`/`content`/`media` 切额度
* 按服务端下发的 `timeoutMs` 收手：`cover`/`intro` 7 秒、`bookinfo` 9 秒、其余按经验值；老服务端没下发时自动回落
* 版本号对齐上游 3.0.0：`2.6.30.1` / versionCode `2063001`

**2026/11/17（2.6.18.2）**

* 跟进上游 `ecf0408..c3922a3` 两份文档提交：本版**仅跟进文档，无代码改动**
* `docs/软总线调试APK.md` 补充 `/api/bus` 设备字段 `id/name/model/version/lastSeen/handled/enabled/debug/online/idle` 及 `pending/recent/usage`；这些是面板⑦的只读信息，`/api/m/*` 路径、字段、鉴权、任务类型均未变
* 三份重点文档 SHA 未变；`AGENTS.md` 的工具约定只适用于上游环境，不影响本客户端
* 同步校正文档口径：cover/intro 当前落客户端 default 20 秒超时，bookinfo 仍为 9 秒；本版未改超时代码

**2026/11/17（2.6.18.1）**

* 跟进服务端 2.6.17 / 2.6.18「软总线加权路由 + 在途泄漏修复」，本版有真实代码改动
* 软总线新机制：任务分 `book`（search/toc/rank）、`content`（content/ebook）、`media`（cover/intro/bookinfo）三类，服务端按设备隐藏性能分（0–100，不对外暴露）路由；领取即锁定 30 秒，其它设备不重复领；每台设备在途上限高分 3 / 低分 2；2.6.18 按实际锁定任务重算在途数，修复异常路径把设备卡死
* 新增拆分任务 `cover` / `intro`：payload 与 bookinfo 相同 `{bookUrl, source, name, author}`，客户端已实现——`cover` 只回 `coverUrl`，`intro` 回简介与元数据；bookinfo/cover/intro 共用同一次详情抓取，拿不到的字段省略
* 回结果幂等：`submit()` 识别服务端返回的 `duplicate`（重复回传，正常不重试）与 `stale`（锁过期被别的设备领走，不重试）；`ignored` 仍按调试设备失败处理
* 客户端线程池与超时不变（18 / 18 / 23 / 23 / 9 秒），cover/intro 走简介队列，不与检索抢线程

**2026/11/17（2.6.16.1）**

* 跟进服务端 2.6.14 / 2.6.15 / 2.6.16 三版：本版**仅跟进文档，无代码改动**
* 2.6.14：开启「优先手机解析」后，章节正文也优先走软总线（手机在线时先让手机解析，失败再回退本机）；`/api/bus` 新增
  `usage` 统计（phoneSearch / phoneToc / phoneContent / localToc / localContent），能看到手机解析跑了多少
* 2.6.15：修掉「开了手机代理仍优先本地」——搜索先问手机，再跑本机 Python / Node；正文也提前到「本机无书源」之前尝试手机
* 2.6.16：规则引擎加递归保护，书源规则自我引用最多 200 层，超过返回 502「书源规则递归过深，已中止解析」，不再 500 / 爆栈
* 客户端契约零变化：`docs/APP同步接口.md`（33 802 B）与 `docs/更新日志.md`（25 298 B）本轮零改动，`remote.js` 未改，
  `/api/m/*` 的路径、字段、令牌、任务类型、超时（18 / 18 / 23 / 23 / 9 秒）全部照旧，2.6.13.1 的客户端逻辑可直接对接 2.6.16 服务端
* 本机实测：MuMu 装本包后「我的 → 接入 FnReader 服务器」连上 `http://IP:1122`，显示「已连接 FnReader 2.6.15（保活中）」，菜单与同步项正常

**2026/11/17（2.6.13.1）**

* 跟进服务端 2.6.13「扩展调试设备识别（busmon 等）」：调试设备判定由原来的「ID 含 bus-debug/debug 或名称含调试」放宽为
  ID 含 `bus-debug` / `busmon` / `monitor` / `mock` / `fake` / `e2e` / `debug`，或名称含「调试」「监控」「测试机」
* 客户端可执行改动只有提示文案：回传被忽略（`ignored:true`）时抛出的失败原因按新规则列出全部关键字，用户一眼能看出自己踩了哪条
* 服务端同时修掉调试工具把真实书籍目录写成 `http://debug.local/...` 的问题（调试设备不再参与真实解析），本机不受影响
* 接口形状未变：`pending` 仍是 `{jobs, waitMs, debug}`，`result` 仍回 `{ok:true, accepted:false, ignored:true, reason}`；
  任务类型、超时（18 / 18 / 23 / 23 / 9 秒）、`X-Api-Token` 全部照旧，本次不动代码逻辑
* 手机解析改成**多线程**：Pro 面向 8 核 / 2 大核（A72 及以上）的高性能机，按 CPU 核数自适应开解析线程——
  8 核及以上 6 条、6 核 4 条、4 核 3 条、再低 2 条；搜索 / 目录 / 正文 / 榜单真正并行跑，一个慢源不再堵住后面的任务
* **封面与简介（`bookinfo`）单独一条线程池**：8 核机 2 条、其余 1 条，固定不排在检索任务后面，补简介和补封面不再被解析队列拖住
* 电子书整本解析独占 1 条线程，避免吃 CPU 的 ebook 任务抢走检索与简介的线程
* 超时、回传格式、令牌、错误码全部不变；解析失败仍按原样回 `ok:false` + 原因，服务端行为不受影响

**2026/11/17（2.6.12.1）**

* 跟进服务端 2.6.12「软总线忽略调试设备回传」：调试设备（ID 含 `bus-debug` / `debug`，或名称含「调试」）的回传一律丢弃，任务留给真机或超时
* 领任务 `GET /api/m/remote/pending` 响应新增 `debug` 字段：客户端现在解析它，命中调试规则时通知栏提示「本机被服务端识别为调试设备，回传会被忽略，请改设备 ID / 名称」
* 回结果 `POST /api/m/remote/result` 新增 `{ok:true, accepted:false, ignored:true, reason}` 回执：客户端识别为明确失败并抛出原因，不再静默当成功
* 调试任务只投递给调试设备（`payload.debug=true`），真机不再收到；本机默认设备 ID 取 androidId、名称为机型，正常不会被判成调试设备
* 其余契约未变：任务类型 `search` / `toc` / `content` / `rank` / `bookinfo`、超时 18 / 18 / 23 / 23 / 9 秒、`X-Api-Token` 与传书 `X-Upload-Token` 照旧

**2026/11/17（2.6.11.1）**

* 本版仅跟进文档，无代码改动：服务端 2.6.11 把应用信息里的开发者 / 维护者 / 发布者统一改为 `TZYLXS`
* `docs/fnos-fpk-build.md` 的 `maintainer` / `maintainer_url` / `distributor` 示例同步换成 `TZYLXS`；`legado-web/manifest`、`web/index.html` 只动了这几行元信息
* `docs/APP同步接口.md` 仍是 33802 B / `e04f3466…` 零改动，`docs/更新日志.md` 也未变；只有 `docs/更新日志.txt` 新增 2.6.11 一段
* 新增 `docs/软总线调试APK.md`（207 行，配 `tools/bus-debug-app` 调试 APK），是给调试机单独装的小工具，与两端客户端契约无关
* 契约复核：任务类型 `search` / `toc` / `content` / `rank` / `bookinfo`、超时 18 / 18 / 23 / 23 / 9 秒、`X-Api-Token` 与传书 `X-Upload-Token`（现取）全部未变

**2026/11/17（2.6.10.1）**

* 本版仅跟进文档，无代码改动：服务端 2.6.9 把设置页「其它地址」的 IPv4 / IPv6 分行显示，2.6.10 再把 IPv6 拆成独立一行 + 独立复制按钮（IPv4 的复制只复制 IPv4，并过滤掉 `[::1]` 回环）
* `docs/APP同步接口.md` 仍是 33802 B / `e04f3466…` 零改动，`docs/更新日志.md` 也未变，只有 `docs/更新日志.txt` 新增 2.6.9 / 2.6.10 两段
* 改动面只有 `legado-web/app.js`（+26/−4）、`index.html`、`manifest` 版本串；`server.js` 与全部 `/api/m/*` 一个字没动
* 契约复核：软总线任务类型仍为 `search` / `toc` / `content` / `rank` / `bookinfo`，超时 18 s / 18 s / 23 s / 23 s / 9 s 未变；`X-Api-Token` 与传书令牌现取（`X-Upload-Token`）未变

**2026/11/16（2.6.8.1）**

* 本版仅跟进文档，无代码改动：服务端 v2.6.8 只把监听从 `0.0.0.0` 换成 `::`（IPv4/IPv6 双栈），设置页「其它地址」多列出本机公网 IPv6，方便手机用流量直连
* `docs/APP同步接口.md` 零改动（33802 B / `e04f3466…`）；`docs/更新日志.txt` 新增 2.6.8 一段，另多了一份 `docs/fnos-fpk-build.md`（FPK 打包上架指南，纯文档）
* `/api/m/info` 只是多返回一个 `ipv6Lans` 数组（只含 `2xxx` / `3xxx` 开头的公网 IPv6），App 只取版本号，新增字段忽略即可
* 契约复核：软总线任务类型仍为 `search` / `toc` / `content` / `rank` / `bookinfo`，超时 18 s / 18 s / 23 s / 23 s / 9 s 未变；`X-Api-Token` 与传书令牌现取（`X-Upload-Token`）未变；IPv4 连接照常

**2026/11/16（2.6.7.1）**

* 本版仅跟进文档，无代码改动：服务端 2.6.6 / 2.6.7 两版的 `docs/APP同步接口.md` 一行未动（33802 B / `e04f3466…`），`docs/更新日志.txt` 新增这两段（`.md` 自 2.6.0 起服务端只写 `.txt`）
* 2.6.6：净化规则（替换·屏蔽）现在对客户端接口 `/api/m/content` 同样生效，App 正文与网页一致；回传的 `title` / `paragraphs` 字段名与结构不变，只是内容已被服务端洗过，客户端不用改
* 2.6.7：服务端新增「离线缓存」页、`GET /api/ebook/export`（整本 TXT 导出）、`GET /api/update/check`（启动检查 GitHub 最新 Release）——三个新入口都只在网页端用，App 侧没有对应界面
* 契约复核：软总线任务类型仍为 `search` / `toc` / `content` / `rank` / `bookinfo`，超时 18 s / 18 s / 23 s / 23 s / 9 s 未变；`X-Api-Token` 鉴权与传书令牌现取（`X-Upload-Token`）未变

**2026/11/15（2.4.4.1）**

* 新增「传书到飞牛」：本机电子书（pdf / mobi / azw3 / epub / txt）直接推上去，上传令牌每次现取

**2026/11/15（2.4.3）**

* 新增目录先行：解析电子书时只回传目录，正文按章按需补齐
* 新增按章回传：飞牛请求某章时，手机用本地原文件取出该章回传，配合服务端的按需补章

**2026/11/14（2.0.6）**

* 新增软总线 `ebook-parse` 任务：飞牛扫到 EPUB/MOBI 时把整本文件发给手机，手机解析成 `fnreader.ebook.v1` JSON 分片回传，服务端只按 JSON 渲染；PDF/TXT 仍由服务端本机解析
* 新增 `FnReaderEbook`：EPUB（container/OPF/spine/nav+NCX）与 MOBI6（PalmDOC 压缩 1/2、EXTH、h1~h3 切章）本地解析，段落类型 p / h1~h6 / quote / hr / img，与草稿 `docs/软总线电子书解析设计.md` §5 一致；KF8/AZW3 明确返回 `kf8-unsupported`
* 解析队列独立：电子书任务不占 search/toc/content 的 2 个并发；下载支持 Range 续传，分片按 50 章 / 2MB 切分，单片远低于服务端 8MB 上限
* 失败语义：drm / corrupt / unsupported / kf8-unsupported 原样回传，服务端不再本地重试；网络或超时失败由服务端自动兜底本机解析

**2026/11/14（2.0.5）**

* 本版仅跟进文档，无代码改动：服务端 `docs/更新日志.md` 新增 2.0.7 / 2.0.8 / 2.0.9 三段，`docs/APP同步接口.md` 未变（`68e3f7954681`，29343 B）
* 2.0.7：`<下载目录>/cache` 下同一本书不再生成「书名 (2)(3)…」，重复同步复用原目录；启动时自动合并历史重复目录，新增 `/api/cache/dedupe`
* 2.0.8：去重逻辑改为异步、只由 `/api/cache/dedupe` 触发，避免扫描大量目录卡住服务；重复同步复用原目录
* 2.0.9：按「书名+作者」归并跨书源同名目录，合并改用 rename（同盘瞬时）；已把 NAS 上 1641 个重复目录清到 158 个
* 客户端无需改动：这三段全是服务端缓存落盘与目录去重，`/api/cache/dedupe` 由服务端自己调；`shelf` / `search` / `toc` / `content` / `progress` / `sources/sync` / `cover` / 封面与书源上传的路径、字段、鉴权、超时都没变
* 超时照旧：`JOB_TIMEOUT_SEARCH/TOC = 18000L`、`JOB_TIMEOUT_CONTENT = 23000L`、`JOB_TIMEOUT_BOOKINFO = 9000L`；软总线任务类型仍为 search / toc / content / rank / bookinfo

**2026/11/14（2.0.4）**

* 本版仅跟进文档，无代码改动：服务端 `docs/更新日志.md` 新增 2.0.5 / 2.0.6 两段，`docs/APP同步接口.md` 未变（`68e3f7954681`，29343 B）
* 2.0.5：加入书架后立即抓完整目录（强制 `refresh`、含分页），服务端后台补全并广播，按钮显示章数
* 2.0.6：加入书架立即抓完整目录，有手机在线优先走软总线（能过反爬），无设备或失败自动回落本机解析；按钮与提示显示章数和来源
* 客户端无需改动：`toc` 任务本来就是每次现抓整本目录（`WebBook.getChapterListAwait`，按 `nextTocUrl` / 页面「下一页」翻页，上限 40 页），没有缓存、天然等同服务端说的 `refresh`，收到任务即回 `chapters` 全量
* 超时全部照旧：`JOB_TIMEOUT_TOC = 18000L`（服务端等 20 s）、`JOB_TIMEOUT_CONTENT = 23000L`、`JOB_TIMEOUT_BOOKINFO = 9000L`

**2026/11/10（2.0.3）**

* 本版仅跟进文档，无代码改动：服务端 `docs/更新日志.md` 新增 2.0.3 / 2.0.4 两段，`docs/APP同步接口.md` 未变，客户端 `toc` / `search` / `content` / `bookinfo` 任务契约全部保持原样
* 2.0.3：目录引擎分页上限 5 → 40 页，带循环检测；书源没写 `nextTocUrl` 时按页面「下一页」链接兜底，没有新章节即停
* 2.0.4：Python 解析引擎的目录同样支持分页，桥接层按 `nextTocUrl` / 页面「下一页」循环抓取（上限 40 页、去重、无新增即停）
* 实测（服务端 2.0.4，`GET /api/toc?url=…&refresh=1`）：单书源《群星之子逃婚录》此前只回 50 章，现在一次回完全部目录，末条为「第3139章 白骨王座（三更）」，按标题去重后 1610 条
* 服务端等手机仍是目录 20 秒 / 正文 25 秒，客户端侧 `JOB_TIMEOUT_TOC = 18000L` 不用改：分页由服务端自己做，手机只管交目录

**2026/11/10（2.0.2）**

* 软总线拆队列：`bookinfo`（简介/封面补全）走独立队列、单并发，不再和 search / toc / content 抢并发；搜索被慢源拖住时，简介与封面照样准时回传
* 检索队列（search / toc / content / rank）固定 2 并发，慢源只堵自己那一路，不会把整条待命堵死
* `bookinfo` 超时从 23 秒收紧到 9 秒，对齐 `docs/APP同步接口.md` 18.2 的「超时 10 秒」：手机先放手，服务端按时按原样返回，不再白等一个啃不动的详情页
* 跟进 `docs/APP同步接口.md` 新增第 18 章「简介补全：让手机把书籍详情带回来」：任务 payload（bookUrl / source / name / author）与回传字段（intro、author、coverUrl、kind、wordCount、lastChapter、totalChapterNum）逐项核对一致；`source` 为空时按 bookUrl 的 host 匹配本机书源，服务端 `via: phone` 回写书架
* 紧跟服务端 `docs/更新日志.md` 2.0.2：本客户端不改服务端行为，只对齐上述总线任务；上一版 2.0.1 的书架去重 / 删除墓碑 / `bookinfo` 字段照旧

**2026/11/10（2.0.1）**

* 适配 FnReader 服务端 2.0.1 新增软总线任务类型 `bookinfo`（详情/简介补全）：回传 intro、author、coverUrl、kind、wordCount、lastChapter、totalChapterNum，拿不到的字段一律省略不填；任务里 source 为空时用 bookUrl 的 host 匹配本机书源
* 「lean LEDE 更新日志」「给 lean 许愿（GitHub）」两条入口从「我的 → 设置」页移到「订阅」页右上角菜单，设置页恢复 1.10 样式
* ⑧ 上传本机缓存、⑨ 书源双向同步改为自动执行：服务端可连通即自动开启，每 5 分钟一轮，设置面板里这两个按钮已移除
* 缓存上传增加完成度判断：整本已下完才上传，未下完的计入「待命」；通知栏汇总「上传 N 本 / 待命 M 本未下完」
* 启动页换成「飞牛阅读」竖版毛笔字
* 书架上同名（不同书源）的书只留一本：优先保留本地已有 `.nb` 缓存的那本，其余副本的阅读进度先并过去再删掉；推送与自动同步都按这个规则取书
* 用户手动删掉的书不会被自动同步补回来：同步时记住上一轮服务端推过的书，本地已删的记成墓碑，之后服务端再推同一本一律跳过（通知栏显示「跳过已删 N 本」）

**2026/11/10（1.11）**

* 新增 **lean LEDE 更新日志订阅**：`coolsnowwolf/lede` 没有独立的 CHANGELOG（`CHANGELOG.md` / `CHANGELOG` / `CHANGELOG.txt` / `docs/README.md` 全部 404），它的「更新日志」就是 master 分支的提交历史
  - 内置订阅 `https://github.com/coolsnowwolf/lede/commits/master.atom`（GitHub 官方 Atom 源，分组「固件」、`customOrder=6`），在「订阅」里直接看最近改动；「我的」页也加了同名入口，点一下直接打开
  - 内置 RSS 解析器补上 **Atom（`<entry>`）** 支持：`<entry>` 与 RSS 的 `<item>` 同等进条目态；`<link>` 认 `href` 属性（取 `rel="alternate"`）、`<summary>`/`<content>` 映射摘要与正文、`<updated>`/`<published>` 的 ISO 8601 时间转本地 `yyyy-MM-dd HH:mm`、标题压成一行 —— 此前这种 Atom 源解析出 0 条，订阅加进去是空白
  - 内置源用「只补缺失」的写入方式，不碰用户自己增删的订阅（不会像默认源那样每次升级把删掉的源塞回来）
* 新增 **给 lean 许愿（GitHub）**：`我的` → `给 lean 许愿（GitHub）`，一个输入框 + 提交按钮，登录后一键把许愿做成 PR 提到 `coolsnowwolf/lede`
  - PR 流程：`GET /user` 认人 → 没 fork 先 `POST /repos/coolsnowwolf/lede/forks` 并等复制完成 → 在 fork 的 master 上建 `wish-<时间>` 分支 → 写 `wishlist/<时间>-<账号>.md` → `POST /repos/coolsnowwolf/lede/pulls`（`head=<账号>:<分支>`，`base=master`）
  - 兜底 **改发 Issue**：不想等 fork 就直接 `POST /repos/coolsnowwolf/lede/issues`
  - Token 只存本机 SharedPreferences，不进备份、不写日志；点「退出登录」立刻清掉
  - 权限要求：classic token 勾 `public_repo`；细粒度 token 需 `Contents` 读写 + `Pull requests` 读写，还要 `Repository creation` 才能自动 fork（缺权限时界面直接回显 GitHub 原文与建议，不吞错）
* 「我的」页新增两条入口：`lean LEDE 更新日志`、`给 lean 许愿（GitHub）`
* FnReader 侧：服务端 `1.11.3` 的 `docs/APP同步接口.md` 本轮无新增字段/接口，软总线任务类型与超时未变，本版未改 FnReader 对接代码（1.10 已跟进的文档改动照旧）
* 版本号 1.11（versionCode 11100），与阅读Pro / 安卓 4.0 同步

**2026/11/10（1.10）**

* 跟进 FnReader `docs/更新日志.md` 新增的 **1.11.3（2026-11-10）**：服务端修 legado-py 缺陷清单——补 `applyReplaceRules`（正文净化）、`formatJs` 结果生效、脚本/测试目录名统一、日志写入 `docs`、README 版本自动同步
  - 全部是服务端 Python 侧改动；`docs/APP同步接口.md` 本轮**未变**（27458 B / SHA256 `7b46d6a625031f31…`），接口路径、回传字段、鉴权方式、软总线任务类型与超时都没有变化
  - 因此本版**仅跟进文档，无代码改动**；服务端实测 `GET /api/m/info` → `version:"1.11.3"`，端点仍是旧十条（`/api/m/shelf` … `/api/m/legado/toc`）
* 正文净化 `applyReplaceRules` 与 `formatJs` 都在服务端执行，本机 `/api/m/content` 拿到的已是净化后的正文，客户端不再叠一层（避免二次净化把分段拆乱）
* 版本号 1.10（versionCode 11000），与安卓 4.0 版同步

**2026/11/09（1.9）**

* 跟进 FnReader `docs/APP同步接口.md` 新章节（服务端已到 `1.11.2`）：
  - **§15 每日推荐（`GET /api/daily`）**：榜单按「起点 → 纵横 → 17K」依次取，6 小时缓存；起点有反爬（返回 202 挑战页）时，服务端会先让软总线上的在线手机代抓（任务类型 `rank`）
  - §16 缓存同步、§17 书源双向同步：1.8 已按此实现（`layout:"legado"` + `chapters[].raw` 原文、`lastUpdateTime` LWW），本版复核协议无差异，未改代码
* 软总线新增 **`rank` 任务**：收到 `payload={url}` 就用浏览器 UA 抓榜单页，按起点推荐榜（`.book-img-text li` / `.rank-list li`）、纵横（`.zh-modules-rank-book`）、17K（`/book/<id>.html`）三套结构解析，回传 `{source,url,books:[{rank,name,url,author,cover,score}]}` 给服务端当「每日推荐」数据
  - 反爬页（正文不足 10 KB）或解析出 0 本都回 `ok:false` 并给出原因，服务端自动降级到纵横 / 17K，不影响网页端出榜单
  - 起点榜单任务超时按正文同档 23 秒；`rank` 只抓页面不碰本机书源，失败不会拖住别的任务
* 菜单 ⑨「书源双向同步」文案补一句「服务端更进的版本会覆盖本地（`pull`/`pullDeleted`）」，与 §17.4 的建议流程对齐
* 其余回传字段、接口路径、鉴权方式（`X-Api-Token` 一律走请求头）未变

**2026/11/08（1.8）**

* 修复 1.7 同步给飞牛的书在网页端打不开（提示「没有书源」、目录空、正文读不出）：根因是加书时 `origin` 传空、`originName` 传占位「手机端」，服务端靠 `book.origin` 取目录和正文
  - 推书 `origin` 一律填书源真实地址（`BookSource.bookSourceUrl`，如 `http://www.qiushu.info`），`originName` 填该源名（如 `🎉 狗狗书籍`）
  - 确实拿不到 origin 时，先用 `bookUrl` 的 host 去书源列表匹配同宿主书源（多源取同名那条），再退按源名唯一匹配；都匹配不到才留空，并在结果里报「无匹配书源 N 本」
  - 搜索页 / 临时跳转（`/search`、`?q=`、`&q=`、`?wd=`、`?keyword=`、`/so/` …）不算书籍详情页，直接跳过并报「非详情页跳过 N 本」
* ⑧ 缓存载荷按 §16 补齐：`layout:"legado"` + `chapters[].file` + `chapters[].raw`（`.nb` 原文，不做任何处理）+ `origin`/`originName`；即使 origin 补不上，也能靠章节原文离线读正文
* 封面：本机没有封面文件、或飞牛那边的封面还是源站外链（不是 `/api/covers/` 本地副本）时，② 会现下封面转 base64 补推一次（先不带 Referer 试，再退图片域名 / 书源地址；服务端把图片也 gzip 压过的自动解一层），网页书架与 `cache/<书名>/` 都有图
* ⑨ 每次改/删书源都带 `lastUpdateTime = 现在`：本地改过的按 `bookSourceUrl` 推给飞牛，本机删掉的推 `deleted`（靠书源地址快照识别）；服务端更进的版本 `pull` 回本地覆盖
* 菜单 ② 文案写明 origin 规则；⑧ 文案补 `layout:legado + chapters[].file/raw + origin`；⑨ 文案补「最后一次修改为准 / 删除也同步」
* 版本号 1.8（versionCode 10800），与安卓 4.0 版同步
* 真机验证（MuMu 模拟器 + FnReader 1.11.1 / 1.11.2）：书架 9 本 origin 全部等于书源 `bookSourceUrl`、originName 与源名一致；6 本目录与正文可读（5227 / 858 / 12 / 1674 / 1375 / 922 章）；⑧ 落盘 `cache/<书名>/meta.json`（`layout: legado`、`chapters[].raw` 原文、`raw/*.nb`）；5 本封面落 NAS `covers/` 并改指向 `/api/covers/`；⑨ 双向：本机改名推送后服务端即变，服务端改名后本地被覆盖

**2026/11/08（1.7）**

* 适配 FnReader 1.11.0 新规范（服务端 `APP同步接口.md` 新增 §16 缓存同步、§17 书源双向同步）
* 新增 ⑧ 上传本机缓存到飞牛（网页离线读正文）：把 `book_cache` 里已下载章节的 `.nb` 原文（不去标签、不补缩进）连同章节图片、封面一起 POST `/api/m/cache`
  - 服务端落 `cache/<书名>/`：`meta.json` + 转码后的 `0001 章节名.txt` + `raw/` 原文件 + `images/`，之后网页阅读直接读本地文件、不再回源
  - 整本一次上传，单次请求超过 30 MB 的本子自动跳过；本机没有已缓存章节时提示「先在阅读里下载几章」
* 新增 ⑨ 书源双向同步（最后一次修改为准）：按 `lastUpdateTime` 双向对齐，服务端更进的版本拉回本地覆盖，服务端删掉的同步删本地
  - **首次接入走一次性合并上传**（`POST /api/m/sources`，按 `bookSourceUrl` 合并），只把服务端 `serverTime` 记成下次的 since；不把「本机全量 + since=0」推给 `/api/m/sources/sync`（服务端会当成整库快照，把本机没有的源删掉）
  - 之后每次：本地有改动才 POST 增量（服务端更进的进 `pull` 回来），本地没改动就只 GET 增量；不再每次重推上千条源
* 菜单扩到 ①–⑨：① 导入书源、② 全部同步到飞牛书架、③ 打开飞牛阅读网页、④ 接入手册、⑤ 手机解析待命、⑥ 接入书源桥、⑦ 查看软总线、⑧ 上传本机缓存到飞牛、⑨ 书源双向同步
* 网络请求超时分级：缓存上传 60 秒、书源合并上传 180 秒、书源增量 120 秒，其余接口保持 12 秒
* 已完成真机验证（MuMu 模拟器 + FnReader 1.11.0 服务端）：⑧ 上传 4 本 45 章落盘到 NAS `cache/<书名>/`，⑨ 首次合并上传与服务端书源数一致
* 版本号 1.7（versionCode 10700），与安卓 4.0 版同步

**2026/11/08（1.6）**

* 新增 docs《app回传接受规范》：把 App 回传飞牛的 5 条通道（推书 / 回传进度 / 单传封面 / 推书源 / 回传解析结果）的字段、上限、合并规则与错误码写成一份接收侧规范，供两端与将来对接方对照
* 回传字段按服务端 1.9.1 规范收敛：
  - 推书补上 `totalChapterNum`，`title` 只在有章节名时发送，不再发空串
  - 批量进度不再带 `coverUrl`（规范里没有这个字段），每项保留 `bookUrl / name / author / index / pos / title`
  - 处理 `POST /api/m/progress/batch` 响应里的 `missing`：飞牛没收下的书自动用 `/api/m/books` 补推一次，结果里显示「补推 N 本」
* 设置菜单精简：删掉「② 复制同步接口地址」「④ WebDAV」「⑤ HTTP API」三项，其余顺延为 ① 导入书源、② 全部同步到飞牛书架、③ 打开飞牛阅读网页、④ 接入手册、⑤ 手机解析待命、⑥ 接入书源桥、⑦ 查看软总线
* 版本号 1.6（versionCode 10600），与安卓 4.0 版同步

**2026/11/08（1.5）**

* 同步安全更新（对齐 FnReader 1.7.31–1.9.1 文档「外网访问 → 安全要点」）：App 自己的所有请求（`/api/m/info`、`/sync`、`/progress`、`/remote/pending`、`/remote/result`）**令牌只走 `X-Api-Token` 请求头**，URL 里不再带 `token=`
  - URL 会进浏览器历史、反代日志、服务器日志，令牌拼在地址里等于持续明文外泄；只有「② 复制同步接口地址」还生成带令牌的链接，并注明「这个地址里带令牌，别转发」
  - 地址填的是公网 IP / 域名却用 `http` 时会提示「请用 https，否则令牌在网络上是明文」；反代带 `/app/legado-web` 之类前缀时原样保留，不再改写
* 软总线（FnReader 1.8.0 新增）：手机解析待命领任务时带上 `id / name / model / ver`，服务端据此把本机登记成解析设备，网页「设置 → 软总线」能看到本机在线状态并单独暂停
  - 新增第 ⑩ 项「查看软总线」：列出各设备的在线 / 暂停状态、累计代理解析次数
* 任务超时对齐服务端 1.8.x 口径（原来统一 45 秒）：搜索 18 秒、目录 18 秒、正文 23 秒，超时提示带秒数；飞牛那边目录等 20 秒 / 正文等 25 秒，本机先一步放弃并回报失败，不再干等到服务端超时
* 错误分因提示：401「令牌不对或已被重置」、403 / 404（地址里多了路径）、超时（端口被挡或服务卡住）、找不到主机（地址或 DNS）、连不上端口（服务没起来 / 防火墙）、证书不受信任（自签 HTTPS）；心跳失败的通知也直接写原因
* 接口清单更新：补上 `POST /books`（推书给飞牛）、`/progress/batch` 带 `name` 会自建书、`GET /api/bus`，并注明「令牌只放请求头、公网务必 https」
* 「③ 全部同步到飞牛书架」按 1.9.x 文档重写：本机书架上的书**全部推给飞牛**（不再「飞牛没有就跳过」），飞牛已有同名的**自动跳过不重复添加**，本机同书多源只留一本；推书按文档 14.5 分批（每批 15 本）
  - **封面随书回传**：在线封面给 `coverUrl`，本机缓存的封面图转 base64 走 `coverData` + `coverMime`（文档 13 / 14.2），飞牛落盘到 `covers/` 并从 `/api/covers/…` 直出
  - 飞牛那边已有这本书但**缺封面**的，会顺手把本机封面补推一次（按 `bookUrl` 合并，只更新所传字段）
* 版本号 1.5（versionCode 10500），与安卓 4.0 版同步

**2026/11/08（1.4）**

* 新增「接入书源桥」（FnReader 服务器弹窗第 ⑨ 项）：导入服务端生成的单品书源「飞牛书库」，搜索 / 详情 / 目录 / 正文全部走 `/api/m/legado/search|book|toc` 与 `/api/m/content`，本机不解析、不装几百条书源规则也能看书
* 连接保活：手机解析待命连上后每 60 秒心跳一次 `/api/m/info`，通知栏显示「已连接 FnReader 1.7.30　待命中」，掉线自动重试；令牌被重置或地址变了会立刻显示连不上
* 开机自启：开关开着时重启手机后自动拉起前台服务，不用再进设置页手动点
* 修复「① 导入书源」：改为标准的 `legado://import/bookSource?src=…` 导入链接，不再因为地址缺少 src 参数直接退出
**2026/11/08（1.3）**

* 新增「手机解析待命」（FnReader 服务器弹窗第 ⑧ 项）：飞牛跑不了的书源（要 WebView / 加密接口）派给手机，用本机书源规则跑 search / toc / content 再回传结果
* 开启后前台服务常驻长轮询 `/api/m/remote/pending`，通知栏显示「FnReader 手机解析」，可一键关闭
* 单个任务 45 秒上限 + 每任务独立协程：一个书源卡住只失败这一个任务，不会堵死整条待命
* 书源地址归一化兜底（去协议、尾斜杠、大小写），飞牛与本机存的地址写法不一致也能对上
* 进程被杀后重进「接入 FnReader 服务器」，开关还开着就自动把服务拉起

**2026/11/08（1.2.1）**

* 修复「接入 FnReader 服务器」弹窗里点「同步」看着没反应：点下去先显示「同步中…」，成功弹结果提示，失败直接说原因
* 同步现在真正落库：服务器书架上没有的书会补进本地书架，本地进度比服务器旧才覆盖，状态区显示「新增 N 本 更新 M 条进度」
* 地址改为逐个探测：填的地址 → 同主机 1122 → 同主机 + `/app/legado-web`，连上后自动把可用地址回填到输入框
* 服务器回 `invalid token` 之类的纯文本时翻成可操作的中文提示，不再原样丢出来
* 版本号 1.2.1（versionCode 10201）

**2026/11/08**

* 版本号统一改为 **1.2**（versionCode 10200），与安卓 4.0 版（API19）仓库保持一致；以后每次迭代 +0.1，满 10 进 1
* 我的 → 书源管理下面一行：新增「FnReader 服务器」，按 FnReader「App 同步接口」重新设计
* 弹窗顶部「同步」直接调 `GET /api/m/sync`，显示服务器版本、时间、书架数、进度数、书源总数与启用数
* 一集菜单：导入书源（`sources.json?all=1`）、复制同步地址、回传进度（`progress/batch`）、WebDAV、HTTP API、网页书架、接入手册
* 服务器地址只填 `http://IP:端口`；复制成飞牛网页地址（`http://IP:5666/app/legado-web`）会自动纠正到 FnReader 自己的端口（默认 1122）
* 导入书源改为走 `legado://import/bookSource?src=…`，一次把服务器上 1000+ 个书源全导进来
* 应用内更新读本仓库 `TZYLXS/yuedu-pro` 的 Release，按 tag 版本（`v1.2` → 10200）与 versionCode 比较

**2023/11/01**

* 修复一些bug

**2023/08/02**

* 更新cronet: 117.0.5938.60
* 书签导出md格式
* 优化进度同步,减少webDav下载次数

**2023/07/30**

* 更新cronet: 115.0.5790.138

* 更新cronet: 115.0.5790.136
* 更新kotlin 1.9.0, 迁移到ksp
* 后台导出书籍
* 订阅添加跳转url拦截, js, 返回true拦截,js变量url,可以通过js打开url,比如调用阅读搜索java.searchBook(
  bookName),添加书架等java.addBook(bookUrl),简化规则写法,不用webView js注入
* 导出单个书籍的书签
* 其它优化与bug修复
* 其中一些更新由 Horis, Xwite, ag2s20150909 提供

**2023/07/20**

* 更新cronet: 115.0.5790.85
* 阅读菜单添加生效的替换规则
* 修复没有下一页遮挡菜单问题
* 优化epub导出
* 其它一些优化和bug修复
* 其中一些更新由 Horis, Xwite, Discut 提供

**2023/07/09**

* 更新cronet: 114.0.5735.196
* 修复朗读可能崩溃的bug
* add Vietnamese language
* 修复部分图片无法访问的bug
* 修复阿里云tts
* 其它一些优化和bug修复
* 其中一些更新由 Xwite, Horis 提供

**2023/06/26**

* 书架更新时显示剩余更新数量,在书架布局里配置
* 添加退出按钮
* 发现添加全部加入书架功能
* 其它一些优化和bug修复
* 其中一些更新由 Xwite, Horis 提供

**2023/06/19**

* 更新cronet: 114.0.5735.130
* 修复书源拖动排序乱跳的问题
* 上传导出支持压缩,导入自动解压

**2023/06/15**

* 修复闪退bug

**2023/06/14**

* 更新cronet: 114.0.5735.60
* 修复长按菜单全文搜索结果不全或无结果问题
* 优化全文搜索速度
* 修复正文页数太多时并行获取问题
* 禁用js调用一些类防止一些恶意书源
* 其它一些优化
* 其中一些更新由 Xwite, Horis 提供

**2023/06/06**

* 更新cronet: 114.0.5735.57
* 书架管理界面点击书名打开书籍
* 修复目录无法加载问题
* epub分割导出功能
* 其它一些优化
* 其中一些更新由 Xwite, Horis, Discut 提供

**2023/05/19**

* 更新cronet: 113.0.5672.131

* 目录格式化js添加一个公用变量gInt, int类型默认值0

> 示例1

```
"第" + index + "章" + title
```

> 示例2

```
gInt++
"第" + gInt + "章" + title
```

* 优化修复bug
* 其中一些更新由 Xwite, Horis 提供

**2023/05/16**

* 添加格式化目录规则,只能写js,不用@js:标志,提供变量index和title,index从1开始
* 正文添加标题规则,结果更新到目录,有些网站只能在正文获取正确的标题
* 优化web端
* 其它一些优化
* 其中一些更新由 Xwite, Horis 提供

**2023/05/13**

* 修复在线tts朗读失败bug

**2023/05/12**

* web: 修复进度同步和快捷键设置；添加间距设置；优化超长章节列表渲染；同步触发：关闭浏览器，切换应用，切换tab，返回
* 替换规则添加排除范围字段
* 迁移到Androidx Media3
* 其它一些优化
* 其中一些更新由 Xwite, Horis, ag2s20150909提供

**2023/05/08**

* 更新cronet: 113.0.5672.76
* web: 全新传书页面 [MakeHui](https://github.com/MakeHui)；修正源编辑列表操作逻辑和多选性能
* 优化部分文本提示toast
* webView: 忽略部分网站的证书错误
* 备份恢复webDav: 输入密码后自动验证
* 换源添加加载字数选项
* 修复全文搜索开始bug
* 其中一些更新由 Xwite, Horis, Jason Yao提供

**2023/05/03**

* 文件类书源文件后缀识别：自动识别失败后会读取下载链接UrlOption的type字段

```
https://www.example.com/file/ajzjxhxjncnc, {type: "txt"}
```

* 更新cronet: 112.0.5615.135

* 源添加jsLib字段

> 注入JavaScript到RhinoJs引擎中，支持两种格式  
> `JavaScript Code` 直接填写JavaScript片段
> `{"example":"https://www.example.com/js/example.js", ...}` 自动复用已经下载的js文件

* 导入书源菜单添加选择选中更新源,选中新增源
* web端迁移到vue3, 部分功能未实现
* 添加本地密码设置,备份涉及到的敏感信息用密码加密后再备份,如webdav密码等
* 修复epub章节异常分割的bug
* 其它一些优化
* 其中一些更新由 Xwite, Horis提供

**2023/04/02**

* 更新cronet: 112.0.5615.47
* 添加文字下划线
* 其它一些优化
* 其中一些更新由 Xwite, Horis提供

**2023/04/01**

* 原app最低支持版本提升到android7.0
* 创建lollipop版本支持android5.0
* 增加内置文件管理,管理私有文件
* 书籍分组增加允许下拉刷新设置

**2023/03/29**

* 修复低于android7.0版本无法恢复备份的问题
* 修复低版本安卓崩溃的问题

**2023/03/28**

* 更新cronet: 111.0.5563.115
* 更新rhino: 1.7.14-2
* 修复bug
* 详情页下拉刷新
* 导出为本地文件时不保留vip标识
* 列表结果为NativeObject时支持{{}}@get@put##规则

```
{bookId: 1}
https://www.example.com/book/{{result.bookId}}
```

* 书架整理搜索支持分类和简介
* 其中一些更新由 Xwite, Horis提供

**2023/03/21**

* 修复书签界面删除条目后界面错乱bug
* 一些带有搜索框的界面自动隐藏软键盘
* 本地书籍和远程书籍导入界面支持压缩包
* 内置了两个直链上传配置,可以通过导入默认切换
* 修复无法导入不在数组内的单个书源的本地文件
* getVariable() 默认返回 ""
* 修复bug
* 其中一些更新由 Xwite, Horis提供

**2023/03/14**

* 更新cronet: 111.0.5563.57
* 优化文件型书源,解决压缩文件编码不是UTF-8报错问题
* js添加非对称加密和签名算法
* 文件类书源支持zip 7z rar4解压
* java.ajax(url: Any)自动判断是列表还是字符串
* 修复一些bug
* 其中一些更新由 Xwite, Horis, ag2s20150909 提供
* 修复js加密算法

**2023/03/12**

* 远程书籍添加webDav多配置
* 更新文件类书源详情页界面逻辑
* 尝试修复语音朗读
* 修复特定情况下书籍导入界面计数错误
* 修复阅读界面导航栏更新不及时
* 修复某些以空白开头的链接的拼接
* 修复某些空白备份恢复的错误弹窗
* 修复章节都在一个xhtml里面的epub的内容解析
* 修复某些epub文件里不规范html文档的解析
* 本地备份也采用压缩包,和webDav备份保持一致,从webDav下载的备份文件不需要解压可以直接恢复
* 本地书籍和远程书籍界面添加筛选功能
* 其中一些更新由 Horis 和 Xwite 提供

**2023/03/03**

* 朗读速度添加数值显示
* 章节进度添加xx/yyy格式
* 远程书籍单独配置webDav,多个webDav看情况再添加

**2023/02/27**

* 优化新建书源和订阅源的默认值和退出时的修改判断
* 优化分组更新时界面刷新
* 一些优化 by Horis

**2023/02/22**

* 添加自定义字典规则
* 一些优化 by Horis

**2023/02/16**

* 更新cronet: 110.0.5481.65
* 添加清除 WebView 数据 by Horis
* 用到通知的时候才提示通知权限获取
* 修改订阅源编辑界面和书源一样
* 一些优化 by Horis 和 Xwite

**2023/02/09**

* 添加通知权限设置提示
* 更新日志添加关闭按钮
* 订阅源添加黑名单和白名单,为列表用,分隔支持正则,如果有黑名单,黑名单匹配返回空白,
  没有黑名单再判断白名单,在白名单中的才通过, 都没有不做处理
* 更新web编辑；web书架章节序号更改后会**同步序号**，更精确的已读字数同步请**返回书架界面** by Xwite

**2023/01/31**

* web书架: 修复进度bug和章节跳转bug，段落内嵌文字图片懒加载 by Xwite

**2023/01/29**

* 优化英文两端对齐排版
* web书架：进度同步精确到已读字数，返回书架时同步app by Xwite
* 一些优化 by Horis

**2023/01/20**

* web书架不限制最大宽度 by Xwite
* 一些优化 by Horis

**2023/01/10**

* 其他一些有分组的地方也支持独立排序
* 优化搜索,优化缓存,尝试解决部分书源占用内存过大导致OOM
* 修复中文AndroidZipFile不能读取非ASCII字符文件名 by ag2s20150909
* 其它一些优化

**2023/01/06**

* 书架分组支持独立排序
* 适配 android 13 主题图标
* 一些优化 by Horis

----

* [2022年日志](https://github.com/gedoor/legado/blob/record2022/app/src/main/assets/updateLog.md)
* [2021年日志](https://github.com/gedoor/legado/blob/record2021/app/src/main/assets/updateLog.md)
