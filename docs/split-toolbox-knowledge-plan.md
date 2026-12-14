# 靶场知识库 / 辅助工具箱 分离方案

> 目标：在**单页面应用**内把「靶场知识库（POC 复现知识）」与「辅助工具箱（编码/写文件/Fake Server 等操作）」清晰分离，互不干扰，同时保留共享的运行时上下文（JDK / Fastjson 版本切换）。

---

## 1. 现状诊断（证据）

当前全部塞在 `src/main/resources/templates/login.html`（约 **325 KB / 3130 行**），一个页面从上到下混排：

| 区块 | 结构锚点（行号） | 归属 | 说明 |
|---|---|---|---|
| Header + 运行时切换 | 417–429 | **共享** | JDK / Fastjson / MySQL 选择 + 切换口令 + 版本徽标 |
| POC 快速选择 + 环境上下文条 | 433–446 | **共享/知识库** | `#scenarioQuickSelect`、`#envContextBar` |
| 场景标签栏 | 447–451 | 知识库 | `.tabs-wrapper` / `#tabBar` |
| 辅助工具箱（`<details id="toolboxPanel">`） | 453–~750 | **工具箱** | 8 个可折叠面板：①UA 发包 ②Payload 编码 ③WAF 编码 ④JSP/JDK8 写文件 ⑤JDK11 写文件 ⑥Fake MySQL ⑦1.2.83 POC 构造器 ⑧内存马检测 |
| 场景内容 | 760+（`const SCENARIOS`） | 知识库 | 9 大分组（鉴别/版本检测/依赖探测/≤1.2.24/≤1.2.47/1.2.60~67/≤1.2.68/≤1.2.83/WAF） |
| 渲染/交互 JS | 1528+ `render()`、`switchTo()`、`window.send()` | 混合 | 知识库与工具箱的 DOM/事件都写在同一 script 里 |

问题：
1. 工具箱是一个 `details` 折叠块夹在 POC 标签栏和场景内容之间，用户读 POC 时容易被工具面板打断；工具面板一展开把知识库顶下去。
2. 二者共用同一批全局变量/函数（`SCENARIOS`、`switchTo`、`render`、`showToolResponse`…），JS 命名空间污染，改动互相牵连。
3. 单文件 325KB，CSS/JS/数据/HTML 全耦合，难以维护和并行开发。

---

## 2. 分离目标与原则

1. **一级信息架构分离**：知识库与工具箱是两个并列的“一级视图”，有明确的顶部一级导航。
2. **共享外壳保留**：Header、运行时版本切换、环境上下文条（当前 JDK/Fastjson/Commons-IO/MySQL）作为**全局共享**，两个视图都能看到并使用。
3. **可深链、可回退**：知识库某条 POC、工具箱某个面板都能通过 URL 直达，浏览器前进/后退有效。
4. **状态不丢**：切换视图时，知识库当前选中的场景、工具箱已填的输入不应被销毁。
5. **零/低构建**：不引入打包器也能跑（Chrome 直接可调试）；后续可平滑升级到 ES Module。
6. **渐进式迁移**：先做“逻辑分离（IA）”，再做“物理拆分（文件）”，每步可回滚。

---

## 3. 布局方案对比与选型

| 方案 | 优点 | 缺点 | 适配本场景 |
|---|---|---|---|
| **A. 顶部一级标签页** | 语义清晰（“知识/工具”两个心智模式）；实现简单；切换成本低；共享 header 自然 | 两视图不能同屏 | ★★★★★ |
| B. 前端路由（多视图，无可见标签） | 可深链、可前进后退 | 缺可见入口，用户不知道有“工具”这页；需额外导航 | ★★（应作为 A 的补充而非替代） |
| C. 左右分栏 | 可边看 POC 边用工具 | 工具箱是大量表单/文本域，右栏过窄体验差；小屏无法用；知识库需要宽幅 | ★★（可作为“并排模式”高级开关） |
| D. 抽屉/侧滑工具面板 | 不打断阅读 | 工具面板内容多，抽屉空间不足 | ★★ |

**推荐：A + B 组合**——**顶部一级标签（知识库 / 辅助工具箱）+ Hash 路由**。
- 一级标签提供显式入口和视觉分离；
- Hash 路由提供深链与前进后退（`#/kb/...`、`#/tools/...`）；
- 知识库内部保留现有的“场景二级标签 + 快速选择”，工具箱内部保留现有的折叠面板；
- 未来如需“边看边用”，再加一个可选「并排」按钮（右栏挂工具箱），不影响主结构。

---

## 4. 推荐信息架构（线框）

```
┌───────────────────────────────────────────────────────────────────────┐
│ ⚡ FastJSON 全版本漏洞靶场     [知识库] [辅助工具箱]   JDK▾ Fastjson▾ [切换口令][切换] v1.2.47 │  ← 共享 Header + 一级标签 + 运行时切换
├───────────────────────────────────────────────────────────────────────┤
│ 当前环境：JDK17 · Fastjson 1.2.47 · Commons-IO 2.6 · MySQL 5.1.47 · 当前POC …          │  ← 共享环境条（两视图共用）
├───────────────────────────────────────────────────────────────────────┤
│ #/kb 视图：                                                            │
│   POC 快速选择 [▾]   |  分组Tab: 鉴别 / 版本检测 / ≤1.2.24 / ≤1.2.47 ... │
│   ┌ 场景卡片：标题 / 原理 / 适用版本 / 依赖Gadget / Payload 文本域 / 复现步骤 / 发送按钮 ┐│
│   └───────────────────────────────────────────────────────────────┘│
│                                                                        │
│ #/tools 视图：                                                          │
│   ┌ ① UA 发包 ② Payload 编码 ③ WAF 编码 ④ JSP/JDK8 写文件                │
│   │ ⑤ JDK11 写文件 ⑥ Fake MySQL ⑦ 1.2.83 POC 构造器 ⑧ 内存马检测（折叠面板）│
└───────────────────────────────────────────────────────────────────────┘
```

路由表：

| Hash | 视图 | 说明 |
|---|---|---|
| `#/kb` | 知识库首页 | 默认选中第一个场景 |
| `#/kb/{groupId}/{scenarioId}` | 知识库-指定场景 | 如 `#/kb/v147/v147-bcel` |
| `#/tools` | 工具箱首页 | 顶部面板 |
| `#/tools/{panelId}` | 工具箱-指定面板并展开 | 如 `#/tools/fake-mysql` |

---

## 5. 组件边界（谁共享、谁独占）

| 层 | 组件 | 归属 |
|---|---|---|
| 外壳 | Header、品牌、主题切换 | 共享 |
| 外壳 | 运行时选择器（JDK/Fastjson/Commons-IO/MySQL）+ 切换口令 + 切换按钮 + 版本徽标 | **共享**（工具操作依赖运行版本） |
| 外壳 | 环境上下文条 `#envContextBar` | 共享（两视图都展示） |
| 外壳 | 一级标签「知识库 / 辅助工具箱」 | 共享 |
| 知识库 | POC 快速选择、分组标签、场景卡片、Payload 文本域、复现步骤、发送/复制/WAF | 知识库独占 |
| 工具箱 | 8 个工具面板、工具响应区 | 工具箱独占 |
| 服务 | `api.js`（fetch 封装）、`events.js`（运行时变更广播）、`util.js`（htmlEscape 等） | 共享 |

关键：**运行时版本变更事件**由外壳广播，知识库订阅它刷新“适配性/置灰”，工具箱订阅它刷新“依赖是否可用（如 MySQL 驱动版本）”。

---

## 6. 目录结构建议

### 6.1 前端（推荐，零构建）

```
src/main/resources/
├── templates/
│   └── index.html                     # 仅“壳”：header + 一级标签 + 两个空 section（原 login.html 迁移而来）
└── static/
    ├── favicon.svg
    ├── css/
    │   ├── base.css                # 变量、reset、主题（浅/深）
    │   ├── layout.css              # header / 一级标签 / 环境条 / 容器
    │   ├── knowledge.css           # 场景卡片、标签栏、步骤面板
    │   └── toolbox.css             # 工具面板、编码器、结果区
    ├── js/
    │   ├── app.js                     # 引导：注册路由、初始化共享服务、渲染外壳
    │   ├── core/
    │   │   ├── router.js              # hash 路由（#/kb, #/tools...）
    │   │   ├── api.js                 # fetch 封装（/api/info,/api/runtime/*,/api/parse,/api/tools/*）
    │   │   ├── events.js              # 事件总线（runtime-changed 等）
    │   │   └── dom.js                 # el()/htmlEscape()/qs() 等工具
    │   ├── knowledge/
    │   │   ├── knowledge.view.js      # 渲染知识库视图、二级标签、快速选择
    │   │   ├── scenarios.data.js      # 原 SCENARIOS 数组（纯数据，最大的一块）
    │   │   └── scenario.card.js       # 单个场景卡片渲染 + 发送/复制/WAF 行为
    │   └── toolbox/
    │       ├── toolbox.view.js        # 渲染工具箱视图（面板容器、折叠）
    │       ├── toolbox.data.js        # 面板元数据（id/标题/图标/顺序）
    │       └── panels/
    │           ├── memshell.js        # ⑧ 内存马检测
    │           ├── ua-send.js         # ① UA 发包
    │           ├── payload-encode.js  # ② Payload 编码
    │           ├── waf-encode.js      # ③ WAF 编码
    │           ├── jsp-write.js       # ④ JSP/JDK8 写文件
    │           ├── jdk11-write.js     # ⑤ JDK11 写文件
    │           ├── fake-mysql.js      # ⑥ Fake MySQL
    │           └── json-type.js       # ⑦ 1.2.83 POC 构造器
    └── payloads/
        ├── knowledge/                 # 从现有 static/payloads 迁移（POC 模板）
        └── shared/                    # 可选：工具箱引用的小样本
```

> 说明：
> - 工具箱面板建议用「每个 panel 模块导出 `{id,title,mount(el)}`」的形式，`toolbox.view.js` 只负责按顺序 mount，实现真正解耦。
> - 若希望更彻底，可把 8 个面板的静态 HTML 放到 `static/fragments/toolbox/*.html`，`mount()` 里 `fetch` 注入；这样 index.html 更干净。属可选项。

### 6.2 后端（可选，建议“保持 API 稳定、仅做命名归类”）

现有 API 已基本分区：知识库主要用 `POST /api/parse|jndi|bcel|raw|templates|login`、`GET /api/info`；工具箱用 `POST /api/tools/*`、`GET/POST /api/runtime/*`。

建议**不拆服务、不改接口**（避免前端大改与回归风险），仅在前端 `api.js` 里按 `knowledgeApi` / `toolboxApi` 两个对象归类调用即可。若未来要拆后端模块，可再抽 `KnowledgeController` / `ToolboxController` 门面，但**不是本方案必需项**。

---

## 7. 具体改造步骤（分阶段、可回滚）

### Phase 0：准备（0.5h）
1. 新建分支：`git checkout -b refactor/split-kb-toolbox`（不提交主线）。
2. 备份 `login.html` 为 `login.legacy.html`（临时，迁移完成后删除）。
3. 记下现有页面回归脚本 `test_page_compat.py` / `test_page_poc.py` 的检查点，作为验收基线。

### Phase 1：逻辑分离（IA，单文件内，风险最低，先落地）
> 只改 `login.html` 内部结构，不拆文件，1~2 天可完成并验证。

1. **在 Header 增加一级标签**（放在品牌与运行时选择器之间）：
   ```html
   <nav class="top-nav" role="tablist">
     <button class="top-tab active" role="tab" data-view="kb"    aria-selected="true">知识库</button>
     <button class="top-tab"        role="tab" data-view="tools" aria-selected="false">辅助工具箱</button>
   </nav>
   ```
2. **用两个 section 包住现有区块**：
   - 把「POC 快速选择 + 环境条 + 场景标签栏 + 场景内容」整体包进 `<section id="view-kb" class="view">`；
   - 把 `<details id="toolboxPanel">…</details>` 整体移入 `<section id="view-tools" class="view hidden">`；
   - 环境条若希望两视图共享，则放到两个 section 之外的共享区（推荐）。
3. **增加视图切换函数 + hash 路由**（见 §8 骨架）：点击一级标签切换 `.hidden`，同步 `location.hash`，并 `history.pushState`。
4. **状态保留**：视图切换只做 `display:none` / `classList.toggle('hidden')`，**不销毁 DOM**；工具箱首次进入时才 `mount`（懒加载），之后保留。
5. **锚点迁移**：`switchTo(id)` 内更新 hash 为 `#/kb/{group}/{id}`；旧 `#sXxx` 链接在路由里做一次映射兼容。
6. 验收：两视图切换正常、知识库现有功能不回归、工具箱面板全部可展开、刷新后停在正确视图。

### Phase 2：物理拆分（1~2 天）
> 把单文件拆成 §6.1 的目录结构，纯搬运 + 连接，不改逻辑。

1. 抽 CSS：把 `<style>` 内容按 `base/layout/knowledge/toolbox` 拆到 4 个 `.css`，`index.html` 用 `<link>` 引入。
2. 抽数据：`const SCENARIOS = [...]` 原样移到 `js/knowledge/scenarios.data.js`，导出 `window.KB_SCENARIOS`。
3. 抽知识库视图：`render()/switchTo()/updateCurl()/send()` 等移入 `knowledge.view.js` + `scenario.card.js`。
4. 抽工具箱视图：8 个面板按 `panels/*.js` 拆分，每个导出 `mount(container)`；`toolbox.view.js` 汇总。
5. 抽共享：`api.js`（fetch 封装）、`events.js`（runtime-changed）、`dom.js`（htmlEscape/el）、`router.js`。
6. `app.js` 作为入口，按顺序 `<script src>` 引入（普通脚本，IIFE 命名空间，避免全局污染）。
7. 验收：同 Phase 1，且文件职责单一、单文件 < 500 行。

### Phase 3：面板模块化 & 深链（1~2 天，可选增强）
1. 工具箱每个面板支持 `#/tools/{panelId}` 自动展开并滚动到可视区。
2. 知识库场景支持 `#/kb/{group}/{id}` 直达，并高亮二级标签与快速选择。
3. 增加「复制当前深链」按钮，便于分享某条 POC。
4. （可选）「并排模式」：右下角按钮把工具箱以右侧抽屉打开，与知识库同屏。

### Phase 4：收尾
1. 删除 `login.legacy.html`；`IndexController` 返回视图名改为 `index`（或保留 `login` 别名路由）。
2. 更新 `test_page_compat.py`：增加「切换一级标签」「深链直达」「两视图无控制台报错」用例。
3. 更新 README / 截图。

---

## 8. 路由与状态设计（代码骨架）

### 8.1 shell（index.html 片段）
```html
<header class="app-header">
  <div class="brand">⚡ FastJSON 全版本漏洞靶场</div>
  <nav class="top-nav" role="tablist">
    <button class="top-tab" data-view="kb"    role="tab">知识库</button>
    <button class="top-tab" data-view="tools" role="tab">辅助工具箱</button>
  </nav>
  <div class="runtime-switch">…JDK/Fastjson 选择 + 切换口令 + 切换…</div>
</header>
<div class="env-context" id="envContextBar">…当前环境…</div>
<main>
  <section id="view-kb"    class="view"></section>
  <section id="view-tools" class="view hidden"></section>
</main>
```

### 8.2 极简 hash 路由（core/router.js）
```js
window.Router = (function () {
  const routes = [];                 // { re, handler }
  function add(pattern, handler) {
    routes.push({ re: new RegExp('^' + pattern.replace(/:\w+/g, '([^/]+)') + '$'), handler });
  }
  function parse() {
    const hash = (location.hash || '#/kb').replace(/^#/, '');
    for (const r of routes) {
      const m = hash.match(r.re);
      if (m) { r.handler(m.slice(1)); return; }
    }
    location.hash = '#/kb';
  }
  window.addEventListener('hashchange', parse);
  return { add, start: parse, go: h => (location.hash = h) };
})();
```

### 8.3 app.js 启动 & 视图切换
```js
Router.add('/kb',            () => showView('kb'));
Router.add('/kb/:group/:id', (g, id) => { showView('kb'); KB.select(id); });
Router.add('/tools',         () => showView('tools'));
Router.add('/tools/:panel',  p => { showView('tools'); Toolbox.open(p); });

let toolsMounted = false;
function showView(name) {
  document.querySelectorAll('.view').forEach(v => v.classList.add('hidden'));
  document.getElementById('view-' + name).classList.remove('hidden');
  document.querySelectorAll('.top-tab').forEach(t =>
    t.classList.toggle('active', t.dataset.view === name));
  if (name === 'tools' && !toolsMounted) { Toolbox.mount(document.getElementById('view-tools')); toolsMounted = true; }
  localStorage.setItem('lab.lastView', name);
}
Router.start();
```

### 8.4 事件总线（core/events.js）
```js
window.Bus = (function () {
  const map = {};
  return {
    on: (e, f) => (map[e] = map[e] || []).push(f),
    emit: (e, d) => (map[e] || []).forEach(f => f(d))
  };
})();
// 运行时切换成功后：Bus.emit('runtime-changed', info) —— 知识库与工具箱各自订阅刷新
```

> 关键：知识库与工具箱**不互相引用**，只通过 `Bus` 与 `Router` 通信；数据文件（scenarios/tools）只提供数据，不操作 DOM。

---

## 9. 样式拆分与命名空间

- 统一前缀避免冲突：知识库 `.kb-*`、工具箱 `.tb-*`、外壳 `.app-*`。
- 变量（`--primary` 等）放 `base.css` 的 `:root`；`body.theme-light` 覆盖保持现有浅色默认。
- 折叠/标签/输入框等通用控件抽为 `.ui-*` 公共类。

---

## 10. 兼容、迁移与回滚

- **旧链接兼容**：老页面用 `#sXxx` 定位场景，新路由首帧做一次映射：`#sXxx -> #/kb/{group}/sXxx`。
- **入口兼容**：`IndexController` 现返回 `login`；迁移时保留 `login` 视图名指向新 `index.html`，或新增 `/app` 路由，避免书签失效。
- **回滚**：整改变更在 `refactor/split-kb-toolbox` 分支；Phase 1 完成后即可上线验证，异常直接切回 `login.legacy.html`。
- **无构建依赖**：全部普通 `<script>`，Chrome 直接可调试；不引入 npm 才可运行的方案。

---

## 11. 测试与验收清单

- [ ] 一级标签「知识库 / 辅助工具箱」可切换，`aria-selected` 正确，键盘可操作。
- [ ] 知识库：9 个分组、全部场景可切换；发送/复制/WAF/步骤面板功能不回归。
- [ ] 工具箱：8 个面板全部可展开与操作；首次进入懒加载、二次进入状态保留。
- [ ] 深链：直接访问 `#/kb/v147/v147-bcel`、`#/tools/fake-mysql` 能正确打开；刷新不丢视图。
- [ ] 浏览器前进/后退可用。
- [ ] 运行时切换后，两视图的“适配性/依赖提示”同步刷新。
- [ ] 控制台无报错；`test_page_compat.py`、`test_page_poc.py` 通过。
- [ ] 单文件行数：index.html < 500 行；每个 JS 模块 < 500 行。

---

## 12. 风险与取舍

| 风险 | 影响 | 缓解 |
|---|---|---|
| 拆分时遗漏内联事件/全局函数 | 功能失效 | Phase 1 只移容器不改逻辑；Phase 2 按面板逐个迁移并回归 |
| SCENARIOS 数据含 HTML 字符串（含 `<code>`） | 迁移后转义/渲染差异 | 原样搬运，保持 `innerHTML` 渲染路径不变 |
| 工具箱面板依赖全局 `showToolResponse` 等 | 拆分后引用断裂 | 先抽 `dom/ui` 公共层，再迁面板；或面板内部自持 |
| 深链与运行时切换互相触发刷新 | 刷新循环 | 路由只切视图，不触发版本切换；版本变更由用户显式操作 |
| 无构建导致脚本数量多 | 首屏请求多 | 文件不大，HTTP/1.1 可接受；后续可加简单合并/HTTP2 |

---

## 13. 工作量与里程碑

| 阶段 | 内容 | 预估 |
|---|---|---|
| Phase 0 | 分支/备份/基线 | 0.5 天 |
| Phase 1 | 一级标签 + 两 section + hash 路由 + 懒加载 | 1~2 天 |
| Phase 2 | CSS/JS/数据/面板物理拆分 | 1~2 天 |
| Phase 3 | 深链 + 面板直达 + (可选)并排模式 | 1~2 天 |
| Phase 4 | 测试补充、文档、清理 | 0.5~1 天 |

建议先做 **Phase 1** 上线验证（性价比最高），再决定是否继续 Phase 2/3。

---

## 14. 结论

- **布局选型**：顶部一级标签（知识库 / 辅助工具箱）+ Hash 路由（A+B），不选左右分栏作为主方案（工具箱表单不适合窄栏，小屏不可用）。
- **分离维度**：视图分离（两个 section）、数据分离（scenarios.data.js vs toolbox.data.js）、代码分离（knowledge.* vs toolbox.*）、样式分离（kb-/tb- 前缀），共享外壳（header + 运行时切换 + 环境条 + api/events）。
- **落地路径**：先 Phase 1 做逻辑分离并验证，再 Phase 2 做物理拆分，风险可控、可回滚。
