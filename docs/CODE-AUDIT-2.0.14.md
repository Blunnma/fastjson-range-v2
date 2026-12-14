# 代码审计与全量软件测试报告 — FastJSON 靶场 v2.0.14

> 审计对象：fastjson-range-v2 2.0.13 源码（31 个 Java 类 / 前端 range.html + dep-tool.js / 配置与部署文件）
> 审计时间：2026-11-27
> 审计方式：静态走查 + 全量接口测试 + 浏览器 UI 回归 + 运行时切换实测 + Ubuntu 部署复测
> 版本标记：**2.0.14**

## 一、结果总览

| 等级 | 数量 | 状态 |
|---|---|---|
| 功能缺陷（已修复） | 4 | ✅ 全部修复并回归 |
| 设计取舍 / 已记录风险 | 6 | 记录，不阻塞发布 |
| 测试用例 | 34（full-test）+ 78（smoke） | 全部通过 |

## 二、已修复缺陷

### B1. 缺少必填请求参数返回 500（中）
- **现象**：`GET /api/knowledge/search`（无 q）、`GET /api/knowledge/source`（无 className）返回 `500 {"error":"internal_error"}`。
- **原因**：`GlobalExceptionHandler` 只处理 `Exception` 兜底，Spring 的 `MissingServletRequestParameterException` 被当成未知异常。
- **修复**：新增 `MissingServletRequestParameterException`、`MethodArgumentTypeMismatchException` 处理，统一 400。
- **验证**：两接口均返回 `400 {"success":false,"error":"bad_request","message":"缺少参数: ..."}`。

### B2. 不支持的 HTTP 方法返回 500（中）
- **现象**：`POST /api/knowledge/list` 返回 500，而不是 405。
- **原因**：`HttpRequestMethodNotSupportedException` 落入通用异常处理。
- **修复**：新增对应 handler，返回 `405 method_not_allowed`。
- **验证**：`POST /api/knowledge/list` → 405。

### B3. `POST /api/poc/run` 请求体为 `null` 时 NPE 500（高）
- **现象**：`body=null` 时接口 500 `NullPointerException`，日志显示 `RunController.run` 对 `JSON.parseObject("null")` 的返回值直接调用 `getString`。
- **修复**：解析后判断 `j == null`，返回 400「请求体不能为 null」。
- **验证**：`null` → 400；`{}` 仍正常创建 run。

### B4. 验证回连接口对不存在的 run 返回假成功（中）
- **现象**：`POST /api/verify/beacon?rid=r000-nonexistent`、`/api/verify/output?rid=...` 均返回 `{"ok":true}`，实际未记录任何证据；易造成「beacon 已回连」的误判。
- **原因**：`RunService.addEvidence/setOutput/addOutputBySid` 为 `void`，控制器无法感知 run 是否存在。
- **修复**：三个方法改为返回 `boolean`；控制器对未知 rid/sid 返回 404，对有效 run 返回 200。
- **验证**：无效 rid → 404；有效 rid → 200 且证据数增加。

## 三、设计取舍 / 已记录风险（未改动）

| 编号 | 项 | 说明 | 建议 |
|---|---|---|---|
| R1 | 靶场反序列化端点 | `/api/parse`、`/api/jndi`、`/api/bcel`、`/api/templates` 故意开启 autoType，属功能而非漏洞 | 仅限本机/隔离环境，部署时加来源 IP 限制 |
| R2 | `ToolController` 1580 行 / 12 个工具端点 | 1.0.0 遗留工具箱，v2 前端仅用 `check-class`；包含 fake MySQL 进程启动等重逻辑 | 后续拆分为独立模块或 range 模式下禁用 |
| R3 | JSP webroot 全局共享 | `poc-temp/webroot` 为全局 docBase，`/api/session/writes` 会列出所有会话的 JSP 产物，`cleanup-writes scope=all` 会全局清理 | 多租户隔离要求高时改为按会话子目录挂载 |
| R4 | `RunService.get` 并发刷新产物 | 多线程调用会重新扫描并 `addAll` webroot 产物，理论上可能重复 | 单用户靶场影响可忽略；高并发场景可加锁 |
| R5 | `ContentService` 每次请求全量解析 Markdown | 29 篇文章 list 33ms / validate 157ms，当前可接受 | 文章量级增长后加 mtime 缓存 |
| R6 | 1.0.0 切换逻辑无回滚 | 按用户要求原样移植：Maven 构建失败时服务保持停止，需手工拉起 | 已记录；需要时再加看门狗（会偏离 1.0.0） |

## 四、测试执行记录

### 4.1 静态检查
- 全量 Java 类走查：Controller 异常出口、路径解析（`LabPaths.resolve` / `ToolController.resolveAllowedPath`）、会话 Cookie 签名、工作区路径、文件清理、Run 配额与 TTL。
- 前端走查：`range.html` 的 HTML 转义（`esc`）、文章预加载、切换逻辑、响应 JSON 格式化、主题切换。

### 4.2 接口测试（`tools/full-test.mjs`，34 项）
覆盖：版本/健康、29 篇文章逐篇、搜索、源码接口、404/400/405、`/api/poc/run` 正常/非法 JSON/null/缺 payload/错误端点、10 并发、跨会话 404、run 清理、会话用量、runtime list、静态资源、Beacon 有效/无效。

| 节点 | 结果 |
|---|---|
| 本机 7080 | **34/34** |
| Ubuntu 7080（JAR） | **34/34** |
| Ubuntu 7081（Docker） | **34/34** |

### 4.3 冒烟测试（`tools/smoke-test.mjs`，78 项）
| 节点 | 结果 |
|---|---|
| 本机 7080 | **78/78** |
| Ubuntu 7080 | **78/78** |
| Ubuntu 7081 | **78/78** |

### 4.4 浏览器 UI 回归
- 29 个知识库标签逐一点击：全部渲染成功，无空标题；
- 搜索「JNDI」命中 4 篇；主题切换明/暗往返正常；
- 控制台 **0 个 JS 异常**；
- 切换中（`switching` + `restarting...`）点标签、阅读文章正常，无「加载失败」覆盖。

### 4.5 运行时切换
| 方向 | 总耗时 | 失败探测 | 结果 |
|---|---|---|---|
| 1.2.47 → 1.2.68 | 8.74 s | 6 次 | 成功，PID 变化 |
| 1.2.68 → 1.2.47 | 8.25 s | 6 次 | 成功，PID 变化 |

### 4.6 Ubuntu 部署
- JAR 7080：2.0.14，`fastjsonVersion=1.2.47`，`fastjsonLibraryVersion=1.2.47`；
- Docker 7081：2.0.14，同上；
- 商城 `/app/shop`、登录 `/app/login`、个人中心 `/app/profile` 均 200。

## 五、结论

- 发现并修复 **4 个功能缺陷**（2 个 500 错误、1 个 NPE、1 个假成功）；
- 剩余 6 项为靶场设计取舍或低风险优化项，已记录；
- 全量测试：**本地/Ubuntu JAR/Ubuntu Docker 三节点 full-test 34/34、smoke 78/78**；
- 版本发布：**2.0.14**。
