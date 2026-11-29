# 阅读Pro 3.4.5.1

同步 FnReader `3.4.5`。**本版仅同步服务端版本，无客户端代码改动。**

## 上游变化

- FnReader `v3.4.5`（main `405a553`，2026-11-29T18:49:13Z）：TRE 远端解析接入（FnParse）——新增 treClientUrl / serviceBase / 令牌 / 超时回落配置与测试按钮；扫描时下发解析，按 md 分片接收、无 toc 自动推导、按目录标题归章落库、卡死自动回落本机
- 同期并入 `v3.4.4`（`257928d`）：Markdown 阅读完善——本地 TXT 按 Markdown 标题分章（避免有序列表误判章节）、段落智能拼接（连续列表/引用/代码块不再拆散）、本地电子书返回 markdown 字段、目录标题清理 `#`

## 客户端说明

- `docs/APP同步接口.md` 与 3.4.3 版逐字节一致（48,212 B），`/api/m/*` 契约未变；本版无代码改动，仅版号对齐服务端
- 上一版实现的 §17.8 正文 `markdown` 回传继续有效，无需调整

## 产物

- `yuedu_pro_app_3.4.5.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_3.4.5.1-armv7.apk`（armeabi-v7a）

包名 `io.legado.pro`，版号 `3.4.5.1` / versionCode `3400501`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。
