# 阅读Pro 4.1.3.1

> 仅同步 FnReader `v4.1.1`–`v4.1.3`（服务端 `4.1.3`，main `211d494`）：客户端代码零改动，联网契约与 4.1.0.1 完全一致。

## 本版说明

- 上游三个版本均为服务端自身修复，`/api/m/*` 路径与参数、回传字段、软总线任务类型与超时、错误码未变
- `/api/m/content` 新增本地 md/电子书直返（`via`、`markdown`），服务于网页端阅读；APK 正文走本机书源，不使用该接口
- toc 合并改按客户端回传顺序、URL 主键去重，本地独有章按相邻位置插入；本端回传顺序与新口径一致，无需改码
- 重启后未完成的 toc 任务重新挂接、同书任务复用 `reused:true`，均为服务端内部行为
- `deviceSecret` 宽限收紧只影响「已签发但带错密钥」的设备；本端仅在拿到密钥后附带请求头，行为不变
- 因此本版不打包任何客户端代码改动，只升版号

## 版本与产物

- versionName `4.1.3.1` / versionCode `4010301`（两仓共用，对齐服务端 `4.1.3`）
- `yuedu_pro_app_4.1.3.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_4.1.3.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable
- 上一版 4.1.0.1：跟进服务端 4.1.0（停用书源、目录缓存合并、PDF 不跨端），并修 `ReaderProvider` 导出无权限（signature 级）
