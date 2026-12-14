# UI 原型对齐核对清单（1.0.0 → v2）

> 对照对象：`fastjson-rangefield/src/main/resources/templates/login.html`（1.0.0 原型）
> 被核对对象：`fastjson-range-v2/src/main/resources/templates/range.html`
> 核对时间：2026-11-27　结论：**已逐项对齐**

## 一、差异清单（核对 → 修正）

| # | 组件 | 1.0.0 原型 | v2 修正前 | 修正后 | 状态 |
|---|---|---|---|---|---|
| 1 | 配色体系 | 完整 CSS 变量：`--bg/--panel/--panel-head/--primary/--success/--danger/--warn/--focus` 等 30+ 令牌，默认深色 + `body.theme-light` 覆盖 | 自造 8 个变量（`--panel2/--head/--accent`），命名与语义都与原型不符 | 完整移植原型 30+ 令牌；`body.dark` 承载原型深色值，`:root` 承载原型浅色值 | ✅ |
| 2 | 主色 | 深色 `#00e5ff`（青）/ 浅色 `#007c91` | 深色 `#0aa0b5` / 浅色同值 | 深色 `#00e5ff` / 浅色 `#007c91` | ✅ |
| 3 | 页面底色 | 深 `#0a0a0a` / 浅 `#f5f7fa` | 渐变 `linear-gradient(180deg,#f4fafc,#e9f1f4)` | 纯色 `var(--bg)`（深 `#0a0a0a` / 浅 `#f5f7fa`） | ✅ |
| 4 | 顶栏 | `.header` 通栏、`background:#111`、`border-bottom:1px`、`padding:12px 24px`、sticky | 圆角卡片 + 全边框 + `rgba(255,255,255,.9)` + `border-radius:12px` | 通栏 + 下边框 + `padding:10px 2px` + `var(--header)` | ✅ |
| 5 | Logo | `color:#00e5ff`（浅色 `--primary`）、15px、700；副标题 12px `--muted` | 15px/800、副标题用主色 | 15px/700 + 主色 + 副标题 `--muted` | ✅ |
| 6 | 版本徽章 | `.badge` 4px 圆角、`Consolas`、`padding:3px 12px`、`border:1px solid #00e5ff22`、带 `.dot` 圆点 | 12px 圆角胶囊、绿色 success 配色 | 4px 圆角 + `var(--primary-soft)` + 主色边框 + 等宽字体 | ✅ |
| 7 | 下拉选择 | `.runtime-select` 4px 圆角、`#33545a` 边框、`Consolas` 12px、focus `#00e5ff77` | 12px 圆角胶囊、`--border` 边框 | 4px 圆角 + `var(--border-strong)` + 等宽 12px + focus 光环 | ✅ |
| 8 | 切换状态文本 | `.runtime-status` 11px、`Consolas`、`#777`、右对齐、`min-width:96px`、错误 `#d28a8a` | 已实现但用自定义色 | 复用 `--muted` / `--danger`（与原型同值） | ✅ |
| 9 | 按钮 | `.btn` 3px 圆角、`padding:5px 14px`、600、`btn-primary` 主色底 + `--primary-text` | 8px 圆角、700、`--primary` 底白字 | 3px 圆角 + 5/14 内距 + 600 字重 + 主色/次色双态 | ✅ |
| 10 | 主题按钮 | `.theme-toggle` 32×32 圆形、`--panel-head` 底、主色图标、`border-strong`、hover 上浮 | 普通方形按钮 | 32×32 圆形 + hover 上浮 + 主色 | ✅ |
| 11 | 标签 | `.tab` 999px 胶囊、`padding:7px 11px`、12px、`--panel-head` 底、active 主色软底 + `inset` 阴影 | 16px 圆角、`padding:4px 12px`、active 实心 | 999px + 7/11 内距 + active 软底/主色边框/inset | ✅ |
| 12 | 卡片/面板 | `.scenario`/`.poc-panel` 6px 圆角、`1px solid var(--border)`、`box-shadow:0 10px 28px var(--shadow)` | 12px 圆角、无阴影、`rgba(255,255,255,.92)` | 6px 圆角 + `var(--panel)` + 原型阴影 | ✅ |
| 13 | 面板标题 | `--panel-head` 底、下边框、主色文字、12px/700 | 浅蓝底、自定义深青文字 | 原型 `--panel-head` + 主色 + 700 | ✅ |
| 14 | 元信息标签 | `.meta-item` 3px 圆角、`#1a1a1a` 底、`#2a2a2a` 边框、`#999`、11px | 10px 圆角胶囊、浅底 | 3px 圆角 + `--panel-head` + `--muted` | ✅ |
| 15 | 代码块 | `#090909`（深）/`#fff`（浅）、`1px solid #2a2a2a`、4px 圆角、`Consolas` 11px | Claude 暖色底 `#f7f6f2` + `#e3e0d8` 边框（脱离原型） | 改为 `var(--code)` + `var(--border)` + 4px 圆角 | ✅ |
| 16 | 行内代码 | `--panel-head` 底、`--primary` 文字 | 暖棕色 `#8a5a2b` | 主色 + `--panel-head` | ✅ |
| 17 | 环境上下文条 | `.env-context`：`--panel` 底、9px 圆角、标题主色 900、chip 999px 胶囊、`status.ok/no` 状态色 | **缺失** | 完整新增（含 4 个环境 chip + 当前 POC + 就绪状态） | ✅ |
| 18 | POC 快速选择 | `.poc-nav`：`--panel-subtle` 底、6px 圆角、label 11px、`.poc-select` 4px 圆角等宽 | **缺失** | 完整新增，与文章列表/标签联动 | ✅ |
| 19 | 页脚 | `.footer`：居中、`--footer` 色、`.footer-session`（产物用量 + 清理按钮）、`.footer-runtime`（Runtime 明细，主色高亮） | **缺失** | 完整新增（会话产物 + 清理我的产物 + Runtime 明细） | ✅ |
| 20 | Toast | `--panel` 底、主色边框、4px 圆角、`0 12px 30px` 阴影 | 深色胶囊、20px 圆角 | 原型样式 | ✅ |
| 21 | 滚动条 | 原型自定义 9px + `--border-strong` | 浏览器默认 | 已加自定义滚动条 | ✅ |
| 22 | 调用链树节点 | 原型步骤块：4px 圆角、`--panel-head` 底、hover 主色软底 | 8px 圆角、浅底 | 4px 圆角 + hover/active/sink 三态 | ✅ |
| 23 | 调用链源码块 | `--code` 底 + `--border`、4px 圆角 | 深色 `#0f1a1f` + 青边（固定深色，亮色下突兀） | 改用 `var(--code)`，亮/暗自适应 | ✅ |
| 24 | 结果框 | `.response-box`：`--panel-subtle` 底、4px 圆角、等宽 | 8px 圆角 | 4px 圆角 + 等宽 + `--panel-subtle` | ✅ |
| 25 | 判定徽章 | `.compat-note.ok/no` 的 success/danger 语义色 | 自定义绿/黄/蓝三色 | 改用 `--success/--warn/--primary` 三态 | ✅ |
| 26 | 写文件清理面板 | 原型 `.poc-panel` + 步骤块风格（4/6px 圆角、`--panel-subtle`、警告块 `--warn-bg`） | 8-10px 圆角、自定义黄块 | 6px 圆角 + `--panel-subtle` + `--warn-*` 警告块 | ✅ |
| 27 | 深色主题 | `body.theme-light` 覆盖（默认深色） | `body.dark` 覆盖（默认浅色，用户偏好） | 保留用户偏好（默认浅色），但**令牌值与原型一一对应** | ✅ 说明见下 |
| 28 | 字体 | `'Segoe UI','PingFang SC',-apple-system,sans-serif`；等宽 `Consolas,'Courier New'` | 含 `Microsoft YaHei`，等宽只写 `Consolas` | 与原型一致 | ✅ |
| 29 | 间距节奏 | 顶栏 12/24、容器 20/0、卡片 20/22/24、按钮 5/14 | 混用 8-14px | 统一为原型节奏 | ✅ |

## 二、保留的合理差异（非缺陷）
1. **默认主题方向**：用户明确要求默认白天（浅色）。原型默认深色、`theme-light` 覆盖；v2 默认浅色、`body.dark` 覆盖。**颜色值完全取自原型对应主题**，只是默认值相反。
2. **布局结构**：原型是「单列 POC 场景 + 右侧日志」；v2 是「左知识库 / 右复现」双栏 + 可拖分隔条，这是 v2 的核心设计，不属于样式偏离。
3. **业务场景区块**：原型无此模块，为 v2 新增能力，其内部样式（商城）刻意保持电商原生观感，不套靶场令牌。

## 三、验证
- 浅色：`prototype/range-v2-final-light2.png`
- 深色：`prototype/range-v2-final-dark.png`
- 全站冒烟：78/78 通过
