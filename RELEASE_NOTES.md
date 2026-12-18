# 阅读Pro 5.3.3.1

> 仅同步服务端版本：跟进 FnReader `v5.3.3`（`760814e`），客户端代码零改动。

## 本版说明

- **本版仅同步服务端版本，无客户端代码改动**：上游 `legado-web/manifest` 由 `5.3.2` 升到 `5.3.3`，`/api/m/*` 契约、软总线任务类型、鉴权与错误码全部未变
- 服务端 5.3.3（安全修复）：默认只监听 IPv4（`tcp.listen(PORT, '0.0.0.0')`）；新增 `ipv6Listen` 配置（默认 `false`，Web 端开关，开启后写入 `store.config` 并需重启应用生效，开关附公网暴露风险提示）；送审包继续走源码级构建与语法校验
- 字段取值变化（结构未变）：`ipv6Lans` 在未开启 IPv6 监听时返回空数组 `[]`，开启后恢复 `http://[ip]:<port>` 列表；`lanIp` / `lanIps` / `directBase` 未变，客户端按空数组处理即可
- 上游本轮仅 1 个提交，变更文件：`docs/更新日志.md`、`docs/更新日志.txt`、`legado-web/app/server/src/server.js`、`legado-web/app/server/src/store.js`、`legado-web/app/web/app.js`、`legado-web/app/web/index.html`、`legado-web/manifest`、`tools/release.py`
- 客户端：行为与 5.3.2.1 完全一致，含内置 `DownloadManager` 下载客户端包与浏览器 `?token=` 兜底；服务端关闭 IPv6 监听后，「查看软总线 / 局域网地址」不再出现 IPv6 条目

## 版本与产物

- versionName `5.3.3.1` / versionCode `5033001`（两仓共用，对齐服务端 `5.3.3`）
- `yuedu_pro_app_5.3.3.1-arm64.apk`（arm64-v8a）、`yuedu_pro_app_5.3.3.1-armv7.apk`（armeabi-v7a）
- 包名 `io.legado.pro`，minSdk 24 / targetSdk 33，v1 + v2 双签，无 debuggable