# 阅读Pro 4.1.0.1

> 跟进 FnReader 4.1.0（tag `cf1b90b`，main `0817347`）：停用书源下发、目录缓存合并回传、本地 PDF 不跨端，软总线按新契约调整；沿用 4.0.27 设备密钥。

## 服务端变化（4.1.0）

- `/api/m/sync` 新增 `disabledSources`（停用书源 URL）；`shelf` 剔除本地 PDF，推 PDF 回执计入 `skippedPdf`
- `toc` 任务 payload 带 `chapters` 与 `mode:"cache-merge"`，服务端按 `url`/`title` 去重合并（本地顺序优先、新章节追加）后写回 `book.chapters` 并广播 SSE
- 任务锁修复：持有任务的设备离线/被移除时立即释放并重新派发，不再等 30 秒锁超时
- 新增 `GET /api/client/apk`、`GET /api/client/apk/info`：服务端缓存客户端 APK，未命中回源 GitHub，失败返回 404 `{code:"apk-unavailable", fallback}`；`endpoints` 带 `apk`/`apkInfo`/`apkFallback`
- 书源批量启用 `POST /api/sources/batch-enable`（网页端）

## 客户端变化

- `FnReaderRemote`：新增 `setDisabledSources()` / `isSourceDisabled()`，`execute()` 派发前命中停用源直接跳过（`SkipJobException`，不回传失败、不刷通知）
- `FnReaderRemote.toc()`：改为缓存合并回传——请求目录、本机 `chapters` 缓存、线上抓取结果按 `url`/`title` 去重合并，回传 `merged:true`
- `FnReaderAutoSync`：同步时下发 `disabledSources` 给软总线；推书与批量进度两处跳过本地 PDF
- 沿用 4.0.27 设备密钥（`X-Device-Secret` 落盘 `fnReaderDeviceSecret`）、封面契约与 `409 needToc`，无回退

## 安全修复

- `ReaderProvider` 此前 `android:exported="true"` 且未声明任何权限，任意已安装应用可直接 `content query` 读取书架、书籍信息阅读进度，并可写入、删除书源与书籍（安全联测标为唯一“零前置条件可利用”项）
- 新增 signature 级权限 `io.legado.pro.permission.READER`，挂到 provider 的 `android:readPermission` / `android:writePermission`；同签名应用自动获授，非同签名第三方调用抛 `SecurityException`
- `android:exported` 仍为 `true`，保留与同证书应用对接的能力；如确认无此类对接，后续可进一步改为 `false`

## 版本与产物

- versionName `4.1.0.1` / versionCode `4010001`（两仓共用，对齐服务端 `4.1.0`）
- `yuedu_pro_app_4.1.0.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_4.1.0.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
