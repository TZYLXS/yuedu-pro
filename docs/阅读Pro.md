# 阅读Pro · 改动说明

底座：[LegadoTeam/legado](https://github.com/LegadoTeam/legado) tag `3.23.110211`
（commit `56c3301dc441c23aaa75bac973943f7469c202be`），不是当前 HEAD。

选这个 tag 的原因：它的依赖组合（AGP 8.1.2 / Gradle 8.3 / Kotlin 1.9.20 / media3 1.1.1 /
room 2.6.0 / okhttp 4.11.0 / compileSdk 34）在 JDK 17 上可稳定构建，且源码已按 targetSdk 33 适配。

## 相对 API19 版（yuedu-android4）的改动

| 位置 | 改动 |
| --- | --- |
| `app/build.gradle` | `applicationId` → `io.legado.pro`（与官方版、API19 版共存） |
| `app/build.gradle` | `minSdk 19 → 24`，`targetSdk 30 → 33` |
| `app/build.gradle` | 新增 `-PtargetAbi=armv7/arm64` 开关，决定 `abiFilters` 与产物名后缀 |
| `app/build.gradle` | `versionCode 19001 → 4002501`（当前 4.0.25.1），输出名 `${appName}_${flavor}_${version}${abiSuffix}.apk` |
| `modules/book`、`modules/rhino1.7.3` | `minSdk 24`、`targetSdk 33`，与主模块一致 |
| `res/values*/strings.xml` | `app_name` → 阅读Pro（含 zh / zh-HK / zh-TW 三个语言目录） |
| `AndroidManifest.xml` | 删除 `<uses-sdk tools:overrideLibrary=...>`（三方库 minSdk 21 < 24，合并无需 override） |
| `README.md`、`docs/*` | 改为 Pro 版说明 |

## 从 API19 版继承、在 API24+ 上不再触发的补丁

这些代码保留但走不到，删了反而增加回归风险，因此原样留着：

- `help/http/Tls12SocketFactory.kt`：只在 `SDK_INT < 21` 时补 `TLSv1.2`
- `help/TTS.kt` 的 `speakCompat`：`SDK_INT >= 21` 走四参 `speak`
- `ui/file/HandleFileActivity.kt`：仅 `SDK_INT < LOLLIPOP` 回退 `FilePickerDialog`
- `modules/book/.../PfdHelper.java`：`@RequiresApi(21)` 分支优先，19 的 `FileInputStream` 回退不会进
- `App.kt` 的 `MultiDexApplication` + `multiDexEnabled true`：minSdk 24 本身原生支持 multidex，留着无害

同样继承下来的移除项：Cronet（整包删除，全部走 OkHttp）、Firebase（analytics/perf 依赖注释掉）。
如需恢复 Cronet，需要重新引入 `app/cronetlib/*.jar` 与 `download.gradle`，并接受 `Cronet_Version` 构建字段的取值来源。

## 签名

`keystore/yuedu.jks`（alias `yuedu`，storepass/keypass `yuedu2026`，JKS，36500 天），**不入库**。

APK 里同时有 `META-INF/CERT.SF` / `CERT.RSA`（v1）与 v2 签章：

- `jarsigner -verify` → 「jar 已验证」（自签证书会提示 PKIX 路径，属正常）
- `apksigner verify --verbose` → `v1 false / v2 true`。这是 apksigner 在 minSdk ≥ 24 时不再校验 v1 的表现，不是签名缺失

Android 7.0 起系统按 v2 校验，v1 只是给仍做 JAR 校验的老安装器留的兜底。

## 构建与验证结果

环境：JDK 17（`jdk-17.0.21+9`）、Android SDK platform 34 + build-tools 34.0.0、Gradle 8.3（wrapper）。

```bash
./gradlew :app:assembleAppRelease -PtargetAbi=armv7
./gradlew :app:assembleAppRelease -PtargetAbi=arm64
```

注意：同一 variant 连续构建会清空 `app/build/outputs/apk/app/release/`，
所以每打完一个 ABI 要立刻把 APK 拷到 `dist/`，否则第二个 ABI 会覆盖掉第一个。

产物：

| APK | 体积 | ABI | 校验 |
| --- | --- | --- | --- |
| `yuedu_pro_app_2.0.2-armv7.apk` | 17.83 MB | armeabi-v7a | `sdkVersion 24` / `targetSdkVersion 33` / `io.legado.pro` / v2 签名 |
| `yuedu_pro_app_2.0.2-arm64.apk` | 17.88 MB | arm64-v8a | 同上 |

原生库（每个 APK 只带自己那一套）：

- `lib/armeabi-v7a/` 或 `lib/arm64-v8a/`：`libarchive-jni`、`libimage_processing_util_jni`、`librenderscript-toolkit`

DEX：6 个（`classes.dex` ~8.6MB、`classes2.dex` 仅 2.9KB、`classes3.dex` ~0.46MB、`classes4.dex` ~8.3MB、
`classes5.dex` ~9.8MB、`classes6.dex` ~2.6MB），minSdk 24 由系统原生处理 multidex，不需要安装 multidex 补丁。

## 还没做的

- **真机运行验证**：测试机 adb 掉线，未实测启动、搜索、阅读。接上 USB 后跑 `scripts/verify_device.bat`。
- 应用内「检查更新」仍指向 Legado 官方仓库，换成本仓库的 Release 需要改 `AppUpdateService` 的地址。
- 未做混淆/资源压缩（`minifyEnabled false`），体积偏大，后续可按需开启。

## 4.0.8.1（versionCode 4000801）：跟进 4.0.8 传书改传整本 md

- 上游 `v4.0.8`（main `92ef5898`，2026-11-29T22:24:04Z，`客户端 md 上传替代 nb；同名去重/覆盖`）；`docs/APP同步接口.md` 未变 50,870 B，`docs/电子书解析引擎接入.md` 新增「客户端直接上传 Markdown（替代 .nb，4.0.8+）」
- 服务端：`.md` 裸 body 上传即一等格式（扫描后 `mdToChapters` 分章入库）；同名同 size 返回 `duplicate:true` 不重复建书，不同 size 覆盖旧条目；`.nb` 保留兼容
- 客户端：`FnReaderRemote.postEbookFile` 按扩展名给 `Content-Type`（`.md/.markdown` → `text/markdown; charset=utf-8`，其余 `application/octet-stream`）
- 客户端：`UPLOAD_MIMES` 补 `text/markdown`、`text/x-markdown`；传书入口文案改为「md 最稳，nb 由服务端转换」
- 客户端：完成提示按真实状态分支（`duplicate` → 未重复上传；`sha1` 空 → 未入库、建议改传 `.md`），不再谎报可直接阅读
- 版本：服务端 `4.0.8` → 客户端 `4.0.8.1` / versionCode `4000801`

## 5.2.0.1（versionCode 5020001）：跟进服务端 5.2.0 软总线优先 X86 与缓存任务页

- 版本：服务端 `5.2.0` → 客户端 `5.2.0.1` / `5020001`（两仓共用）
- 上游：FnReader `v5.2.0`（`c99c685`，main 同提交），服务端 `legado-web/manifest` `5.1.3` → `5.2.0`；本版是 5.1.4～5.2.0 的累计提交
- 服务端 5.1.4：`remote.js` 的 `pending()` 在 Android 设备上判断「是否存在在线 X86 桌面设备」，命中直接返回空队列，Android 仅在 X86 全部离线时兜底；`busweights.js` 新增 `deviceKind` / `isAndroidDevice` / `hasX86Online`
- 服务端 5.1.5～5.1.10：Web UI 新增「缓存任务」页与 `GET /api/toc/tasks`（服务端内部接口，不属于 `/api/m/*`）、Kindle 书城主题入口、底部导航 5 项错位修复
- 客户端改动：`FnReaderConfigDialog.showBus()` 解析 `/api/bus` 设备清单时识别在线 X86 桌面设备，命中则在面板末尾加一行「桌面端（X86）在线，本机作为 Android 设备只做离线兜底，暂不领新任务」
- 契约：`GET /api/m/remote/pending` 响应字段与 `/api/m/bus`、其余 `/api/m/*` 路径参数、回传字段、鉴权、超时、错误码均未变，`bus-http.js` 未改
- 文档：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 均未改，上游只新增 `docs/更新日志.md/.txt`
- 自检：badging 5.2.0.1（5020001）、apksigner 通过、无 debuggable、包内日志首条为本版

## 5.1.3.1（versionCode 5010301）：跟进服务端 5.1.2 安全加固与 5.1.3 客户端包定时刷新

- 版本：服务端 `5.1.3` → 客户端 `5.1.3.1` / `5010301`（两仓共用）
- 上游：FnReader `v5.1.2`（`8dac00b`）、`v5.1.3`（`acba6c8`，main 同提交），服务端 `legado-web/manifest` `5.1.1` → `5.1.3`
- 服务端 5.1.2：`safe-path.realOrResolve` 在叶子不存在时回溯最近已存在祖先做 realpath 再拼回、`dav.safeJoin` 改 `path.relative` 边界判定、更新包安装前复制到 `updates/.install`（防 TOCTOU）、下载前 `accessSync(R_OK)`、`accessGate` 里局域网免登录收窄为 `!mutating`（POST/PUT/PATCH/DELETE 必须带令牌或登录 cookie）
- 服务端 5.1.3：`client-apk.js` 增加 `startScheduler`（启动 1 分钟后首查、随后每 `CLIENT_APK_REFRESH_HOURS`（默认 6）小时整轮重跑），契约字段未变
- 客户端改动：`FnReaderRemote.explain()` 新增 401「仅允许局域网访问」分支，提示用户补令牌；其余回传与轮询逻辑沿用 5.1.1.1
- 文档：`docs/APP同步接口.md` 未变（上游本轮只增 `docs/更新日志.md/.txt`），`docs/飞牛书库接入.md`、`docs/app回传接受规范.md` 增补本轮鉴权口径
- 自检：badging 5.1.3.1（5010301）、apksigner 通过、无 debuggable、包内日志首条为本版

## 5.1.1.1（versionCode 5010101）：跟进服务端 5.1.1 客户端包异步下发

- 版本：服务端 `5.1.1` → 客户端 `5.1.1.1` / `5010101`（两仓共用）
- 服务端变更：5.1.0 出 x86 与 ARM64/x86 共存包、内置 Node22/26 双运行时（送审版同签名）；5.1.1 修 Node22 兜底启动，自动加 `--experimental-sqlite`
- 契约变更：`GET /api/m/client/update` 改为单飞下载 + 流式落盘 + 200MB 上限 + 30 分钟负缓存，首个响应带 `downloading=true` 无 `version`，需轮询；`GET /api/m/client/apk/<arch>` 未就绪由 404 `apk-unavailable` 改为 503 `apk-downloading`（带 `status`）
- 客户端改动：`ClientUpdate` 增 `fallback / cached / downloading / retryAfter`；`clientUpdate()` 短轮询（8 次 × 2.5s）；设置页 ok / pending / error 三态，未缓存时走 GitHub 直链
- 自检：badging 5.1.1.1（5010101）、apksigner 通过、无 debuggable、包内日志首条为本版

## 5.0.0.1（versionCode 5000001，叠版号）：接入 /api/m/client/update，客户端更新改走服务端

- 版本：服务端 `5.0.0` → 客户端 `5.0.0.1` / `5000001`（两仓共用，`D:\iot\VERSION` 同值），并补上未单独发版的 4.1.4；本版由 4.5.0.1 叠版号而来，代码与之相同
- 上游：FnReader tag `v4.1.4`（`546d3b4`）与 `v5.0.0`（`d51494b`，main 同提交）
- 契约新增：`GET /api/m/client/update`，只读免令牌；`?arch=arm64|armv7` 取单项，不带 `arch` 返回 `{variants:[...]}`；单项字段 `arch/name/version/file/size/sha256/url/fallback/checkedAt`；下载走 `GET /api/m/client/apk/<arch>`（二进制，404 时 `code=arch|apk-unavailable`）
- 代码改动：`FnReaderRemote.clientUpdate()` 兼容单项与 variants 两种形态，404 视为「旧服务端」返回 null；设置页工具区新增「检查客户端更新」，显示服务端版本 / 本机版本 / 包名 / 体积 / SHA256 / 下载地址，「下载安装包」交给系统浏览器（不自建 FileProvider，不申请安装权限）
- 4.1.4 服务端修复：`safeUserDir()` 先放行显式允许根（自身数据目录、`dataDir/downloads`、`downloadDir`），再判 `/@app` 黑名单；fnOS `/volN/@appdata` 首次确认缓存位置不再被误拒，客户端无改动
- 自检：badging 5.0.0.1（5000001）、apksigner 通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.14

## 4.1.3.1（versionCode 4010301）：仅同步服务端 4.1.1–4.1.3，客户端零改动

- 版本：服务端 `4.1.3` → 客户端 `4.1.3.1` / `4010301`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：main `0817347 → 211d494`，新增 tag `v4.1.1`（`020ce1c`）、`v4.1.2`（`bfae22c`）、`v4.1.3`（`211d494`，与 main 同提交）
- 服务端变化：`/api/m/content` 对本地 md/电子书直返正文（`via`、`markdown`）；toc 合并按客户端回传顺序、URL 主键去重（忽略 `http(s)`、尾斜杠），本地独有章按相邻位置插入；重启后 toc 任务重挂；同书 toc 任务复用 `reused:true`；`deviceSecret` 宽限仅对未携带生效
- 契约核对：`/api/m/*` 路径与参数、回传字段、任务类型与超时、错误码均未变；未新增客户端需要实现的能力
- 客户端：零改动（`FnReaderRemote.toc()` 的合并顺序与新版服务端一致；密钥请求头只在拿到 `deviceSecret` 后附带）
- 自检：badging 4.1.3.1（4010301）、apksigner 通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.13

## 4.1.0.1（versionCode 4010001）：跟随 FnReader 4.0.27 软总线设备密钥

- 版本：服务端 `4.0.27` → 客户端 `4.1.0.1` / `4010001`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：main `57d1f06 → 0817347`，新增 tag `v4.0.26`（`2d8e084`，网页端目录 100 章分段、书架搜索范围）与 `v4.0.27`（`dce4114`）、`v4.1.0`（`cf1b90b release(v4.1.0): batch enable, disabledSources, toc merge, offline lock, pdf sync skip, apk cache`）；main 到 `0817347`（`docs: 4.1.0 apk cache + sync fields`）
- 协议变更（deviceSecret）：首次 `GET /api/m/remote/pending` 即 hello，服务端为该设备生成 24 字节 hex 密钥并仅在首次响应返回 `deviceSecret`；此后 `pending`、`result` 均校验请求头 `X-Device-Secret`（`result` 的 deviceId 取 `body.deviceId || x-device-id`），响应另带 `deviceSecretRequired`、`legacySecret`
- 宽限与失败：设备无密钥按 legacy 放行；密钥不等时自 `secretAt` 起 `LEGADO_BUS_SECRET_GRACE_MS`（默认 7 天）内仍放行并置 `legacySecret`；超期返回 HTTP 401 `{"error":"设备密钥无效或缺失","code":"device-secret-required","needDeviceSecret":true}`
- 长轮询：`wait` 上限 30s（默认 10s）、`limit` 1–20（默认 5），由 `notifyWaiters()` 事件唤醒，不再 800ms 扫描；设备/任务/完成记录持久化到 `<dataDir>/bus-state.json`（0600、400ms 去抖、退出 flush）；总线 HTTP 拆到 `bus-http.js`；`DEVICE_STALE_MS` 由 24h 放宽到 7 天
- 客户端：`FnReaderRemote.Pending` 增 `deviceSecret`/`deviceSecretRequired`/`legacySecret`，`poll()`、`submit()` 增密钥并下发 `X-Device-Secret`；`FnReaderBridgeService` 领到即落盘 `fnReaderDeviceSecret`，检索结果、电子书、按需补章三处回传全带；401 且 `code` 含 `device-secret` 时提示到网页端「设置 → 软总线」删设备重连
- 4.1.0 协议（disabledSources）：`GET /api/m/sync` 增 `disabledSources`，客户端软总线派发前命中即跳过
- 4.1.0 协议（toc 缓存合并）：任务 payload 带 `chapters` 与 `mode:"cache-merge"`，客户端回传并集 `{chapters,normalized:true,merged:true}`，服务端按 `url`/`title` 去重后写回
- 4.1.0 协议（PDF）：`shelf` 不含本地 PDF，推 PDF 计入 `skippedPdf`；客户端推书与批量进度两处跳过 PDF
- 4.1.0 协议（APK 缓存）：新增 `/api/client/apk`、`/api/client/apk/info`，客户端本版未接 UI，仍从 GitHub Releases 安装
- 未跟进：`/api/content` 的 `p0`/`pn` 分段仍未接（4.0.19 起服务端支持），仍整章取
- 自检：badging 4.1.0.1（4010001）通过、apksigner 签名校验通过、无 debuggable、包内日志首条为本版；三包体积与 SHA256 见 dist 与基线 §0.3.11

## 4.0.25.1（versionCode 4002501）：跟随 FnReader 4.0.25 鉴权收紧，并收口封面源迁到豆瓣

- 版本：服务端 `4.0.25` → 客户端 `4.0.25.1` / `4002501`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：main `218bdcd → 3a5c126`，新增 `5509d82 release(v4.0.25): 阅读Pro title, CSP, token query restriction`（空提交，仅打 tag `v4.0.25`）与 `3a5c126 docs: 4.0.25 title/security/libatomic`；代码树对比仅 `docs/API接口清单.md` 变化（+7/−1）
- 服务端变化：`?token=` 查询串令牌限定为仅 `/api/m/*` 旧客户端过渡；静态页面响应新增 `Content-Security-Policy: frame-ancestors 'self'`、`X-Content-Type-Options: nosniff`、`Referrer-Policy: same-origin`；令牌不再出现在网页与配置接口查询串
- 契约核对：`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 未变；`/api/m/*` 路径与参数、回传字段、超时、错误码未变
- 联网层：未改。`FnReaderRemote` 全部请求走 `X-Api-Token` 头，仅 `FnReaderConfigDialog` 的 `/api/m/sources.json`、`/api/m/booksource` 用 `?token=`，属文档保留的过渡通道，与 4.0.25 收紧兼容
- 封面源迁移（本版一并收口）：优书网 `api.yousuu.com` 封面搜索停用 → 默认 `coverRule.json` 改豆瓣 `book.douban.com/j/subject_suggest`，JS 按 `author_name` 模糊匹配、无命中取首条、`/s/public/` 换 `/l/public/`，并带 `Referer: https://book.douban.com/`；`BookCover.getCoverRule()` 命中 yousuu 旧缓存自动迁移到新默认，`searchCover()` 空串视为无封面；`AnalyzeUrl.getGlideUrl()` 对 `doubanio.com` 图床补 Referer，规避 418 防盗链
- 自检：badging（`io.legado.pro`、4002501、4.0.25.1、arm64-v8a / armeabi-v7a）、签名、无 debuggable、包内日志首条均通过
## 4.0.24.2（versionCode 4002402）：仅同步服务端发布签名工具链（客户端无改动）

- 版本：服务端仍 `4.0.24`，客户端 `4.0.24.1 → 4.0.24.2` / `4002402`（两仓共用，`D:\iot\VERSION` 同值）；同一服务端版本不重复使用 4.0.24.1，改按构建位递增
- 上游：main `b40b793 → 218bdcd`，新增 `ab2b0eb docs: signing and release checklist`、`218bdcd build: fnpack 1.3.4 signing, setup script, ignore dev key`；无新 tag，`v4.0.24` Release 于 2026-12-05T04:27:30Z 按新签名流程重发
- 服务端变化：`tools/build-fpk.sh` / `tools/build-debug.sh` 强制开发者证书签名（无证书默认拒绝打包，`FNREADER_ALLOW_UNSIGNED=1` 仅本地调试），命中 `build-tools/developer.key` 自动 `cert import`；新增 `tools/setup-signing.sh` 与 `docs/签名与发布.md`（FPK / APK / Git 三处签名约定和发布检查清单）；`.gitignore` 忽略开发私钥
- 契约核对：`server.js` 未改；`/api/m/*` 路径、回传字段、鉴权、超时、错误码均未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 无变化
- 代码：**无改动**。三个 FnReader 源文件与 4.0.24.1 一致；封面契约沿用 4.0.20.1，`409 needToc` 沿用 4.0.18.1
- 自检：badging（`io.legado.pro`、4002402、4.0.24.2、arm64-v8a / armeabi-v7a）、签名、无 debuggable、包内日志首条均通过
## 4.0.24.1（versionCode 4002401）：仅同步服务端版本（4.0.21–4.0.24，客户端无改动）

- 版本：服务端 `4.0.24` → 客户端 `4.0.24.1` / `4002401`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：`v4.0.24`（Latest，`d9fbf12`，2026-12-01T19:44:55Z）`release(v4.0.24): 4.0.24 加书即预热目录`，文档提交 `b40b793`；中间连发 `v4.0.21`（`ff01181`）、`v4.0.22`（`bcf7c84`）、`v4.0.23`（`b3fe322`）
- 服务端变化：4.0.21 的 P0/P1/P2（更新包白名单与自动安装默认关闭、SSRF、请求池与预取限流、目录 SWR + `tocAt`、段落级进度、失败重试、目录分页、键盘翻页、`POST /api/cache/book` 按书清缓存、`/api/image` 代理、登录令牌 timing-safe + IP 限流、进度改存 `progress.json` 5 秒合批原子写）；4.0.22 修 `/api/health` 崩溃；4.0.23 网页书架「发起 TOC（大屏/客户端）」经 `POST /api/toc/remote` 下发 `toc` 任务；4.0.24 新建书自动预热目录（30s/90s/300s 退避，`local://`/`ebook://` 跳过）
- 契约核对：`/api/m/toc`、`/api/m/content`、`/api/m/sync`、`/api/m/cover`、`/api/m/bus` 与 4.0.20 逐行一致；`/api/m/books` 与 `/api/m/progress/batch` 响应字段未变，只是服务端内部改写入 `progress.json` 并预热目录；`/api/toc` 的 `tocAt`/`stale` 只影响 Web 端
- 代码：**无改动**。`FnReaderBridgeService` 已有 `toc` 任务（18s 超时、独立双线程队列）可直接接住 4.0.23/4.0.24 下发的目录任务；封面契约与 `409 needToc` 沿用 4.0.20.1 / 4.0.18.1
- 自检：badging（`io.legado.pro`、4002401、4.0.24.1、arm64-v8a / armeabi-v7a）、签名、无 debuggable、包内日志首条均通过
## 4.0.20.1（versionCode 4002001）：跟进 4.0.20 封面契约（绝对 coverUrl + 封面接口加固）

- 版本：服务端 `4.0.20` → 客户端 `4.0.20.1` / `4002001`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：`v4.0.20`（`0552310`，2026-12-01T14:29:04Z），`release(v4.0.20): cover hardening + sync absolute cover`；改 `server.js` +46/−18、`sync.js` 重写 89/−82、`web/index.html`、`manifest` 与 `docs/APP同步接口.md`、`docs/API接口清单.md`、`docs/4.0.X更新与客户端适配清单.md`、`README.md`
- 契约变化：`/api/m/sync?full=1` 的 `shelf[].coverUrl` 变绝对地址（按请求 Host 拼 directBase，与 `/api/books` 一致），响应另带 `base`；封面接口：`coverVer` 只收 0..2^53-1、JSON 与二进制两条路径都限 8 MB（`413 too-large`）、按魔数只收 png/jpeg/webp/gif（`400 cover-mime`）、`bookUrl` 不在书架 `400 book-not-found` 不落盘、只删本书旧封面（`coverFiles` 留最近 20）、`/api/covers` 响应加 `nosniff`
- 代码：`FnReaderAutoSync.absCover()` 在同步书架时把 `coverUrl` 归一为绝对（4.0.20 直接透传，老服务端相对 `/api/covers/...` 补 `serverBase`），并纠正本地历史相对地址后落库；`FnReaderRemote.explain()` 增加 413/400 三条封面错误码提示
- 影响：服务端书架导入的书封面终于能被图片加载器直接取到，不再被当成「缺封面」反复补推；`/api/m/toc`、`/api/m/content`、`/api/m/progress`、`/api/m/books` 未变，4.0.18.1 的 `409 needToc` 自动重试继续有效
- 自检：三包 badging / 签名 / 无 debuggable / 包内日志首条均通过，版号与两仓、`D:\iot\VERSION` 一致
## 4.0.19.1（versionCode 4001901）：仅同步服务端版本（4.0.19 单章分段 p0/pn）

- 版本：服务端 `4.0.19` → 客户端 `4.0.19.1` / `4001901`（两仓共用，`D:\iot\VERSION` 同值）
- 上游：`v4.0.19`（`80072ea`，2026-12-01T10:59:07Z），仅改 `legado-web/app/server/src/server.js`（`/api/content` 分段）、`web/app.js`、`web/index.html`、`manifest` 与三份更新日志
- 客户端改动：**无**。三个 FnReader 源文件与 4.0.18.1 一致
- 契约核对：`/api/content` 的 `p0`/`pn` 为可选参数，单段默认 800 段或约 12 万字，响应补 `paraTotal`/`paraStart`/`paraCount`/`hasMore`/`nextPara`，不传即老行为；`/api/m/toc`、`/api/m/content`、`/api/m/legado/*`、`/api/m/refreshToc` 均未改
- 影响：App 走 `/api/m/*` 与书源链路，不需要分段拉取；4.0.18.1 的 `409 needToc` 自动重试继续有效
- 自检：三包 badging / 签名 / 无 debuggable / 包内日志首条均通过，版号与两仓、`D:\iot\VERSION` 一致
## 4.0.18.1（versionCode 4001801）：目录 409 needToc 自动重试

- 上游：服务端 `v4.0.18`（tag `93272eb`，2026-12-01T10:36:59Z）——超长单章线性拼接、书源解析全下放 worker（30 秒单任务超时、卡住即重建）、失败书 10 分钟冷却
- 契约：`/api/m/toc`、`/api/m/content`（书源走 `/api/m/legado/*`）在目录未就绪时由 `502` 改为 `409` + `{error,needToc:true,retryAfter}`
- 代码：`FnReaderRemote.probeToc` / `needTocText`；`FnReaderAutoSync.handleLoadTocError`（加载目录失败时探测、按 `retryAfter` 夹 3–600 秒重试、目录已就绪立即重载）；`ReadBookViewModel.loadChapterList` 接入
- 版本：服务端 `4.0.18` → 客户端 `4.0.18.1` / `4001801`
## 4.0.17.1（versionCode 4001701）：手动换封面同步到服务端与 Web

- 上游：服务端 `v4.0.17`（tag `62fc680`，1122 已升级），按本端需求单实现封面版本化
- 契约：`POST /api/m/cover` 与 `/api/m/books` 内嵌 `coverData` 均接受可选 `coverVer`，服务端用 `sha1(bookUrl+"|"+coverVer)` 生成文件名，响应回 `coverVer`；`GET /api/books` 新增 `coverAt` / `coverSource`
- 客户端：`FnReaderAutoSync` 新增 `coverSourceOf`（`customCoverUrl` 优先）、`coverSig`/`coverChanged`/`saveCoverSig` 指纹（`size:mtime` 或 URL），换过才重推；`pushCovers` 与内嵌封面都带 `coverVer=System.currentTimeMillis()`；`runPush` 的补封面条件从「仅服务端缺」放宽为「服务端缺 或 本机换过」
- 客户端：新增 `scheduleCoverPush(book)`（2 秒去抖、只打 `/api/m/cover`），接到 `BookInfoActivity.coverChangeTo`、`BookInfoEditActivity.saveData`、`BookInfoViewModel.upCoverByRule`
- 客户端：`FnReaderConfigDialog` 手动「同步书架」同样按 `customCoverUrl` 优先取封面，内嵌 `coverVer`
- 版本：服务端 `4.0.17` → 客户端 `4.0.17.1` / `4001701`
## 4.0.16.1（versionCode 4001601）：本地书墓碑双向同步与设备归属

- 上游 `v4.0.16`（`4e37042e`，2026-12-01T00:29:37Z），main 后续文档提交 `fee48296`（2026-12-01T01:06:02Z）
- 契约：`docs/APP同步接口.md` §20 —— `local://` 本地书同步受删除墓碑约束（`skippedDeleted` / `force:true`）；`x-device-id` → `addedBy`
- 代码：`FnReaderAutoSync` 新增 `KEY_SHELF_REMOTE_DELETED` 远端墓碑与 `isTombstoned` / `tombNameSet` / `clearTombstones`，`pushBooks` / `pushProgress` 支持 `force` 并解析 `skippedDeleted`；`FnReaderRemote.fetch(..., headers)` 与 `deviceHeaders` 统一带 `X-Device-Id`；`FnReaderConfigDialog` 手动「同步书架」同样守墓碑，新增「恢复已删的书」入口
- 版本：服务端 `4.0.16` → 客户端 `4.0.16.1` / `4001601`
## 4.0.15.1（versionCode 4001501）：仅同步服务端 4.0.14–4.0.15，无客户端代码改动

- 上游 `v4.0.14`（`79fb9f31`，2026-11-30T01:19:58Z，`release(v4.0.14): 换源弹窗空书名/Undefined 修复`）、`v4.0.15`（`4d79f8fe`，main，2026-11-30T01:33:34Z，`release(v4.0.15): 墓碑宽松匹配与加书清墓碑`）
- 改动面：`tombstone.js`（+82/−57，新增 `normName`/`removeByName`/`matchesName`）、`server.js`（+2/−5，`linkLocalEbooksToShelf` 改用 `tombstone.matchesName`，显式加书按书名清墓碑）、`web/app.js`（换源弹窗只在对象带 `bookUrl` 与 `name` 时当书）、`index.html`、`manifest`
- 客户端判定：`docs/APP同步接口.md` 未在变更清单内，`/api/m/*` 契约零变化；本端不传 `bookUrl`/`tocHash`/`complete`，不受影响 —— 本版无客户端代码改动
- 版本：服务端 `4.0.15` → 客户端 `4.0.15.1` / versionCode `4001501`
## 4.0.13.1（versionCode 4001301）：仅同步服务端 4.0.11–4.0.13，无客户端代码改动

- 上游连发三版：`v4.0.11`（代理 md 绑定安全修复，未单独打 tag）、`v4.0.12`（`6acfbf05`，2026-11-29T23:57:32Z）、`v4.0.13`（`bb317e0d`，main，2026-11-30T01:07:58Z，`书架删除墓碑生效`）
- 文档：`docs/APP同步接口.md` 未变 50,153 B（`7D7D53CC4F64…`）；`docs/更新日志.md` 49,392 B、`docs/更新日志.txt` 68,146 B（新增三版段落）；`docs/电子书解析引擎接入.md` 33,443 B，仅 +2 行补充代理端上传说明
- 服务端改动：`server.js` +89/−40（代理 md 同名覆盖仅限已绑定 sha、`complete-exists` 不再返回已删 sha、`complete=0` 判定前移到覆盖/删除之前、删除电子书回退 `shelf.localMd`、`linkLocalEbooksToShelf` 与 pending 升级尊重删除墓碑）；`web/index.html` 与 `manifest` 仅 Web UI
- 客户端影响：**零代码改动**。本端 `POST /api/m/ebook/upload` 不带 `bookUrl/tocHash/complete`，不触发上述收紧；服务端书架墓碑控制扫描时自动加回，与客户端本地墓碑（2.0 主线第 2 条）互不冲突
- 版本：服务端 `4.0.13` → 客户端 `4.0.13.1` / versionCode `4001301`
## 4.0.10.1（versionCode 4001001）：`.nb` 改由客户端本地转 Markdown

- 上游 `v4.0.10`（main `2a38f00`，2026-11-29T23:13:20Z，`部分 md 不覆盖完整版本`）；`v4.0.9`（`a513420e`，`代理 md 上传按 TOC 绑定`）在其前
- 上游两版的代理上传新逻辑（`tocHash` / `complete` 参数、`bind` 字段、`complete=0` 时 `skipped/complete-exists`）只作用于带 `complete` 的代理上传路径，本客户端不传该参数，`/api/m/ebook/upload` 契约对客户端零变化
- 本版实际改动：新增 `app/src/main/java/io/legado/app/model/FnReaderNb.kt`，`object FnReaderNb.toMarkdown()` 按上游 `nb.js` 同构解析——8 字节 magic `FNBK1\0\0\0` + int32LE version + int32LE gzip 标志 + 40 字节 bookId + payload（gzip / 未压缩 JSON），拼成 `# 书名` / `> 来源` / `> 地址` / 逐章 `## 标题`
- `FnReaderConfigDialog.startUploadEbook` 判定 `.nb` 后先本机转 md，再以 `<书名>.md` 走原 `FnReaderRemote.uploadEbook`；上传大小取 md 字节数，顺带避开媒体库元数据长度不符的老问题
- 完成提示按路径分流：`.nb` →「已转 Markdown 上传」+「N 章 / M 字」；其余 →「已传」；删掉旧的两条「服务端已把 .nb 转成 Markdown」文案
- 入口行文案：「把本机 md / nb / pdf / mobi / azw3 / epub / txt 直接推上去」「nb 由客户端转 md 再传，不用服务端兜底」
- 验证：gzip（392 B）与未压缩（552 B）两份同内容样本，MuMu 真机上传后服务端入库 `chapters=4`、`status=complete`，md 与服务端 `nb.js` 基准逐字节一致（357 B / SHA256 `BF9C1B2F7423FB87…`）
- 版本：服务端 `4.0.10` → 客户端 `4.0.10.1` / versionCode `4001001`

## 4.0.7.1（versionCode 4000701）：仅同步服务端 4.0.7

- 上游 `v4.0.7`（main `c2daa33`，2026-11-29T22:07:50Z，`搜索同名优先 + 阅读页换源按钮`），合并 4.0.6 阅读页改进；`docs/APP同步接口.md` 未变 50,870 B，`/api/m/search` 仅调整返回顺序（同名/前缀优先、稳定排序）、字段不变
- 服务端改动全在 Web UI（`server.js`、`app.js`、`index.html`、`style.css`、`manifest`），客户端无代码改动，本版仅同步版号；4.0.5.2 的传书白名单修复已包含
- 版本：服务端 `4.0.7` → 客户端 `4.0.7.1` / versionCode `4000701`

## 4.0.5.2（versionCode 4000502）：传书格式改跟服务端 formats

- 上游未变（FnReader `v4.0.5` / main `b584ce3`，2026-11-29T21:45:30Z），本版修客户端自身缺陷
- 缺陷：`FnReaderRemote.UPLOAD_EXTS` 写死 `pdf/mobi/prc/azw/azw3/epub/txt`，`GET /api/ebook/upload` 的 `formats` 从未被读取；服务端 `4.0.3` 起收 `md`、`4.0.5` 起收 `nb`（服务端转 md）都传不上去，4.0.5.1 的 `.nb→md` 回显分支实为死代码
- 改法：新增 `allowedUploadExts(info)`，优先解析服务端 `formats`（`removePrefix(".")` + 小写），空则回落 `LOCAL_UPLOAD_EXTS`；校验改用 `allowed`，拒绝提示按实际清单拼接
- 版本：服务端 `4.0.5`（未变）→ 客户端 `4.0.5.2` / versionCode `4000502`

## 4.0.5.1（versionCode 5000001）：跟进 §18 鉴权与访问模式

- 上游 `v4.0.3` → `v4.0.4` → `v4.0.5`（main `b584ce3`，2026-11-29T21:45:30Z）；`docs/APP同步接口.md` 49,875 → 50,870 B（`8CEC784F…2E11356B18819EB3`），新增 §18「鉴权与访问模式（4.0.3+）」；`docs/软总线路由与权重.md` 7,111 B、`docs/AI构建指南.md` 13,563 B 与上版逐字节一致
- §18 要点：默认 `accessMode=wan`（除 `/api/health`、`/api/login`、`/api/connect/pair` 外都要令牌或登录 cookie）；`lan` 模式仅私网免登录；`GET /api/config` 不再返回 `uploadToken`，改读 `GET /api/secrets`；`/api/m/ebook/upload` 只认 `X-Upload-Token`/`?token=`；`POST /api/config` 白名单；CORS 只放行同源
- 客户端：`FnReaderRemote.explain()` 增加 401 登录门禁分支；传书 `.nb` 被服务端转 md 时回显新文件名
- 版本：服务端 `4.0.5` → 客户端 `4.0.5.1` / versionCode `5000001`

## 4.0.2.1（versionCode 4000201）：跟进 §17.9 扫码接入

- 上游 `v4.0.0` → `v4.0.1` → `v4.0.2`（main `05ea98587`，2026-11-29T20:34:25Z）；`docs/APP同步接口.md` 48,212 → 49,875 B，新增 §17.9「扫码接入」；`docs/软总线路由与权重.md` 6,886 → 7,111 B（`/api/bus` 增加服务端 `score`）
- 二维码 payload：`{v:1,type:"fnreader-connect",name,base,pairToken,expiresAt,caps,at}`，4.0.1 起不含 apiToken；配对 `POST {base}/api/connect/pair {pairToken,name}` → `{ok, token, base, name, pairedAt}`
- 客户端：设置 → 手机解析 新增「扫码接入」，复用 `ui/qrcode/QrCodeActivity`；`FnReaderRemote.pair()` 换令牌，403 / 429 / 404 分别提示过期复用、限流、服务端版本过低；老二维码带 `token` 时直接写入，纯地址二维码只填地址
- 版本：服务端 `4.0.2` → 客户端 `4.0.2.1` / versionCode `4000201`

## 3.4.8.1（versionCode 3400801）：同步服务端 3.4.8，仅升版无客户端改动

- 上游 `v3.4.8`（main `0f5869b`，2026-11-29T19:28:06Z）：软总线设备 24 小时无心跳自动剔除，新增 `POST /api/bus/device` 手动移除；TRE 自动发现把已连上的软总线设备按 `windows/tre@ip:port` 作为候选，不再扫网段
- 同期并入 `v3.4.7`（`478bd10`）：修电子书扫描误清理——扫描根目录本身位于 `downloads/ebook` 时不再把根目录条目当误收录清掉，避免已 complete 的书每轮被删→重登记→重复下发 TRE 解析
- 同期并入 `v3.4.6`（`f691550`）：设置页改 Chrome 风格左导航 + 卡片布局；TRE 解析端改为自动发现（局域网扫 8790 + 历史发现 + 手动优先），新增 `/api/tre/discover`
- 契约核查：`docs/APP同步接口.md` 48,212 B 与上版逐字节一致，`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 亦未变；`/api/bus/device`、`/api/tre/discover` 为服务端内部/Web 端接口，客户端不调用
- 版本：服务端 `3.4.8` → 客户端 `3.4.8.1` / versionCode `3400801`

## 3.4.5.1（versionCode 3400501）：同步服务端 3.4.5，仅升版无客户端改动

- 上游 FnReader `v3.4.5`（main `405a553`，published 2026-11-29T18:49:13Z）：TRE 远端解析接入——服务端新增 treClientUrl/serviceBase/令牌/超时回落与测试按钮；扫描时下发解析、按 md 分片接收、无 toc 自动推导、按目录标题归章落库、卡死自动回落本机
- 同期并入 `v3.4.4`（`257928d`）：Markdown 阅读完善（本地 TXT 按 Markdown 标题分章、段落智能拼接、本地电子书返回 markdown、目录标题清理 `#`）
- 契约核查：`docs/APP同步接口.md` 48,212 B 与 3.4.3 版逐字节一致（`4EBC5F9B…A3D805AF`），`/api/m/*` 未变，本版无客户端代码改动
- 版本：服务端 `3.4.5` → 客户端 `3.4.5.1` / versionCode `3400501`
- 三包：Pro arm64 / armv7 各一，签名 `CN=FnReader YueDu`，minSdk 24 / targetSdk 33
## 3.4.3.1（versionCode 3400301）：同步服务端 3.4.3，正文回传增补 markdown

- 上游 FnReader `v3.4.3`（main `2c033cc`，published 2026-11-29T17:43:45Z）：阅读界面改 Markdown 排版，`/api/content` 在 `paragraphs` 之外新增 `markdown`
- 协议新增 §17.8「章节正文的 Markdown 字段」：`paragraphs` 保持 `{k:'p',t}` / `{k:'img',t}` 不变；`markdown` 为同一章按 Markdown 拼接（段落之间空行，图片 `![原页](/api/…)`）；旧客户端忽略该字段不受影响
- 客户端改动：`FnReaderRemote.content` 任务回传除 `paragraphs` 外新增 `markdown`（正文非空行按空行拼接），服务端「正文优先手机」时可直接落 Markdown；老服务端忽略新字段
- 服务端同期：`/api/health` 已升 `3.4.3`；`bus-debug.apk` / `legado-web.fpk` 随 Release 重发（CI 仍内置 Node v22.12.0）
- 版本：服务端 `3.4.3` → 客户端 `3.4.3.1` / versionCode `3400301`
- 范围说明：Markdown 渲染由服务端阅读页与 Aa 开关负责，客户端只补回传字段，本机阅读排版不受影响；真机复测待设备 adb 恢复后再补
## 3.4.2.2（versionCode 3400202）：修「检查更新」永远提示已是最新

- 现象：3.2.0.1 / 3.3.5.1 等旧版在 MuMu 上复现——`检查更新` 提示「已是最新版本」，而 GitHub 最新 Release 已是 `v3.4.2.1`
- 根因：`AppUpdateGitHub.versionCodeOf()` 把 tag 次版本乘 `10000`，而 `app/build.gradle` 的 versionCode 次版本按 `100000`（`3.4.2.1 → 3400201`、`3.2.0.1 → 3200001`）。`v3.4.2.1` 被解析成 `3040201`、`v3.2.0.1` 解析成 `3020001`，永远小于当前 versionCode → 恒判「已是最新」
- 修复：解析公式改为 `大版本*1000000 + 次版本*100000 + 修订*100 + 构建`（三段 tag 按修订位补齐），与 `build.gradle` 完全同口径
- 验证：用同版本 JsonPath 库（json-path 2.8.0）跑探针，`versionCodeOf("v3.4.2.1") = 3400201`，大于 `3.2.0.1`(3200001) 与 `3.3.5.1`(3300501)，能正确弹出更新
- 版本：服务端仍为 `3.4.2`，客户端构建号顺延到 `3.4.2.2` / `3400202`
- 已知限制：已装旧版（≤3.4.2.1）的机器因老代码公式错误无法自更新到本版，需手动下载一次；本版起自更新恢复正常

## 3.4.2.1（versionCode 3400201）：同步服务端 3.4.2，本地书绑定回执

- 上游 FnReader `v3.4.1`（main `fa03949`，含 CI 内置 Node 运行时修正）；服务端实际运行 `3.4.2`，API 与 `3.4.1` 一致
- 协议新增 §17.2.2「本地小说文件绑定（3.4.1+）」：`/api/m/books` 与 `/api/m/progress/batch` 接受 `localFile`/`fileName`，按 ebook 索引绑 `ebook://<sha1>` 或登记 `local://<normBookName>` pending，扫描后自动升级并保留进度；响应 `{ok, added, updated, bound, pending, skippedDeleted, total}`
- 客户端改动：`FnReaderAutoSync.pushBooks` / `pushProgress` 改为返回 `[added|updated, bound, pending]`，回传摘要新增「已绑定 N 本、待扫描 M 本」；老服务端缺省 0，不影响原有逻辑
- 服务端 3.4.0 同期变化（客户端无感）：内置 Node v22.12.0、正文替换误伤保护（缩水 <55% 回退原文）、封面客户端优先/死链过滤、书源同步分页与类型规范化、软总线负载均衡
- 版本按「服务端版号 + 0.0.0.1」：`3.4.2` → `3.4.2.1` / `3400201`（3.4.0.1 为过渡版，已由 prune 清退）

## 3.3.5.1（versionCode 3300501）：同步服务端 3.3.5，书源分页与本地书回传

- 上游 FnReader `v3.3.5`（main `7adf7fe`）；`docs/APP同步接口.md` 新增 §17.2.1，`/api/m/*` 无新增必填字段
- 书源同步分页循环（`nextSince`/`truncated`），`pull` 改字段级合并，保留本地启用/分组/排序/响应时间
- 本地书（txt/epub/pdf）进度回传带 `localFile`/`fileName`，服务端扫 ebook 目录按文件名绑定
- 版本按「服务端版号 + 0.0.0.1」：`3.3.5` → `3.3.5.1` / `3300501`

## 3.2.0.1（versionCode 3200001）：同步服务端 3.2.0，菜单重设计

服务端 `3.1.4 → v3.2.0`（main `4392041`），客户端 `/api/m/*` 契约未变：

- `docs/APP同步接口.md` 仅新增「多客户端 / 多书源并发合并（0.1.25+）」说明：同书按 workId 归并、章节取并集、同章不同正文保留 variants、`raw/<srcHash>/` 分开存放、响应字段 `sources/added/merged/duplicates/splitMismatch` 沿用现有契约；无新增客户端必填字段
- `docs/软总线路由与权重.md`、`docs/AI构建指南.md` 在 v3.2.0 未变化
- 服务端 3.2.0 主要变更：多源缓存合并、新增「书籍」页与本地 `.nb` 缓存清单、设置页重排、IPv6 独立成行、书源导入链接修复、增量哈希/流式导出/Python 池扩核、修复阅读接入详情 404
- 客户端本版：FnReader 同步通知分道、同步记录页、空书源过滤；配置菜单改分组列表（IP/TOKEN 弹框、TOC/TRE 滑动开关、单行动作与进度框）
- 版本按「服务端版号 + 0.0.0.1」：`3.2.0` → `3.2.0.1` / `3200001`

## 3.1.4.1（versionCode 3010401）：同步服务端 3.1.4，修复书源 404 永久跳过

服务端从 `3.0.10` 连发到 `v3.1.4`（tag/main `b230d8e`），客户端 `/api/m/*` 契约未变：

- 3.1.0–3.1.4：TOC 规范化转 Python，兼容 Python 3.9 / `vendor39`；电子书扫描跳过 cache/covers/tmp；清理失效书架条目；`linkLocalEbooksToShelf` 在索引为空时先清幽灵书再补索引
- `docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`；`docs/软总线路由与权重.md` 仅新增服务端回传解析容错说明，无新增客户端必填字段
- 客户端修复：`FnReaderAutoSync.runSources` 遇 404 改为 6 小时时间戳退避，成功同步后清除标记；旧值 `1` 自动按过期处理
- 新增 `docs/客户端书源反向同步.md`：`POST /api/m/sources`、`GET/POST /api/m/sources/sync`、5 分钟自动同步与验收步骤
- 版本按「服务端版号 + 0.0.0.1」：`3.1.4` → `3.1.4.1` / `3010401`

## 3.0.10.1（versionCode 3001001）：同步服务端 3.0.10，无客户端代码改动

服务端从 `3.0.8` 连发到 `v3.0.10`（tag `255c51c`）。本版仅同步服务端版号，客户端代码零改动：

- `3.0.9`：TXT 导出不再占用规则解析 Python 进程池，改用一次性独立进程；60s 硬超时，超过 4000 章直接 JS 拼装；stdin EPIPE 不再触发 uncaughtException
- `3.0.10`：启动脚本依次探测 `nodejs_v22/v24/v20/v26` 与系统 node，逐个 `node -v` 校验，跳过缺 libatomic 等损坏运行时，日志记录实际 Node，修复全新安装启动失败
- 以上均为服务端内部实现；`docs/APP同步接口.md` blob 仍为 `f4b8c9f957a1d609eb0a231123fadaa196ec5644`，`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 也未变，`/api/m/*` 契约不变
- 客户端回传、软总线、封面/书源/缓存通道沿用 3.0.2.1
- 版本按「服务端版号 + 0.0.0.1」：`3.0.10` → `3.0.10.1` / `3001001`

## 3.0.8.1（versionCode 3000801）：同步服务端 3.0.8，无客户端代码改动

服务端从 `3.0.2` 连发到 `v3.0.8`（tag `eb15a61`）。本版仅同步服务端版号，客户端代码零改动：

- 书城兜底：缺封面/简介/评分时自动补全（Web 端新增 `/api/books/enrich`，只填空字段）
- TXT 导出：单本与书架批量改由 Python `export_txt` 处理；导出全部改为异步任务，新增 `/api/export/books-txt/status`，网页轮询章节进度
- TOC 客户端代理解析保持最高优先级；`/api/engine` 探测最多等 1.5 秒，Java/Python 后台启动，不再卡设置页
- `docs/APP同步接口.md` 与 `/api/m/*` 契约未变；6 类回传、软总线、封面/书源/缓存通道沿用 3.0.2.1
- 版本按「服务端版号 + 0.0.0.1」：`3.0.8` → `3.0.8.1` / `3000801`

## 3.0.2.1（versionCode 3000201）：按 3.0.x 客户端适配清单补齐自动回传

服务端已到 `3.0.2`，本版按 `3.0.x更新与客户端适配清单.md` 补齐 6 类回传里缺失的自动化能力：

- **加书/改书自动回传**：`Book.save()` 落库后调用 `FnReaderAutoSync.scheduleBookPush()`，2 秒防抖后 `POST /api/m/books`；
  未配置服务器或软总线未开启时内部直接跳过。
- **阅读进度自动回传**：`ReadBook.saveRead()` 保存后调用 `scheduleProgressPush()`，3 秒防抖 `POST /api/m/progress`；
  服务层每轮再按 `fnReaderProgressSyncedMs` 水位批量 `POST /api/m/progress/batch`，只推水位之后的变更。
- **独立封面上传**：新增 `POST /api/m/cover`，JSON 为 `{bookUrl,mime,data:"data:image/...;base64,..."}`，
  单张上限 8 MB；服务端返回 404 时写入 `fnReaderNoCoverApi=1` 并停止后续尝试。随 books 的 `coverData/coverUrl` 保留为兼容路径。
- **书源双向同步补齐删除**：自动同步改为先读本机书源快照，本机删除的书源写入 `deleted` 数组；
  `POST /api/m/sources/sync` 同时带 `updated` 与 `deleted`，成功后刷新快照；`lastUpdateTime<=0` 的旧书源自动补当前时间戳。
- **自动补书**：服务端有、本机没有的继续拉取；本机有、服务端没有的书按书名归一化去重后回传，
  同名不同源只计数跳过，避免把重复书推上去。
- **版本号**：按「服务端版号 + 0.0.0.1」对齐为 `3.0.2.1` / versionCode `3000201`（仍高于旧版 `2063001`，可覆盖升级）。

## 2.6.30.1（versionCode 2063001）：软总线 2.6.19 / 上游 3.0.0 协议跟进

上游 `78231d1`（3.0.0）在 `remote.js` / `busweights.js` 引入按类额度与超时建模，本版有真实代码改动：

- `FnReaderRemote.Job` 增加 `timeoutMs` 并解析；`poll()` 支持上报 `cores` / `mem` / `inflight` / `supports`，
  参数名与服务端 `server.js` 的 `cores/mem/inflight/supports` 完全一致；
- `FnReaderBridgeService` 新增 `budgetOf(job)`：服务端下发的预算优先，留 500 ms 回传余量、不低于 3 秒；
  新增 `JOB_TIMEOUT_MEDIA = 7000`，`cover` / `intro` 不再落到默认 20 秒；
- 能力上报值：`cpuCores`、`Runtime.maxMemory()` MB、`searchConcurrency + tocConcurrency + infoConcurrency`、
  支持的任务类型列表；
- 版本号：上游进入 3.x 后按旧规则会得到 `2.6.3.1`（2060301），低于 2.6.18.2 会被判降级，故重定为
  `2.6.30.1`（2063001），后续按 `2.6.3x.y` 递增。

## 2.6.18.2（versionCode 2061802）：仅跟进文档，无代码改动

上游 `ecf0408..c3922a3` 只有两份文档提交（`6bfdbdc6`、`c3922a35`），修改 `AGENTS.md` 与 `docs/软总线调试APK.md`：

- `AGENTS.md` 新增上游环境专用的工具调用约定，不影响本客户端代码或接口。
- `docs/软总线调试APK.md` 新增 §6.3，明确 `GET /api/bus` 的设备字段 `id`、`name`、`model`、`version`、`lastSeen`、`handled`、`enabled`、`debug`、`online`、`idle`，以及顶层 `pending`、`recent`、`usage`；这些是面板⑦的只读信息，现有 `GET /api/bus` 调用无需调整。
- 三份重点文档的 blob SHA 与 2.6.18 基线一致；`/api/m/*` 路径、字段、鉴权、任务类型、超时全部未变。
- 文档口径同步校正：`cover` / `intro` 没有独立 `timeoutOf` 分支，当前实际落 default **20 秒**；`bookinfo` 仍为 9 秒。本版只修正文档，不改代码。

## 2.6.18.1（versionCode 2061801）：跟进加权路由，新增 cover/intro 与幂等识别

服务端 2.6.17 / 2.6.18（`b639ec2..ecf040`）把软总线从「所有设备抢同一队列」升级为加权路由，本版有真实代码改动，改了 2 个源文件：

- **2.6.17 机制**：任务分 `book`（search/toc/rank）、`content`（content/ebook）、`media`（cover/intro/bookinfo）三类；
  每台设备维护 0–100 隐藏性能分（初始 50，成功 +4、失败 −8、>8s 再 −2，不对外暴露），`score>=55` 高分可领全部类、
  在途上限 3，`<55` 低分只领 media、上限 2；无高分设备在线时自动放开全部任务。领取即写 `dispatchedTo` 锁定 30 秒；
  权重计算独立成纯函数模块 `busweights.js`，异常自动降级。
- **2.6.18 修复**：在途数按实际锁定任务重算，修掉异常路径 inflight 泄漏把设备卡死；隐藏分与内部统计从 `/api/bus` 移除，
  新增 `highScore`/`lowScore` 计数。

客户端落实（`FnReaderRemote.kt` + `FnReaderBridgeService.kt`）：

- 新增 `cover` / `intro` 任务，payload 与 bookinfo 相同 `{bookUrl, source, name, author}`：抽出 `fetchMediaBook()`，
  bookinfo/cover/intro 共用同一次 `WebBook.getBookInfoAwait`；`cover()` 只回 `{coverUrl}`，`intro()` 回简介与元数据，
  拿不到的字段省略；不支持时服务端自动回退 bookinfo。
- `submit()` 识别幂等字符串态：`ok:"duplicate"`/`"stale"` 正常返回不重试，`ignored` 仍按调试设备失败抛出。
- 队列路由：`bookinfo`/`cover`/`intro` 统一进 info 队列；线程池大小与超时（18/18/23/23/9 秒）不变。

## 2.6.16.1（versionCode 2061601）：仅跟进文档，无代码改动

服务端 2.6.14 / 2.6.15 / 2.6.16 三版（`737cd6e..b639ec2`）全是服务端侧改动，客户端契约零变化：

- **2.6.14**：开启「优先手机解析」后，章节正文也优先走软总线（手机在线先让手机解析，失败再回退本机）；
  `/api/bus` 新增 `usage` 统计（`phoneSearch` / `phoneToc` / `phoneContent` / `localToc` / `localContent`）
- **2.6.15**：修「开了手机代理仍优先本地」——搜索先问手机再跑本机 Python / Node，正文提前到「本机无书源」之前尝试手机
- **2.6.16**：规则引擎加递归保护，书源规则自我引用最多 200 层，超过返回 502「书源规则递归过深，已中止解析」

核对结果：`docs/APP同步接口.md`（33 802 B）与 `docs/更新日志.md`（25 298 B）本轮零改动；对比 `737cd6e...b639ec2`
只有 `docs/更新日志.txt`、`legado-web/app/server/src/rules.js`、`server.js`、`web/index.html`、`manifest` 五个文件，
**`remote.js` 未改** → `/api/m/remote/*` 与 `/api/m/*` 的路径、字段、令牌、任务类型、超时（18 / 18 / 23 / 23 / 9 秒）全部照旧。

本版客户端代码零改动，只同步版本号、updateLog 与文档；包体仍是 2.6.13.1 的多线程实现
（`parse` 自适应 6 / 4 / 3 / 2 条、`info` 2 / 1 条、`ebook` 1 条）。
本机实测：MuMu 装包后「我的 → 接入 FnReader 服务器」显示「已连接 FnReader 2.6.15（保活中）」，菜单与同步项正常。

## 2.6.13.1（versionCode 2061301）：跟进 2.6.13 调试设备识别扩展

服务端 2.6.13（`737cd6e`，2026-11-17 04:22）把 2.6.12 的调试设备判定放宽：ID 追加 `busmon` / `monitor` / `mock` / `fake` / `e2e`，
名称追加「监控」「测试机」；同时修掉调试工具把真实书籍目录写成 `http://debug.local/...` 的问题（调试设备回传不再参与真实解析）。
接口形状、任务类型、超时、令牌全部未变，所以本版客户端**不动逻辑**，只把提示文案对齐新规则。

- **`FnReaderRemote.submit()`**：回传被忽略时抛出的失败原因改为「ID 含 bus-debug/busmon/monitor/mock/fake/e2e/debug，
  或名称含「调试」「监控」「测试机」」，用户对着改设备 ID / 名称时不用再猜规则
- **`Pending` 的 KDoc**：同步写成 2.6.12 → 2.6.13 的判定演进，避免下次再改时对不上服务端
- `FnReaderBridgeService` 的通知文案保持不变（它只说「改设备 ID / 名称」，不列关键字，避免通知栏过长）
- **手机解析改多线程（本版新增，与文档无关的客户端优化）**：原来的「检索 2 并发 + 简介单并发」协程改成三条真线程池——
  `parseDispatcher` 按 CPU 核数自适应（≥8 核 6 条、6 核 4 条、4 核 3 条、更低 2 条），
  `infoDispatcher` 独占封面与简介（≥8 核 2 条、其余 1 条），`ebookDispatcher` 独占整本解析；
  服务 `onDestroy` 时三者一起 `close()`，不会漏线程
- 字段表与自测清单见 `docs/app回传接受规范.md` §16

## 2.6.12.1（versionCode 2061201）：跟进 2.6.12 调试设备契约，改了 2 个文件

服务端 2.6.12（`b85fb31`）给软总线加了「调试设备」判定：设备 ID 含 `bus-debug` / `debug`、或名称含「调试」即判为调试设备，
其回传一律丢弃，任务留给真机或超时；`pending` 响应新增 `debug` 字段，`result` 对调试设备返回
`{ok:true, accepted:false, ignored:true, reason}`。这是本轮唯一的客户端契约变更，故本版不再是「仅跟进文档」。

- **`FnReaderRemote.poll()`**：返回类型 `List<Job>` → `Pending(jobs, debug)`，先按对象取 `jobs` 再读 `debug`（缺省 false，兼容 2.6.11 及更早服务端）
- **`FnReaderRemote.submit()`**：响应 `ignored == true` 时抛 `RemoteException`（带服务端 `reason` 与本机命中规则说明），不再静默当成功
- **`FnReaderBridgeService`**：轮询循环里 `pending.debug` 命中时通知栏一次性提示「本机被服务端识别为调试设备，回传会被忽略，请改设备 ID / 名称」
- 默认设备标识不触碰规则：`deviceId = AppConst.androidId`、`deviceName = Build.MODEL`
- 其余契约未变：任务类型 `search` / `toc` / `content` / `rank` / `bookinfo`、超时 18 / 18 / 23 / 23 / 9 秒、
  `X-Api-Token` 与传书 `X-Upload-Token`（现取）
- 字段表与自测清单见 `docs/app回传接受规范.md` §15

## 2.6.10.1（versionCode 2061001）：仅跟进文档，无代码改动

服务端 2.6.9 / 2.6.10 只改网页设置页的地址展示方式：IPv4 与 IPv6 分行、IPv6 再拆独立一行并可单独复制。
`docs/APP同步接口.md` 与 `docs/更新日志.md` 两份一份都没动，`server.js` 也一个字没改；本版代码与 2.6.8.1 逐字一致。

- **2.6.9（本次跟进）**：`web/app.js` 把「其它地址」拆成 IPv4 一行、IPv6 一行，「复制」按钮同时复制两类地址
- **2.6.10（本次跟进）**：IPv6 单独成行 + 独立复制按钮；IPv4 的复制只复制 IPv4，并过滤掉 `::1` 回环地址
- `index.html` / `manifest` 的版本串 2.6.8 → 2.6.10；`/api/m/info` 的 `ipv6Lans` 字段保持原样，客户端 `info()` 仍只取版本号
- 契约复核：任务类型 `search` / `toc` / `content` / `rank` / `bookinfo`、超时 18 / 18 / 23 / 23 / 9 秒、
  `X-Api-Token` 与传书 `X-Upload-Token`（现取）全部未变

## 2.6.8.1（versionCode 2060801）：仅跟进文档，无代码改动

服务端 2.6.8 把监听从 `0.0.0.0` 换成 `::`（IPv4/IPv6 双栈）、设置页多展示一个公网 IPv6 地址；`docs/APP同步接口.md`
零改动。本版只改包元数据与文档，Java 代码与 2.6.7.1 完全一致。

- **2.6.8（本次跟进）**：`server.js` 改 `tcp.listen(PORT, '::')`，公网 IPv6 下手机可直接访问；`/api/m/info` 新增
  `ipv6Lans`（只含 `2xxx` / `3xxx` 开头的公网 IPv6，跳过 ULA / link-local）；网页「其它地址」把 IPv6 一起列出并可复制
- 新增 `docs/fnos-fpk-build.md`（fnOS FPK 打包与上架指南，纯文档，与客户端无关）
- 契约复核：任务类型 `search` / `toc` / `content` / `rank` / `bookinfo`、超时 18 / 18 / 23 / 23 / 9 秒、
  `X-Api-Token` 与传书 `X-Upload-Token`（现取）全部未变；`ipv6Lans` 是给网页读的，客户端 `info()` 只取版本号
- 已知提示：面板里填 IPv6 字面量地址（`http://[240e:…]:1122`）会弹一次「这不是内网地址，请用 https」，
  属既有 `isLanHost()` 行为，只提醒不拦截；公网访问本来按文档就该走 https

## 2.6.7.1（versionCode 2060701）：仅跟进文档，无代码改动

版本号按「服务端版号 + 0.0.0.1」对齐，一次覆盖服务端 2.0.6 – 2.6.7 的全部改动。本版只改包元数据与文档，
Java 代码与 2.4.4.1 完全一致。

- **2.6.6 / 2.6.7（本次跟进）**：`docs/APP同步接口.md` 零改动（33802 B / `e04f3466…`）；`docs/更新日志.txt`
  新增这两段（`docs/更新日志.md` 自 2.6.0 起服务端只写 `.txt`，巡检两处都比对）
  - 2.6.6：净化规则（替换·屏蔽）对 `/api/m/content` 同样生效，App 正文与网页一致；`title` / `paragraphs` 结构不变
  - 2.6.7：网页端新增「离线缓存」页、`GET /api/ebook/export`（整本 TXT 导出）、`GET /api/update/check`
    （启动检查 GitHub 最新 Release）；App 侧无对应界面，也不需要
- **2.4.4.1（上一版）**：面板 ⑧ 传书到飞牛，pdf / mobi / azw3 / epub / txt 直传，令牌每次现取
- **2.4.3**：目录先行 + 按章回传
- **2.0.6**：`ebook-parse` 软总线任务，EPUB / MOBI 交手机解析并回传 `fnreader.ebook.v1` JSON
- 契约复核：软总线任务类型仍为 `search` / `toc` / `content` / `rank` / `bookinfo`，超时 18 / 18 / 23 / 23 / 9 秒；
  `X-Api-Token` 与传书 `X-Upload-Token`（现取）鉴权未变；上行回传字段未变

## 2.0.5（versionCode 20005）：仅跟进文档，无代码改动

服务端 `docs/更新日志.md` 再新增 2.0.7 / 2.0.8 / 2.0.9 三段（都讲缓存目录去重），
`docs/APP同步接口.md` 无变化（`68e3f7954681`，29343 B）。

- **2.0.7**：`<下载目录>/cache` 下同一本书不再生成「书名 (2)(3)…」，重复同步复用原目录；启动时自动合并历史重复目录，新增 `/api/cache/dedupe`
- **2.0.8**：去重改为异步、只由 `/api/cache/dedupe` 触发，避免扫描大量目录卡住服务；重复同步复用原目录
- **2.0.9**：按「书名+作者」归并跨书源同名目录，合并改用 rename（同盘瞬时）；NAS 上 1641 个重复目录已清到 158 个

这三段全在服务端缓存落盘与目录去重，`/api/cache/dedupe` 由服务端自己调用，客户端不参与；
`shelf` / `search` / `toc` / `content` / `progress` / `sources/sync` / `cover` 与封面、书源上传的路径、
字段、鉴权、超时都没变，本版只动版本号、客户端 md 与应用内日志。

## 2.0.4（versionCode 20004）：仅跟进文档，无代码改动

服务端 `docs/更新日志.md` 再新增 2.0.5 / 2.0.6 两段（都在讲「加入书架后自动抓完整目录」），
`docs/APP同步接口.md` 无变化（`68e3f7954681`，29343 B）。

- **2.0.5**：加入书架后立即抓完整目录（强制 `refresh`、含分页），服务端后台补全并广播，按钮显示章数
- **2.0.6**：加入书架立即抓完整目录，有手机在线优先走软总线（能过反爬），无设备或失败自动回落本机解析；
  按钮与提示显示章数和来源

客户端侧无需改动：`toc` 任务走 `WebBook.getChapterListAwait`，按 `nextTocUrl` / 页面「下一页」翻页
（上限 40 页）整本抓完才回，没有缓存，天然等同服务端要求的 `refresh`；软总线 `toc` 收到即回
`chapters` 全量，服务端拿去补全即可。超时照旧：`JOB_TIMEOUT_TOC = 18000L`（服务端等 20 s）、
`JOB_TIMEOUT_CONTENT = 23000L`、`JOB_TIMEOUT_BOOKINFO = 9000L`。本版只动版本号与应用内日志。

## 2.0.3（versionCode 20003）：仅跟进文档，无代码改动

服务端 `docs/更新日志.md` 新增 2.0.3 / 2.0.4（目录引擎分页上限 5 → 40 页、带循环检测、
没写 `nextTocUrl` 时按页面「下一页」兜底；Python 引擎目录同样分页），`docs/APP同步接口.md` 无变化。
分页与去重都在服务端做，客户端 `toc` 任务与超时（`JOB_TIMEOUT_TOC = 18000L`，服务端等 20 秒）不变，
本版只动版本号与应用内日志。实测（服务端 2.0.4）：单书源《群星之子逃婚录》从「只回 50 章」
变成整本目录一次回完（末条「第3139章 白骨王座（三更）」，服务端按标题去重 1610 条）。

## 2.0.x（versionCode 20200 / 2.0.2）：书架去重、删除墓碑、软总线拆两条队列

### 主线（2.0.0 – 2.0.1）

- **书架同名去重**：同名（不同书源）只留一本，优先保留本地已有 `.nb` 缓存的那本，其余副本进度先并过去再删；
  推送与自动同步都按这条规则取书
- **删除墓碑**：手动删掉的书不再被自动同步推回来（记墓碑，服务端再推同一本跳过，通知栏「跳过已删 N 本」）
- **⑧⑨ 转后台**：缓存上传与书源双向同步连上服务端即自动，每 5 分钟一轮；缓存只传整本下完的
- 启动页换成「飞牛阅读」竖版毛笔字

### 2.0.2：跟 `docs/APP同步接口.md` §18

- 文档新增 **§18 简介补全：让手机把书籍详情带回来**（`bookinfo` 任务），`docs/更新日志.md` 新增
  2.0.2 / 2.0.1 / 2.0.0 / 1.11.4 四段
- `service/FnReaderBridgeService.kt` 拆两条队列：`bookinfo` 进独立 `infoQueue`（单并发），
  `search` / `toc` / `content` / `rank` 进 `searchQueue`（`SEARCH_CONCURRENCY = 2`），互不挤占
- `bookinfo` 超时由 23 s 收到 **9 s**（`JOB_TIMEOUT_BOOKINFO = 9000L`），对齐 §18.2「超时 10 秒」：
  手机先放手，服务端按时按原样返回，不再白等啃不动的详情页
- `model/FnReaderRemote.kt` 未改：`bookInfo()` 回传 `intro` / `author` / `coverUrl` / `kind` / `wordCount` /
  `lastChapter` / `totalChapterNum` 与 §18.1 字段表一致，`matchSource()`（source 为空按 host 找源）、
  `plainText()`（富文本简介转纯文本）在 2.0.1 已落地
- 两仓 `FnReaderBridgeService.kt` 同构（SHA256 一致），版本 2.0.2 / 20200

## 1.11：lean LEDE 更新日志订阅 + 给 lean 许愿（GitHub）

### 1. lean 的「更新日志」在哪里

`coolsnowwolf/lede` 没有独立 CHANGELOG 文件（`CHANGELOG.md` / `CHANGELOG` / `CHANGELOG.txt` / `docs/README.md` 全部 404，
`README.md` 200），它唯一的「更新日志」就是 **master 分支的提交历史**。GitHub 给每个仓库都开了 Atom 源，
所以订阅地址是：

```
https://github.com/coolsnowwolf/lede/commits/master.atom
```

### 2. Atom 解析（本版才有的能力）

`RssParserDefault.kt` 原先只认 RSS 2.0 的 `<item>`，Atom 的 `<entry>` 一条都进不来，订阅加进去是空白。改动：

| 位置 | 改动 |
| --- | --- |
| 条目态 | `<item>` 与 `<entry>` 同等进入 `insideItem`；`END_TAG` 两个名字都收尾 |
| 链接 | `<link>` 有 `href` 属性就是 Atom 写法，取 `rel="alternate"` 那条；没有属性才 `nextText()`（RSS 写法） |
| 摘要/正文 | `<summary>` / `<content>` 映射到 `description` / `content`，并参与封面提取 |
| 时间 | `<updated>` / `<published>` 走 `atomDate()`：ISO 8601 → 本地 `yyyy-MM-dd HH:mm` |
| 标题 | `oneLine()` 把缩进与换行压成一行（Atom 的 `<title>` 常带换行缩进） |

### 3. 内置订阅的写入方式

新增 `DefaultData.ensureBuiltinRssSources()`：**只补缺失、不动用户增删**。
原来的 `importDefaultRssSources()` 是「先 `deleteDefault()` 再插入」，会把用户删掉的默认源每次升级都塞回来，
所以内置 lean 源走新函数，只在 `upVersion()` 的版本升级分支里调用一次。

内置字段：`sourceUrl=LEDE_RSS_URL`、`sourceName=lean LEDE 更新日志`、`sourceGroup=固件`、
`singleUrl=false`、`enableJs=false`、`customOrder=6`。

### 4. 给 lean 许愿（GitHub）

GitHub 只允许「从 fork 的分支向上游发 PR」，所以「一键许愿」实际是四步，全部实现在 `model/GithubWish.kt`：

1. `GET /user` 认人（同时探测 `GET /repos/<login>/lede` 是否已有 fork）
2. 没 fork → `POST /repos/coolsnowwolf/lede/forks`，然后每 3 秒轮询一次，最多 2 分钟
3. 在 fork 的 master 上建 `wish-<yyyyMMdd-HHmmss>` 分支 → `PUT /contents/wishlist/<时间>-<账号>.md`
4. `POST /repos/coolsnowwolf/lede/pulls`，`head=<login>:<branch>`、`base=master`

兜底：`POST /repos/coolsnowwolf/lede/issues`（不想等 fork 时用），返回 Issue 地址。

UI 用 App 自带控件（`BaseDialogFragment` + `dialog_github_wish.xml`，与「接入 FnReader 服务器」同一套观感）：
token 输入 / 登录·退出登录 / 账号状态行 / 多行许愿框 / 「提交 PR」·「改发 Issue」/ 结果行（成功后可点开）。

token 存 `SharedPreferences`（`githubWishToken` / `githubWishLogin`），不进备份、不写日志。
权限：classic token 勾 `public_repo`；细粒度 token 要 `Contents` 读写 + `Pull requests` 读写，
自动 fork 还需 `Repository creation`（`403` 时界面回显 GitHub 原文并给出这条建议）。

## 1.10：跟进 `docs/更新日志.md` 1.11.3，无代码改动

`docs/更新日志.md` 新增 **1.11.3（2026-11-10）**：服务端补 `applyReplaceRules`（正文净化）、`formatJs` 结果生效、脚本/测试目录名统一、日志写入 `docs`、README 版本自动同步——全是服务端 legado-py 侧修复。

`docs/APP同步接口.md` 本轮**未变**（27 458 B / SHA256 `7b46d6a625031f31…`），第 4 / 9 / 11 / 13 / 14 / 15 / 16 / 17 章的字段表继续有效，`FnReaderRemote.kt` / `FnReaderBridgeService.kt` / `FnReaderConfigDialog.kt` 与 1.9 完全一致，本版只动版本号（1.10 / 11000）与文档。

正文净化与 `formatJs` 在服务端就做完了，`/api/m/content` 返回的已经是净化后的正文；客户端不再叠一层，否则二次净化会把分段拆乱。

实测（MuMu + FnReader 1.11.3）：首启日志首条 `2026/11/10（1.10）`，「测试连接」回显 1.11.3，书架 10 本 / 进度 10 条 / 书源 403 个。

## 1.9：跟进文档 §15，软总线支持 rank 代抓榜单

`docs/APP同步接口.md` 新增 **§15 每日推荐（`GET /api/daily`）**：服务端按「起点 → 纵横 → 17K」
依次抓榜单，起点有反爬时先让软总线上的在线手机抓，任务类型 `rank`、`payload={url}`。
`docs/更新日志.md` 补了 1.10.0–1.11.2 的版本记录（§16 缓存同步、§17 书源双向同步本客户端 1.8 已实现，复核无差异）。

代码只动一处（`model/FnReaderRemote.kt`、`service/FnReaderBridgeService.kt`，与 A4 同构）：

| 改动 | 说明 |
| --- | --- |
| `FnReaderRemote.execute` 增加 `"rank"` 分支 | 以前收到 rank 直接回 `ok:false`（1.8 及更早写死只认 search/toc/content） |
| `rank(payload)` | 浏览器 UA 抓 `payload.url`；不足 10 KB 视为反爬页直接报错；Jsoup 按三套选择器解析（起点 `.book-img-text li` / `.rank-list li`、纵横 `.zh-modules-rank-book`、17K `/book/<id>.html`），去重后补 `rank` 序号 |
| 回传结构 | `{source,url,books:[{rank,name,url,author,cover,score}]}`，服务端直接当 `/api/daily` 的 books 用 |
| `timeoutOf("rank")` | 23 秒（与正文同档，抓页面本身就慢） |

反爬页与「解析出 0 本」都会回 `ok:false` + 原因，服务端照旧降到纵横 / 17K，网页端不会白屏。

## 1.8：origin 必须是书源真实地址（修「没有书源」）

1.7 有个真实事故：客户端加书时 `origin` 传空、`originName` 传 `手机端`，服务端靠 `book.origin` 取目录与正文，
结果网页端打开提示「没有书源」、目录空、正文读不出来。1.8 在 `ui/config/FnReaderConfigDialog.kt` 里补齐：

| 位置 | 改动 |
| --- | --- |
| 新增 `SourceIndex` / `buildSourceIndex()` | 由 `bookSourceDao.flowAll()` 建「`bookSourceUrl` → (地址, 源名)」和「host → 同宿主书源」两张表 |
| `SourceIndex.resolve(book)` | 三级匹配：书的 origin 已是真实源地址 → 用规范的地址+源名；按 `bookUrl` 的 host 命中（多源优先同名）；按源名唯一命中；全不中才留空 |
| `looksLikeSearchUrl()` | `/search`、`?q=`、`&q=`、`?wd=`、`?keyword=`、`/so/`、`s?ie=` 一律不是详情页，跳过不推 |
| `pushJson(book, index, cover)` | 推书的 `origin` = `bookSourceUrl`、`originName` = 源名；结果区报「非详情页跳过 N 本」「无匹配书源 N 本」 |
| `cacheJson(book, folder, files, index, cover)` | ⑧ 缓存补 `layout:"legado"`、`chapters[].file`、`chapters[].raw`（`.nb` 原文）、`origin`/`originName` |
| `fetchCoverData()` / `downloadCover()` / `fetchCoverBytes()` / `gunzip()` | 本机没有封面文件、或服务端封面仍是源站外链时现下（8s 超时、≤3 MB），`Referer` 先空、再图片域名、再书源地址，图片被 gzip 预压过就解一层，转 base64 随书推 |
| `syncSourcesBoth()` | `currentUrls` / `goneUrls`（靠 `fnReaderSourcesSnapshot` 快照）+ `deleted[{bookSourceUrl,lastUpdateTime}]`；`sourceJson()` 给没时间戳的源补当前毫秒；`pull` 覆盖本地 |
| 文件级工具 | `ORIGIN_PLACEHOLDERS`（`""` / `手机端` / `本地` / `未知` / `导入` / `默认` / `loc_book` / `local` / `null` / `none`）、`isPlaceholderOrigin`、`normSourceUrl`、`hostOfUrl`、`looksLikeSearchUrl` |

实测（MuMu 模拟器 + FnReader 1.11.1/1.11.2）：9 本书 origin 全部等于书源 `bookSourceUrl`；
6 本目录/正文可读；⑧ 落盘 `layout: legado` + `raw` 原文；5 本封面落 NAS `covers/`；⑨ 双向改名生效。

## 1.7 起：FnReader 1.11.0 的两个新接入项


服务端 `docs/APP同步接口.md` 新增 §16 缓存同步、§17 书源双向同步，客户端在
`ui/config/FnReaderConfigDialog.kt` 里加了两项（菜单 ①–⑦ 不动，新增 ⑧⑨）：

| 方法 | 作用 | 要点 |
| --- | --- | --- |
| `uploadCache()` | ⑧ 把本机 `book_cache/<书名>/` 的 `.nb` 整本推给 `POST /api/m/cache` | `raw` 传原文；单本 > 30 MB 跳过；章节图片 1 B–2 MB 转 base64；读超时 60s |
| `cacheJson()` | 组 §16 载荷 | `index` 取文件名前 5 位，`title` 取本地章节表，`file` 原名 |
| `syncSourcesBoth()` | ⑨ 书源双向同步 | 首次 `POST /api/m/sources` 合并上传；之后按 `lastUpdateTime > since` 增量 POST/GET；`pull` 覆盖、`pullDeleted` 删除 |
| `mergePull()` / `applyPullDeleted()` | 落服务端更进 / 删除的书源 | 都按 `bookSourceUrl` |

首次同步为什么不用 `POST /api/m/sources/sync` 推全量：实测「本机全量 + `since: 0`」会被服务端当成整库快照，
删掉本机没有的源（1253 → 995，丢 258 条），只能靠 `backup/sources-*.json` + `POST /api/m/sources` 补回。
这条坑写进了 `docs/app回传接受规范.md` §9。

## 5.3.0.1（versionCode 5030001）：仅同步服务端 5.3.0，无客户端代码改动

- 版本：服务端 `5.3.0` → 客户端 `5.3.0.1` / `5030001`（两仓共用），上游 tag `v5.3.0`（`3819930`，main 同提交，上版 `v5.2.0` `c99c685`）
- 服务端改动（与客户端无关）：`store.js` 新增 `preferRemote`（默认 `false`）；`server.js` 在搜索/目录/正文流程按 `preferRemote` 决定是否优先走软总线独立解析引擎，并对 `SOURCE_CHALLENGE` 做 30 分钟按源冷却；`util.js` 新增 `isChallengeResponse`；新增 `install-wizard.cjs`、`wizard/install`、`cmd/install_callback` 与 `libatomic` 探测
- 契约：`/api/m/*` 未变，`bus-http.js` / `busweights.js` / `remote.js` 零改动，软总线任务类型与超时不变，`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游未改
- 客户端：无代码改动（`FnReaderConfigDialog.showBus()` 的 X86 调度提示沿用 5.2.0.1）
- 自检（构建后核对）：badging `5.3.0.1`（`5030001`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条为本版

## 5.3.0.2（versionCode 5030002）：修复「检查客户端更新」下载鉴权，改走内置下载器

- 现象：在「接入 FnReader 服务器」里点「检查客户端更新」，查到新包后点「下载安装包」会跳到浏览器，页面上只显示 `{"error":"需要登录或令牌","needLogin":true}`（401）
- 根因：服务端 `GET /api/m/client/update` 返回的下载地址是相对路径 `/api/m/client/apk/<arch>`，客户端拼成绝对地址后交给系统浏览器；浏览器不带 `X-Api-Token` 头，`accessMode=wan`（默认）下 `accessGate` 直接 401，返回体带 `needLogin:true`
- 修复：`FnReaderConfigDialog.downloadClientApk()` 改用 App 内置 `DownloadManager` 发起请求，带 `X-Api-Token` 与 `X-Device-Id` 请求头（令牌只走请求头，不进 URL），下载落到 `Android/data/io.legado.pro/files/Download/<包名>`，通知栏点击即可安装；`DownloadManager` 被系统禁用或未填令牌时回退浏览器，并给 `/api/m/*` 地址补 `?token=`（服务端 5.x 对该路径仍保留查询参数令牌兼容）；GitHub `fallback` 直链行为不变
- 服务端契约：未变（上游 main 仍为 `3819930` / `v5.3.0`，`/api/m/client/update`、`/api/m/client/apk/<arch>` 字段与鉴权规则不变），本版为纯客户端缺陷修复
- 自检（构建后核对）：badging `5.3.0.2`（`5030002`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/16（5.3.0.2）**`

## 5.3.2.1（versionCode 5032001）：仅同步服务端 5.3.2，无客户端代码改动

- 版本：服务端 `5.3.2` → 客户端 `5.3.2.1` / `5032001`（两仓共用），上游 tag `v5.3.2`（`c7322c9`，main 同提交）；上游同时把 `v5.3.0` / `v5.3.1` 重指到修复提交 `504cf23`
- 服务端改动（与客户端无关）：5.3.1 放宽 `/api/config` 的 `downloadDir` / `ebookDir` 到 `/vol1`–`/vol4` 下 `1000`、`/vol1/@appshare`、`/home`，安装升级保留已有自定义目录；5.3.2 送审包改为源码级剥离 `SPECIAL` 块并做 `--check` 语法校验（`tools/strip-special.js`、`tools/assert-review.js`），`cmd/install_callback` 追加 `runtime/node/lib` 兼容路径，`web/index.html` 版本戳 `5.3.2`
- 契约：`/api/m/*` 未变，`sync.js` 仅新增剥离标记与换行整理、`buildSyncPayload` 字段逐项一致；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游未改
- 客户端：无代码改动（沿用 5.3.0.2 的 `downloadClientApk()` 内置下载器与 `?token=` 兜底）
- 自检（构建后核对）：badging `5.3.2.1`（`5032001`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/16（5.3.2.1）**`
## 5.3.3.1（versionCode 5033001）：仅同步服务端 5.3.3，无客户端代码改动

- 版本：服务端 `5.3.3` → 客户端 `5.3.3.1` / `5033001`（两仓共用），上游 tag `v5.3.3`（`760814e`，main 同提交，2026-12-18）
- 服务端改动（安全修复，与客户端无关）：默认只监听 IPv4（`0.0.0.0`）；新增 `ipv6Listen` 配置（默认 `false`，Web 端开关，开启后需重启应用，附公网暴露风险提示）；`store.js` 增加配置项与旧配置迁移，`web/app.js` / `web/index.html` 增加开关与提示，`manifest` 升到 `5.3.3`
- 字段取值变化（结构未变）：`ipv6Lans` 在 IPv6 监听关闭时返回空数组，开启后恢复 IPv6 地址列表；`lanIp` / `lanIps` / `directBase` 未变
- 契约：`/api/m/*` 未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮未改
- 客户端：无代码改动（沿用 5.3.0.2 的 `downloadClientApk()` 内置下载器与 `?token=` 兜底）
- 自检（构建后核对）：badging `5.3.3.1`（`5033001`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/19（5.3.3.1）**`

## 5.3.4.1（versionCode 5034001）：仅同步服务端 5.3.4，无客户端代码改动

- 版本：服务端 `5.3.4` → 客户端 `5.3.4.1` / `5034001`（两仓共用），上游 tag `v5.3.4`（`b22a8b9`，main 同提交，2026-12-19）
- 服务端改动（设备密钥死锁修复，与客户端无关）：`remote.js` 在设备记录丢失/重建时优先沿用客户端本次携带的合法 `X-Device-Secret`（16–96 位 `A-Za-z0-9_-`），仅缺失或格式不符才签发新密钥并在 `pending` 响应回 `deviceSecret`；`bus-http.js` 只把该密钥传入 `hello()`，`pending` / `result` 响应字段与状态码零变化
- 契约：`/api/m/*` 未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮未改
- 客户端：无代码改动（沿用 5.3.0.2 的 `downloadClientApk()` 内置下载器与 `?token=` 兜底）
- 自检（构建后核对）：badging `5.3.4.1`（`5034001`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/19（5.3.4.1）**`

## 5.3.5.1（versionCode 5030501）：仅同步服务端 5.3.5，无客户端代码改动

- 版本：服务端 `5.3.5` → 客户端 `5.3.5.1` / `5030501`（两仓共用），上游 tag `v5.3.5`（`6c6a24b`，main 同提交，2026-12-20）；`legado-web/manifest` 同时新增 `os_min_version=1.1.3100`
- 服务端改动（Web 端与内部实现，与客户端无关）：搜索页支持返回上一层并调整布局；「手机解析」更名为「外置解析」并区分结果「来自手机 / 来自引擎」；详情页起点样式调整；内置引擎增加章节数校验，避免 TOC 解析卡住
- 服务端附加字段（向后兼容）：`remote.js` 的 `complete()` 成功与失败分支都追加 `by: deviceId || ''`；`server.js` 新增 `viaSourceOf(deviceId, fallback='phone')`（设备列表 + `busweights.deviceKind`：`android → phone`，其它 `→ engine`），搜索 SSE 的 `result` 与 `books` 条目增发 `viaSource`；客户端不消费该字段，缺省行为不变
- 契约：`/api/m/*` 未变；`docs/APP同步接口.md`、`docs/软总线路由与权重.md`、`docs/AI构建指南.md` 上游本轮未改
- 客户端：无代码改动（沿用 5.3.0.2 的 `downloadClientApk()` 内置下载器与 `?token=` 兜底）
- 自检（构建后核对）：badging `5.3.5.1`（`5030501`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/28（5.3.5.1）**`

## 5.3.5.2（versionCode 5030502）：新增视频/短剧源（bookSourceType=4）播放

- 背景：`bookSourceType=4` 的短剧/视频源此前落入文本分支，正文 JS 输出的 m3u8/rtsp/rtmp 直链被当小说正文净化，表现为加载/解析失败；JS 运行期写 `book.type=4` 同样无播放分支。
- 类型模型：`BookSourceType.video=4`；`BookType.video=0b10000000000`（1024，位标志）；`Book.isVideo` 同时识别位类型与未迁移的小整数 `type=4`；`Book.upType()` 与 `BookSource.getBookType()` 补 `video` 映射。
- 播放页：新增 `ui/book/video/VideoPlayActivity` 与 `activity_video_play.xml`，复用 `ExoPlayerHelper.createHttpExoPlayer`；通过 `WebBook.getContent(needSave=false)` 取当前章正文，解析首条 `url,{"headers":{...}}`（兼容 `header`、多行直链），校验 http(s)/rtmp/rtmps/rtsp scheme；支持上下集、集标题、切集 `durChapterIndex` 落库、`#print` 调试章跳过、错误 Toast/AppLog、生命周期暂停与释放。
- 协议支持：新增 `media3-ui`、`media3-exoplayer-hls`、`media3-exoplayer-rtsp`、`media3-datasource-rtmp`（均 1.1.1）；`ExoPlayerHelper` 增加按 scheme 分流的 DataSource——rtmp/rtmps 走 `RtmpDataSource`，其余走缓存+OkHttp 委托，`ResolvingDataSource` 的 `🚧` 头解析（UA/Referer/Cookie 等）对 HLS 分片同样生效；RTSP 由 `RtspMediaSource` 自动接管。
- 入口：`BookInfoActivity.startReadActivity`、`BooksFragment.open`、`BookshelfFragment2.onItemClick`、`ReadBookActivity.changeTo` 四处增加 `isVideo` 分支（切源时迁移入库后起播放页并 finish 阅读页）；Manifest 注册 `VideoPlayActivity`（singleTask + configChanges）。
- 限制：仅设备/media3 可解码编码（常见 H.264/AAC），不支持 DRM、私有加密 HLS、弹幕；明文 HTTP 已由 `usesCleartextTraffic` 与 `network_security_config` 放行。
- 契约：未改 `/api/m/*`、书源 JSON 结构与 FnReader 同步；服务端仍对应 FnReader `5.3.5`。
- 自检（构建后核对）：badging `5.3.5.2`（`5030502`）、apksigner 通过、manifest 无 debuggable、包内 `assets/updateLog.md` 首条 `**2026/12/29（5.3.5.2）**`。