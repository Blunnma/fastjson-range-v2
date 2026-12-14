# FastJSON 靶场 v2 · 需求再制定与方案（V2 讨论稿）

> 背景：以 GitHub `FastJsonParty` 同名靶场为基础做过集成（1.0.0：靶场 + 工具箱）。
> 1.0.0 基本达标，但「工具箱 ↔ 靶场」耦合过强；工具箱后续独立为可视化 jar。
> 本轮聚焦**靶场**：左侧「知识库 + 完整调用链跟踪」，右侧「可视化业务场景 + 复现」。
> 参考基准：FastJsonParty 知识库的**利用流程写得详细**（优先参考），但其**未讲清完整利用链的调用过程**——v2 要在此基础上补全。

---

## 一、用户与开发者分析（先想清楚“给谁用、怎么用”）

### 1.1 用户角色
| 角色 | 特征 | 核心诉求 | 典型行为 | 痛点 |
|---|---|---|---|---|
| **新手学习者** | 懂 Java 基础，不会调试 gadget | 看懂“为什么能打” | 读原理 → 看链图 → 点源码 → 在业务页面试 → 看验证 | 专业 payload 页脱离业务、链不完整、看不懂调用 |
| **进阶学习者** | 会基础利用，想深入 | 复现、改参数、理解版本差异 | 改 payload、切版本、对照链步骤 | 版本差异不清、调试成本高 |
| **内容开发者（你/维护者）** | 维护知识库与场景 | 高效写文章、接链、校验 | 写 Markdown/链 JSON、绑场景、预览 | 格式不统一、链数据难维护、链接失效 |
| **未来工具开发者** | 做独立 jar 工具箱 | 稳定接口契约 | 远程调 `/api/parse`、`/api/poc/run` | 靶场/工具边界不清 |

### 1.2 学习行为闭环（v2 的核心逻辑）
```
好奇/问题 → 读原理(左) → 点开调用链(左·下钻源码) → 在业务场景里“像用户一样”触发(右·可视化)
        → 看到验证结果(右·徽章/产物/命令输出) → 回看链解释“为什么” → 记笔记/换版本再试
```
设计必须服务这个闭环：
- **业务锚点**：右上是“真实应用”（登录/资料/订单），而不是一上来就是 JSON 框。
- **链可下钻**：左链图每个节点可展开到「类/方法/源码/参数」，把“黑盒利用”变“白盒理解”。
- **验证即时**：右侧发送后立刻给可读证据，不让新手去服务器找文件。
- **渐进式**：默认「业务场景（引导）」；熟练后切「专家模式（原始 payload）」。

### 1.3 开发者诉求
- 内容可维护：Markdown + 结构化链数据；统一 schema、构建校验、断链检测。
- 代码可复用：沿用 1.0.0 的 `Run/Verify/Session/清理` 与 `/api/parse` 能力。
- 可扩展：后续 toolbox 独立，通过 `RANGE_BASE_URL` 远程调用；靶场接口稳定。
- 低调试成本：把 gadget 源码**预抽取**成带注释的片段，不在运行时反编译。

---

## 二、左侧知识库：以 FastJsonParty 为底稿 + 补全「调用链跟踪」

### 2.1 内容结构（每篇）
1. 概览：一句话、难度、适用版本、依赖、**前置知识（Java 反射/序列化/JNDI 基础）**
2. 利用流程：**参考 FastJsonParty 的详细步骤**（环境准备 → 发送 → 触发 → 结果）
3. **完整调用链跟踪（v2 重点，见 2.2）**
4. 触发条件与版本差异
5. Payload 字段逐项解释（不只给成品）
6. 复现步骤（与右侧场景/业务页面 Step 一一对应）
7. 检测与修复（升级、safeMode、白名单、WAF 特征）
8. 参考（CVE/文章/官方）

### 2.2 调用链面板（点击链节点打开）
**交互目标**：从「利用点」一路点到 Java 代码原理，封装好、少调试。

- **分层树**：按调用层级展开
  `L0 入口(HTTP/字段) → L1 Parser → L2 checkAutoType → L3 gadget 构造 → L4 getter/setter 触发 → L5 sink(exec/JNDI/文件)`
- **每个节点可打开**：
  - **源码**：预抽取的 Java 片段（含类名/方法/行号），高亮当前行；
  - **参数说明**：字段名、来源、可控性、示例值、对应 payload 字段；
  - **说明**：这一步做什么、为什么能过/被拦、版本差异；
  - **上下游**：“上一步/下一步”与“跳到调用栈中某层”。
- **调用栈面包屑**：始终显示当前节点完整路径（类#方法）。
- **逐步演练（Step-through）**：上一步/下一步，配“此时 payload 解析到哪”的说明，新手无需打断点。
- **版本感知**：节点带 `versionNotes`，切版本时自动提示“该步在本版本被黑名单拦截/可绕过”。
- **与 Payload 联动**：点节点可高亮 payload 中对应字段（如 `dataSourceName`）。
- **代码可复制、可折叠**：适合阅读，也可贴到 IDE。

### 2.3 链数据模型（内容开发者填写）
```json
{
  "id": "jndi-class-bypass",
  "entry": "JSON.parse",
  "sink": "JNDI Lookup -> 远程类加载",
  "nodes": [
    {"id":"n1","layer":0,"type":"entry","title":"HTTP 请求字段进入 parse",
     "className":"com.alibaba.fastjson.JSON","method":"parseObject","line":"...",
     "params":[{"name":"text","value":"请求体","desc":"攻击者可控 JSON"}],
     "next":["n2"],"versionNotes":{}},
    {"id":"n2","layer":1,"type":"parser","title":"DefaultJSONParser 识别 @type",
     "className":"com.alibaba.fastjson.parser.DefaultJSONParser","method":"parseObject",
     "next":["n3"],"params":[{"name":"@type","value":"目标类名","desc":"可控"}]},
    {"id":"n3","layer":2,"type":"check","title":"checkAutoType 校验",
     "className":"com.alibaba.fastjson.parser.ParserConfig","method":"checkAutoType",
     "next":["n4"],"versionNotes":{"<=1.2.24":"默认放行","1.2.25-1.2.47":"可用 java.lang.Class 缓存绕过"}},
    {"id":"n4","layer":3,"type":"gadget","title":"JdbcRowSetImpl 实例化",
     "className":"com.sun.rowset.JdbcRowSetImpl","method":"setAutoCommit","next":["n5"]},
    {"id":"n5","layer":5,"type":"sink","title":"JNDI 查询触发",
     "className":"com.sun.rowset.JdbcRowSetImpl","method":"connect","next":[]}
  ],
  "edges": [{"from":"n1","to":"n2","label":"@"},{"from":"n3","to":"n4","label":"放行"}]
}
```
- 源码片段按 `className#method@version` 存在 `content/chain/code/**`，构建期校验引用存在。
- 源码由开发期用 CFR/Procyon 对依赖 jar 反编译抽取（一次性），**运行时不再反编译**。

### 2.4 内容生产与校验（开发者侧）
- 目录：`content/knowledge/<category>/<id>.md` + 同目录 `<id>.chain.json`
- 构建校验：front matter 完整、`scenario` 存在、链节点引用完整、codeRef 存在、版本区间合法。
- 预览：本地 `content preview` 页面，作者改完即时看效果。

---

## 三、右侧靶场：从“纯专业 payload 页”升级为「可视化业务场景 + 专家模式」

### 3.1 问题
现状右侧直接是 `/api/parse` + JSON，缺少“真实应用”的锚点，新手不知道这个 JSON 在业务里对应什么。

### 3.2 设计目标
让学习者先**像普通用户一样使用一个 Fastjson 应用**（登录、改资料、查订单），再在对应字段注入 payload，观察“业务请求”如何变成“漏洞利用”。

### 3.3 方案选项
| 方案 | 描述 | 优点 | 缺点 |
|---|---|---|---|
| A 纯可视化业务应用 | 提供登录页/资料页/订单页，漏洞点藏在字段里 | 直观、贴近真实 | 场景多、开发量大 |
| B 业务场景 + 注入面板 | 业务页面 + 一个“攻击注入”侧栏，选字段注入 | 平衡 | 仍需要多页面 |
| **C 双模式（推荐）** | 默认**业务场景模式**（可视化），可切**专家模式**（原始发送） | 新手/进阶都兼顾，复用现有专家能力 | 需两套视图切换 |

### 3.4 推荐的业务场景（最小闭环，先做 1 个）
**“Fastjson 商城/个人中心”示例应用**（同一 Spring 应用内置）：
- 页面 `/app/login`：真实登录框（用户名/密码）。
- 页面 `/app/profile`：个人资料保存，前端提交 JSON（如 `{"nickname":"x","prefs":"..."}`），**后端用 Fastjson 解析**（漏洞点）。
- 页面 `/app/order`：订单查询 API（JSON 参数）。
- **攻击注入面板**（右侧浮层/侧栏）：
  - 选择漏洞文章/场景 → 自动定位“注入字段”（如 `prefs` 或 `profile`）；
  - 提供“引导模板”（把 `@type` 链塞进字段）与“自定义 payload”；
  - 点击「以业务请求发送」→ 走真实业务端点 → 服务端 Fastjson 解析 → 触发链；
  - 验证面板显示：业务响应（登录成功/失败）+ 安全证据（产物/beacon/命令输出）。
- **模式切换**：顶部 `业务场景 | 专家模式`；专家模式即 1.0.0 的 `/api/parse` 原始发送 + 验证面板。
- **教学提示**：每个业务字段旁有“为什么这里可注入”的小问号，点开对应链节点。

### 3.5 业务宿主应用的技术实现（复用现有能力）
- 新增 `DemoAppController`（Thymeleaf：`demo/login.html`、`demo/profile.html`），后端 `/app/api/*` 用**同一 Fastjson 版本**解析请求（体现真实漏洞）。
- 攻击面板与业务页面同源，复用 `sendManaged` 验证链路；每个会话（`lab_sid`）独立 demo 状态，避免多人串数据。
- 所有 demo 端点仅 `127.0.0.1`，使用无害 marker（文件/beacon/output），不默认执行破坏性命令。
- 业务场景 ↔ 知识文章通过 `scenarioId/knowledgeId` 绑定；「看原理」回左侧对应链节点。

---

## 四、总体信息架构（更新版）
```
顶部：品牌 | 当前环境(JDK/Fastjson/CommonsIO/MySQL) | Range 版本 | 主题
POC 标签页（保留）
┌────────────────────────────┬────────────────────────────────────┐
│ 左：知识库                  │ 右：复现（双模式）                  │
│ 目录树 + 文章               │ [业务场景] [专家模式]               │
│  ├ 原理/流程(FastJsonParty) │ 业务场景：登录/资料/订单 + 攻击面板  │
│  ├ 调用链图（可点击下钻）    │ 专家模式：payload 发送              │
│  │   └ 调用链面板抽屉：      │ 结果：验证面板(徽章/产物/证据/输出)  │
│  │      分层树/源码/参数/说明 │ 环境切换、会话产物与清理            │
│  └ 复现/检测/修复/参考       │                                    │
└────────────────────────────┴────────────────────────────────────┘
```

---

## 五、技术架构（在 1.0.0 上增量）
- 复用：`session/`、`Run/Beacon/Session/RangeController`、`/api/parse`、`/api/templates`、每版本镜像。
- 新增后端：
  - `ContentService`（文章 + 链 JSON 加载/校验/预渲染）
  - `KnowledgeController`：`/api/knowledge/list|{id}|chain|search`
  - `ScenarioController`：`/api/scenarios`（含 knowledgeId、appEndpoint、injectionField）
  - `DemoAppController`：业务示例应用与漏洞端点
- 新增前端（拆文件）：
  - `range.html` + `range.js` + `range.css`
  - `ChainViewer` 组件（分层树 + 源码查看器 + 参数注释）
  - `BusinessMode` 组件（业务页面 + 攻击注入面板）
- 内容管线：Markdown→HTML 预渲染；链 JSON→ChainViewer；源码片段预抽取（CFR，开发期）。
- 接口契约给未来 toolbox：`/api/parse`、`/api/poc/run`、`/api/scenarios`、`/api/range/version`。

---

## 六、阶段计划（更新）
- **Phase 0（已完成）**：方案 + 目录 + 布局原型。
- **Phase 1（知识库 MVP）**：ContentService + KnowledgeController + ChainViewer；3 篇样板（AutoType 基础、JNDI+Class、TemplatesImpl）+ 完整链 JSON 与源码片段；左侧可读可下钻。
- **Phase 2（可视化业务场景）**：DemoApp 登录/资料页 + 攻击注入面板 + 双模式切换；打通「业务请求→验证面板」。
- **Phase 3（全量内容）**：补齐全部利用链文章与链数据；搜索、进度记忆、版本差异提示、检测修复章节。
- **Phase 4（发布）**：每版本 range 镜像、Docker/Ubuntu、内容校验 CI；toolbox 另行启动。

## 七、验收标准（v2）
1. 每个漏洞文章：原理/流程详细（参考 FastJsonParty）+ **完整链节点可逐层展开**。
2. 链节点打开：能看到类/方法/源码/参数/说明，并支持上一步/下一步；版本切换有差异提示。
3. 右侧默认业务场景：能像用户一样登录/改资料；攻击面板可把 payload 注入指定字段并发送；验证面板显示业务响应 + 安全证据。
4. 一键切专家模式：原始 payload 发送仍可用。
5. 文章 ↔ 场景 ↔ 业务端点 三方绑定一致；无断链。
6. 纯靶场镜像 `LAB_MODE=range` 无工具箱；离线可用。

## 八、风险与对策
- **链数据维护成本**：模板化 + 构建校验 + 只对关键链做深，非关键链给简化链。
- **源码片段体积/版本漂移**：仅抽取涉及方法，编译期校验版本；按版本分目录。
- **业务场景开发量**：先做 1 个“登录+资料”最小闭环，验证学习效果再扩展订单等。
- **教学安全**：默认无害 marker，不默认执行危险命令；业务端点仅本机。
- **与 toolbox 边界**：靶场只提供稳定 API，不内置生成器。
