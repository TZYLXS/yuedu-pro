# 阅读Pro 3.4.8.1

同步 FnReader `3.4.8`。**本版仅同步服务端版本，无客户端代码改动。**

## 上游变化

- FnReader `v3.4.8`（main `0f5869b`，2026-11-29T19:28:06Z）：软总线设备清理——24 小时无心跳自动剔除，新增 `POST /api/bus/device` 手动移除；TRE 自动发现把已连上的软总线设备按 `windows/tre@ip:port` 作为候选，不必再扫网段
- 同期并入 `v3.4.7`（`478bd10`）：修电子书扫描误清理——扫描根目录本身位于 `downloads/ebook` 时不再把根目录条目当误收录清掉，避免已 complete 的书每轮被删→重登记→重复下发 TRE 解析
- 同期并入 `v3.4.6`（`f691550`）：设置页改 Chrome 风格左导航 + 卡片布局；TRE 解析端改为自动发现（局域网扫 8790 + 历史发现 + 手动优先），新增 `/api/tre/discover`

## 客户端说明

- `docs/APP同步接口.md` 与 3.4.3 版逐字节一致（48,212 B / `4EBC5F9B…A3D805AF`），`/api/m/*` 路径、字段、鉴权、超时、错误码均无变化
- `docs/软总线路由与权重.md`、`docs/AI构建指南.md` 与上一轮快照逐字节一致
- 新增的 `POST /api/bus/device`、`/api/tre/discover` 为服务端与 Web 端使用，客户端不上报也不调用；本版无代码改动，仅版号对齐服务端
- 上一版实现的 §17.8 正文 `markdown` 回传继续有效，无需调整

## 产物

- `yuedu_pro_app_3.4.8.1-arm64.apk`（arm64-v8a）
- `yuedu_pro_app_3.4.8.1-armv7.apk`（armeabi-v7a）

包名 `io.legado.pro`，版号 `3.4.8.1` / versionCode `3400801`，minSdk 24 / targetSdk 33，正式签名（v1+v2），无 debuggable。
