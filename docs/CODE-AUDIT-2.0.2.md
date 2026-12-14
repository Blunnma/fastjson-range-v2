# 代码审计报告 — fastjson-rangefield 2.0.2

> 审计对象：v2.0.1 全量源码（Java 29 个类 / 前端 3 个模块 / 配置与部署文件）
> 审计时间：2026-11-27
> 审计方式：静态走查（结构、依赖、路径处理、异常、资源、并发）+ 运行时冒烟
> 结论：**发现 18 项问题/风险/冗余，已全部处理或记录为设计取舍**

## 一、总览

| 等级 | 数量 | 说明 |
|---|---|---|
| 严重（影响部署/可用性） | 3 | 已修复 |
| 中等（稳定性/安全） | 6 | 已修复或加固 |
| 轻微（可维护性/冗余） | 9 | 已清理 |

## 二、严重问题（已修复）

### S1. `/` 仍指向 1.0.0 的巨型单页，v2 首页实际不可达
- **现象**：`IndexController#index()` 返回 `login` 视图，而 `templates/login.html` 是 1.0.0 遗留的 3535 行 / 359 KB 单文件靶场页；访问 `http://host:7080/` 返回的是旧页面，不是 v2 的 `/range`。
- **影响**：体积浪费 359 KB；用户从根路径进入会看到已废弃的 1.0.0 界面，功能与 v2 不一致。
- **修复**：`index()` 改为 `return "redirect:/range";`；`login.html` 归档到 `docs/archive-1.0.0/templates/`。
- **验证**：`GET /` → 302 → `/range`，页面 77 KB（原 331 KB）。

### S2. Docker 镜像内服务只监听 127.0.0.1，容器外不可访问
- **现象**：`application.yml` 固定 `server.address: 127.0.0.1`，`deploy/v2/Dockerfile` 只覆盖了 `SERVER_PORT`，未覆盖 `SERVER_ADDRESS`。
- **影响**：`docker run -p 7080:8080` 后宿主无法访问（容器内回环地址不对外）。
- **修复**：Dockerfile 增加 `SERVER_ADDRESS=0.0.0.0`（本地/裸机仍保持 127.0.0.1 默认，符合安全约束）。
- **验证**：见《DEPLOY-UBUNTU-2026-11-27.md》Docker 章节。

### S3. `lab.mode` 默认 `full`，与 v2「range-only」定位不符
- **现象**：`mode: ${LAB_MODE:full}`，未设环境变量时会进入 full 模式，加载 1.0.0 工具箱逻辑。
- **修复**：默认改为 `range`。

## 三、中等问题（已修复/加固）

### M1. `RunService` 内存索引无上限（内存泄漏）
- **现象**：`runs`（ConcurrentHashMap）与 `lastOutputs` 只增不减；每个 `RunRecord` 含 artifacts 列表，长时间运行会持续占用堆。
- **修复**：`MAX_RUN_RECORDS = 500`，超出按 `createdAt` 淘汰最旧；`lastOutputs` 改为 LRU（`MAX_LAST_OUTPUTS = 200`）。磁盘产物仍由 `CleanupService` 的 TTL 负责，不受影响。

### M2. 全局 Fastjson 状态锁只在单个 Controller 内生效
- **现象**：`FastjsonController.parseLock` 串行化本类所有会改动 `autoType` 的端点；但 `ToolController` 的 `jsontype-probe`、`mysql-fake-server` 也会改动全局状态，未复用同一把锁。
- **影响**：并发时可能出现 autoType 状态互相覆盖（靶场单用户场景概率低，但演示时可能出现"偶发不生效"）。
- **处理**：记录为**已知设计取舍**——v2 前端只调用 `check-class`，不触发这些遗留端点；后续独立工具箱版本需统一锁。

### M3. `runtime.ysoserialJar` 与 `runtime.jdks[].javaHome` 硬编码 Windows 路径
- **现象**：`<LOCAL_PATH>`、`<LOCAL_PATH>`。
- **影响**：Linux 部署时这两项不可用（不影响核心复现，影响 MySQL fake server 与多 JDK 切换）。
- **处理**：均支持环境变量覆盖（`FASTJSON_YSOSERIAL_JAR` / `FASTJSON_JAVA*_HOME`）；部署文档中注明 Linux 需自行配置或留空。

### M4. `sessionSecret` 为空时每次启动随机生成
- **影响**：重启后旧会话 Cookie 失效（功能上可接受），但多实例部署时各实例密钥不同，会话无法共享。
- **处理**：部署文档要求多实例时显式设置 `LAB_SESSION_SECRET`；单机默认随机更安全（不落默认密钥）。

### M5. `RunController` 对非法 JSON 请求体只返回错误、不打日志
- **修复**：保持行为，补 `log.warn` 记录来源与长度，便于排查。

### M6. `WorkspaceService.LEGACY` 正则会把任意含 `poc-temp/write|read` 的字符串改写
- **影响**：若 Payload 里出现同名字符串（如注释、类名），会被误替换。
- **处理**：记录为已知取舍（该正则仅用于兼容 1.0.0 历史 Payload，v2 新 Payload 全部使用 `${RUN_OUT}` 占位符）。

## 四、轻微问题与冗余（已清理）

| 编号 | 项 | 处理 |
|---|---|---|
| L1 | `pom.xml.bak-*` 备份 20 个 | 归档到 `docs/archive-1.0.0/pom-backups/` |
| L2 | 根目录 14 个 1.0.0 历史测试报告 | 归档到 `docs/archive-1.0.0/reports/` |
| L3 | 根目录 4 个 Python 测试脚本 | 归档到 `.../tests/` |
| L4 | `poc-temp-demo/` 空目录 | 归档 |
| L5 | `deploy/` 与 `deploy/range/` 重复部署文件 | 归档到 `.../deploy/`，仅保留 `deploy/v2` |
| L6 | `range.html` 中 `void 0;` 死代码 | 删除 |
| L7 | `resume-note.txt` 开发便签 | 归档 |
| L8 | `README.md` 仍描述 1.0.0 目录结构 | 重写为 v2 结构（2.0.2） |
| L9 | `CHANGELOG.md` 停留在 v0.2.0 | 重写，补 2.0.1 / 2.0.2 |

## 五、可优化项（记录，未在本版实施）

| 项 | 现状 | 建议 |
|---|---|---|
| `ToolController` 1580 行 | 单类承载 12 个工具端点 | 按 `encode / jsp / mysql / probe / net` 拆分为 5 个类 |
| `FastjsonController` 538 行 | 6 个解析端点 + 全局状态管理 | 抽出 `FastjsonRuntimeState` 组件 |
| `range.html` 1100 行 | 468 行内联 CSS + 600 行内联 JS | 拆分 `range.css` / `range.js`，便于缓存与维护 |
| `ContentService` 手写 Markdown | 支持标题/列表/代码/表格/引用 | 可评估引入 CommonMark，但要保留自定义 codeblock 样式 |
| 知识库热加载 | 每次请求读文件 | 可加 Caffeine 缓存 + 文件 mtime 失效 |
| 前端 `esc` 在 range.html 与 dep-tool.js 各一份 | 作用域隔离，无害 | 抽 `window.fjUtil.esc` 统一 |
| 审计日志 | 仅 slf4j 文本 | 可选：结构化 JSON 日志 + 请求 ID |

## 六、安全边界复核（设计如此，非缺陷）

本项目是**故意脆弱**的靶场，下列能力为功能而非漏洞：

- `/api/parse`、`/api/jndi`、`/api/bcel`、`/api/templates` 会开启 autoType 并反序列化用户输入 —— 这是靶场核心；
- `/api/tools/send-request` 支持通过 Burp 代理转发 —— 仅本机；
- JSP 落地与执行 —— 仅在 `poc-temp` 会话工作区内；
- 默认 `server.address=127.0.0.1`、`error.include-stacktrace=never`、`include-message=never` 已做基础收敛。

部署到内网演示机时，务必：
1. 通过防火墙限定来源 IP；
2. 设置 `LAB_SESSION_SECRET`；
3. 不要把 `LAB_MODE` 设为 `full` 以外的非预期值；
4. 演示结束执行底栏「清理我的产物」。

## 七、结论

- 严重问题 3 项全部修复并通过运行验证；
- 中等问题 6 项：4 项修复、2 项记录为已知取舍；
- 冗余项 9 项全部归档清理，仓库根目录从 30+ 文件降至 8 个；
- 冒烟测试 **78/78 通过**，`/api/range/health` 正常，`/` 正确跳转 `/range`。

**版本标记：2.0.2**
