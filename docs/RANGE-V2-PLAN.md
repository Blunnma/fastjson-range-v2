# FastJSON 靶场 v2（range-only）设计与开发方案

> 目标：从 1.0.0（FastJsonParty 集成版 + 工具箱）中剥离工具箱，做**独立的、面向新手学习的 Fastjson 漏洞 Knowledge + 复现靶场**。
> 工具箱后续独立为可视化 jar 工具（武器化方向），本期不实现，只在接口边界上预留。

---

## 一、定位与非目标
### 定位
- **学习型靶场**：面向「懂 Java 基础」的新手，从零理解 Fastjson 漏洞的**原理、链、触发条件、复现、检测与修复**。
- **知识驱动**：每一种利用 = 一篇结构化知识文章 + 一个可切换环境的复现场景，左右联动。
- **独立部署 + 版本管理**：每版本一镜像，纯靶场，无工具箱。

### 非目标（本期）
- 不做 payload 自由生成器 / 武器化利用（属独立 toolbox jar）。
- 不做企业实战扫描器。
- 不保留辅助工具箱 UI（①~⑧ 生成器、FakeMySQL、内存马检测等）。

---

## 二、信息架构与页面布局
```
┌───────────────────────────────────────────────────────────────┐
│ 顶部：品牌 | 当前环境(JDK/Fastjson/CommonsIO/MySQL) | 版本 | 主题 │
├───────────────────────────────────────────────────────────────┤
│ POC 快速选择 Tabs（保留原标签：JNDI+Class / BCEL / C3P0 / ...） │
├───────────────────────────┬───────────────────────────────────┤
│ 左侧：知识库                │ 右侧：复现练习                     │
│ · 章节目录树（按利用分类）   │ · 环境切换条（对应文章版本）        │
│ · 文章：原理/版本/链路/条件  │ · 场景步骤（Step1..N）             │
│ · 调用链图（mermaid）        │ · Payload 框（只读/可微调）        │
│ · 复现步骤 / 检测 / 修复     │ · 发送 → 验证面板（徽章/产物/证据） │
│ · 参考链接 / 前置知识        │ · 会话产物与清理                   │
└───────────────────────────┴───────────────────────────────────┘
        ↑ 拖动分隔条，比例记忆；知识库 ↔ 复现 双向跳转
```
- 保留顶部 **POC 标签页**（原 `poc-nav` 风格），用于快速切换到某个漏洞主题。
- 左右分栏：**左知识、右练习**（与 1.0.0 相反：1.0.0 左侧是场景，v2 左侧是知识库）。
- 双向联动：
  - 文章底部「去复现 →」→ 右侧加载对应场景 + 自动设置文章声明的版本。
  - 右侧「看原理 ←」→ 左侧定位到对应文章锚点。
- 版本感知：文章声明受影响版本；若当前环境不匹配，文章顶部提示「当前环境：不适用/需切换」并给一键切换。

### 知识库文章结构（每篇统一）
1. 概览（一句话 + 难度 + 适用版本 + 前置知识：Java 反射/序列化/JNDI 基础）
2. 背景与原理（Fastjson autoType、checkAutoType、黑名单、缓存绕过等）
3. 调用链跟踪（**图 + 分步说明**：入口字段 → 反序列化 → gadget → sink）
4. 触发条件与限制（版本、依赖、开关）
5. 复现步骤（与右侧场景 Step 一一对应）
6. Payload 说明（字段含义逐个解释，不只给成品）
7. 检测与修复（版本升级、safeMode、autoType 白名单、WAF 特征）
8. 参考（CVE/文章/官方文档）
9. 「去复现 →」按钮

---

## 三、内容体系（核心资产）
### 存储格式
- Markdown + YAML Front Matter，按分类目录：
```
content/knowledge/
  01-autotype-basics.md
  02-jndi-class-bypass.md
  03-templatesimpl.md
  04-bcel.md
  05-c3p0.md
  06-mybatis-bcel.md
  07-commons-io-readwrite.md
  08-mysql-jdbc.md
  09-groovy-aspectj.md
  10-detection-defense.md
```
- Front Matter 字段：
```yaml
id: jndi-class-bypass
title: JNDI + Class 缓存绕过
category: autoType
difficulty: 入门            # 入门/进阶/高级
affected: "<=1.2.47"
dependencies: []
scenario: v147-jndi          # 关联复现场景 id
prerequisites: ["Java 反射基础","JNDI 概念"]
chain:
  - {from: "JSON.parse", to: "autoType 解析", label: "@type"}
  - {from: "java.lang.Class", to: "mappings 缓存", label: "绕过黑名单"}
  - {from: "JdbcRowSetImpl", to: "JNDI Lookup", label: "dataSourceName"}
  - {from: "LDAP/RMI", to: "远程类加载", label: "codebase"}
```
- 调用链图用 **Mermaid**（离线打包）或预渲染 SVG。
- 渲染：**构建期预渲染** Markdown→HTML（commonmark-java），前端只加载 HTML + 目录索引，离线无 CDN；代码高亮与 mermaid 资源本地化。

### 内容与场景解耦
- 内容只描述「知识与期望」；场景由后端 `scenario` 定义（复用 1.0.0 的 SCENARIOS，裁剪工具箱相关）。
- 每篇文章 ↔ 一个或多个场景；场景声明 `knowledgeId`，互相跳转。

---

## 四、技术架构（复用 1.0.0）
### 复用（直接搬）
- `session/`：SessionFilter、WorkspaceService、RunService、RunRecord、Evidence（会话隔离 + 产物清理 + 受管运行）。
- `controller/`：RunController、SessionController、BeaconController、RangeController（版本信息）。
- `FastjsonController` 的 `/api/parse`、`/api/templates`（场景发送所需），**移除**工具箱专用端点。
- `config/`：LabPaths、LabProperties、RuntimeProperties。
- `deploy/range/`：每版本一镜像（LAB_MODE=range）。

### 新增
- `ContentService` + `KnowledgeController`：
  - `GET /api/knowledge/list`（目录树 + 元数据）
  - `GET /api/knowledge/{id}`（渲染 HTML + front matter + 链数据）
  - `GET /api/knowledge/search?q=`
- `ScenarioController`：
  - `GET /api/scenarios`（场景清单 + 关联 knowledgeId + 支持版本）
  - `GET /api/scenarios/{id}`
- 前端重构（不再单文件巨石）：
```
src/main/resources/templates/range.html
src/main/resources/static/range/range.css
src/main/resources/static/range/range.js
src/main/resources/static/range/vendor/{marked? 或预渲染, highlight, mermaid}
```
- 进度记忆（可选，localStorage）：文章「已学」、场景「已复现」勾选，纯前端。

### 模块边界（为未来 toolbox 预留）
- 靶场对外稳定 API：`/api/parse`、`/api/poc/run`、`/api/scenarios`、`/api/range/version`。
- toolbox jar 通过 `RANGE_BASE_URL` 调用上述接口；靶场 UI 不包含任何生成器。

---

## 五、目录结构（本仓库 fastjson-range-v2）
```
fastjson-range-v2/
  pom.xml
  src/main/java/com/vuln/...            # 复用 1.0.0 后端（逐步剔除工具箱端点）
  src/main/resources/
    templates/range.html                # 新双栏页面
    static/range/{range.css,range.js,vendor/...}
    application.yml                     # LAB_MODE=range、lab.*
  content/knowledge/**.md               # 知识库内容
  content/assets/                       # 图片/链图
  deploy/range/{Dockerfile,docker-compose.yml,build-all-versions.sh,README.md}
  prototype/index.html                  # 布局原型（本轮产出）
  docs/RANGE-V2-PLAN.md              # 本方案
```

---

## 六、交付阶段
- **Phase 0（本轮）**：方案 + v2 目录 + 内容规范 + 布局原型。
- **Phase 1（MVP）**：`range.html` 双栏骨架（左知识/右练习）+ ContentService/KnowledgeController + 3 个样板文章（autoType 基础、JNDI+Class、TemplatesImpl）+ 复现联动 + 版本切换。
- **Phase 2**：补齐全部链文章与场景；调用链图、检测/修复章节、搜索、进度记忆。
- **Phase 3**：体验打磨（新手引导、术语提示、错误提示、移动端适配）、每版本镜像与验收。

## 七、验收标准
- 打开页面：左知识库目录 + 文章，右侧场景；切换 POC 标签两侧同步。
- 每篇文章含：原理、链图、触发条件、复现步骤、检测修复、参考。
- 「去复现」一键把右侧切到对应场景与版本；右侧可发送并看到验证面板（产物/证据/命令输出）。
- 文章声明版本与当前环境不匹配时有明确提示与一键切换。
- 纯靶场镜像 `LAB_MODE=range` 无任何工具箱入口；接口满足未来 toolbox 远程调用。
- 内容离线可用（无外网 CDN）。

## 八、风险与对策
- **内容工作量大**：先用 3 篇样板定格式，再批量填充；文章与场景 id 绑定校验。
- **版本矩阵复杂**：每篇文章声明 affected 区间，运行时按 `fastjsonVersion` 计算适用性。
- **巨石页面维护**：v2 起拆分为 HTML/CSS/JS 多文件，组件化。
- **安全边界**：靶场只做教学复现，默认无害 marker 命令；工具箱的武器化能力不进入靶场。
