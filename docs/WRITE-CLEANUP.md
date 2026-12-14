# 写文件动作清理（对齐 1.0.0）· 实现与验证

> 目标：把 1.0.0 的 `jsp-webroot-reset` 清理能力扩展到**所有写文件落点**，并加后台自动清扫。

## 一、清理范围（scope）
| scope | 清理对象 | 说明 |
|---|---|---|
| `runs` | 当前会话 `poc-temp/sessions/{sid}/runs/*` | 受管运行目录（out/read/webroot/logs），清后重建 |
| `webroot` | `poc-temp/webroot/jsp-safe`、`jsp-party` | JSP 落地目录；清空前**先停 safeJspServlet**，避免 Windows 文件锁；清后重启并重建目录 |
| `legacy` | `poc-temp/write`、`poc-temp/read` | 历史固定写/读目录（1.0.0 payload 常写这里） |
| `all`（默认） | 以上全部 | — |

## 二、接口
- `GET  /api/session/writes` — 产物清单（webroot / legacy write+read / 运行目录，含文件路径、大小、修改时间、TTL）
- `POST /api/session/cleanup-writes` — body `{"scope":"runs|webroot|legacy|all"}`；返回 `deletedEntries / detail / deleteFailures / hasLockedFiles / message`
- `POST /api/tools/jsp-webroot-reset` — **保留 1.0.0 原端点**（`{"action":"reset"|"clear"}`），内部同样停/启 JSP Servlet
- 兼容：`POST /api/session/cleanup`（清内存 run 记录）仍保留

## 三、后台自动清扫
`CleanupService.sweepExpiredWrites()`（`@Scheduled`，间隔 `lab.sweepIntervalMs`，默认 5 分钟）：
- 扫描 `webroot` / `poc-temp/write` / `poc-temp/read`
- 删除**最后修改时间早于 `lab.runTtlMinutes`（默认 30 分钟）**的文件
- 日志：`cleanup sweep removed N expired write artifacts (ttl=30min)`

## 四、UI
专家模式下方新增「写文件产物」条：
- 状态摘要：`JSP落点 N · legacy a/b · 运行目录 M`
- 按钮：`刷新`、`清理 JSP 落点`（webroot）、`清理 legacy`、`全部清理`
- 明细面板：列出各落点目录与文件（路径 + 大小），清理失败时显示被占用文件

## 五、实测记录
| 用例 | 结果 |
|---|---|
| 造 1 个 jsp + 1 个 write + 1 个 read，`scope=all` | ✅ deleted=5（含目录），failures=0 |
| 清理后目录结构 | ✅ `jsp-safe` / `jsp-party` 自动重建 |
| `scope=webroot` 只清 JSP | ✅ webroot=0，legacyWrite 保持 1 |
| 清理后新写入 JSP 仍可访问 | ✅ HTTP 200（Servlet 已正确重启） |
| 清理后访问已删 JSP | ✅ 404（不崩） |
| `scope=legacy` | ✅ deleted=1 |
| `scope=bogus` | ✅ success=false，提示可选范围 |
| 1.0.0 兼容端点 `jsp-webroot-reset` | ✅ success=true，deleted=1，servletRestarted=true |
| 全站冒烟 | ✅ 78/78 |
