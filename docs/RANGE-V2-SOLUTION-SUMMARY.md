# FastJSON 靶场 v2 方案总结（V2.1 · 含最新反馈）

> 基于最新 4 点反馈收敛：
> 1) 修复字符超出显示；2) 知识库代码块按 Markdown 语法高亮、Claude 风格配色（亮/暗适配）；3) 参考 GitHub 同名项目但校验内容正确/可读/完整；4) 业务面板独立真实、可用 Burp 抓包，且不干扰知识库阅读、知识库流量不计入代理。

## 一、最终信息架构
```
业务演示应用（独立 origin :8081）      ← Burp 只抓这里
        ▲ iframe / 新标签
靶场 UI（:7080，知识库 + 专家模式）     ← 不走 Burp（PAC 直连）
 ├ 左：知识库（Markdown + 调用链面板）
 └ 右：业务场景 / 专家模式（业务走 8081）
```
- 两个服务/两个 origin：
  - `range-ui` :7080：知识库、调用链、专家模式、会话/清理、版本信息；
  - `business-demo` :8081：真实业务页面（登录/个人中心/订单），故意使用 Fastjson 解析，供学习者用 Burp 抓包。
- `LAB_BUSINESS_BASE=http://127.0.0.1:8081` 配置到 range-ui，业务 iframe/链接指向该 origin。

## 二、本轮已实现的修正
1. **字符超出**：调用链树节点 `word-break:break-all; overflow-wrap:anywhere`，类名自动换行；树宽 250→280；长类名不再截断。
2. **代码块样式**：
   - Markdown 代码块输出 `<div class="codeblock"><span class="lang">java</span><pre><code>…`，带语言标签；
   - **Claude 风格配色**：亮色底 `#f7f6f2` / 文字 `#3d3d3a` / 边框 `#e3e0d8`；暗色底 `#1f1e1d` / 文字 `#e8e6e1` / 边框 `#383633`；行内 code 亮 `#f0eee8`、暗 `#2a2927`。
   - 深色由 `body.dark` 覆盖，适配当前 UI 主题切换。
3. **业务面板独立**：新增 `lab.businessBase`；业务 iframe/登录/个人中心链接指向独立 origin（本轮已启动 `:8081` 演示实例），是真实可交互页面（登录框、资料保存、订单查询）。
4. **Burp 抓包设计**：业务流量走 `:8081`，知识库/靶场 UI 走 `:7080` 直连（PAC 分流），Burp 只显示业务请求，知识库阅读不受影响。

### Burp 推荐用法
- Burp Proxy Listener `127.0.0.1:8080`；浏览器加载 **PAC**：
```js
function FindProxyForURL(url, host) {
  if (host === "127.0.0.1" && url.indexOf(":8081") >= 0) return "PROXY 127.0.0.1:8080";
  return "DIRECT"; // :7080 知识库/靶场直连，不进代理
}
```
- Burp Target Scope 仅 `http://127.0.0.1:8081`；HTTPS 场景需导入 Burp CA。
- 业务页面中所有「保存/查询/登录」请求可在 HTTP History 直接看到，配合知识库链面板学习。

## 三、知识库内容策略（参考 GitHub 同名项目）
- **参考来源**：GitHub `FastJsonParty` 同名项目的利用流程（作为底稿优先参考）。
- **校验与补全**：
  - 每条链的版本范围与依赖由本地测试矩阵核对（1.2.24/1.2.47/1.2.68/1.2.80/1.2.83）；
  - 补全 FastJsonParty 缺失的**完整调用链**（入口→Parser→checkAutoType→gadget→sink）；
  - 每个节点：类/方法/源码片段/参数/说明/版本差异/上下游；
  - 文章结构统一：概览/原理/链/触发条件/Payload 字段解释/复现/检测修复/参考；
- **可读性**：难度分级、前置知识、术语解释、代码高亮+语言标签、步骤与业务页面 Step 对应；
- **完整性检查清单**：版本标注、依赖标注、payload 可运行、链节点无断链、引用可访问、错别字/术语统一。

## 四、技术架构
- 复用 1.0.0：`RunService/WorkspaceService/SessionFilter/Beacon/RangeController`、`/api/parse`、`/api/templates`、会话清理、每版本镜像。
- v2 新增（已完成 MVP）：
  - `ContentService` + `KnowledgeController`：`/api/knowledge/list|{id}|search`，Markdown→HTML（轻量渲染 + codeblock 语言标签）；
  - `DemoAppController`：真实业务页面与 `/app/api/login|profile/save|order/query`（Fastjson 解析漏洞点）；
  - `RangePageController` `/range`：左知识/右业务+专家；
  - `LabProperties.businessBase`。
- 前端 `range.html`：知识库目录/文章、调用链面板（分层树+源码+参数）、业务 iframe、专家模式（`/api/poc/run` + 验证徽章）、可拖分栏。

## 五、深入思考：还有哪些问题（需在后续解决）
1. **内容正确性与版本漂移**：FastJsonParty 内容需逐条复测；每条链声明版本与依赖，建立版本矩阵回归测试；外部引用注明来源与日期。
2. **链源码抽取自动化**：目前 `chain.json` 手填 `code`；后续用 CFR/Procyon 按依赖 jar 版本抽取关键方法，带行号/哈希/版本，构建期校验引用，避免行号漂移与错误。
3. **链准确性验证**：为每条链生成“教学最小 payload + 无害 marker”，在对应版本镜像上跑通，作为内容准入条件。
4. **业务应用与靶场隔离**：业务 demo 是**故意脆弱**的，必须与 range 管理口隔离（不同 origin/端口/容器）；限制错误暴露、提供“重置数据”和“仅本机”绑定；后续独立成 `demo-app` 模块/镜像。
5. **Burp/代理体验**：PAC/Scope 已设计；还需考虑 HTTPS 证书、WebSocket、iframe 嵌套、浏览器缓存；给出一页“Burp 配置向导”。
6. **多租户与数据隔离**：业务 demo 状态（用户/订单）按会话隔离或提供一键重置，避免多人互相污染；两个 origin 的 cookie/session 需统一策略。
7. **版本组合**：业务 demo 用哪个 Fastjson 版本？建议与 range 镜像同版本（同一套镜像双服务），或 demo 独立指定 `FASTJSON_VERSION`。
8. **内容体量与性能**：几十篇文章 + 大量源码片段；预渲染 HTML、懒加载链面板、搜索索引，避免首屏卡顿。
9. **搜索与学习路径**：全文检索、按版本/难度/链类型筛选、学习进度、收藏、笔记。
10. **可访问性与国际化**：字号/对比度、键盘操作、移动端；中英文术语对照。
11. **内容作者工作流**：本地预览、schema lint、断链检查、CI 校验；图表（Mermaid/自有组件）版本化。
12. **安全与合规**：靶场含高危能力，仅 127.0.0.1；业务 demo 不连接真实外部服务；反编译源码仅用于教学并注明来源。
13. **命名规范**：清理历史 id（如带占位符的 `autotype-basi…`），统一 `lower-kebab`。
14. **工具（toolbox）边界**：range 只提供 `/api/parse`、`/api/poc/run`、`/api/scenarios`、`/api/range/version`；toolbox 后续通过 `RANGE_BASE_URL` 连接。

## 六、阶段与当前状态
- Phase 0：方案/目录/原型 ✅
- Phase 1（部分完成）：ContentService/KnowledgeController、调用链面板、3 篇样板、代码样式/溢出修复 ✅
- Phase 2（进行中）：业务 demo 独立 origin（:8081）✅；注入面板与业务字段联动、Burp 向导待完善
- Phase 3：全量链内容 + 源码抽取自动化 + 搜索/进度
- Phase 4：每版本镜像 + 双服务部署 + 内容 CI

## 七、验收（v2.1）
- 长类名/长代码不溢出、可换行；代码块带语言标签、亮暗自适配；
- 文章内容准确、版本/依赖标注、链节点完整无断链；
- 业务页面真实可交互（登录/资料/订单），Burp 只抓 :8081，:7080 知识库直连；
- 链面板每步可看源码/参数/说明，版本差异提示；
- 专家模式 `/api/poc/run` 可发送并显示验证徽章。

## 附录 · V2.2 修正（最新反馈）
- **业务面板不独立**：取消 :8081 独立 origin，业务页面并入 range 主面板（同源 `/app/shop`、`/app/login`、`/app/profile`），作为右侧「业务场景」区块。
- **业务站点按真实电商设计**：首页（顶栏/搜索/导航/轮播/分类/商品卡片）、会员登录、个人中心（侧边栏+账户信息+订单）；移除版本号/「漏洞点」/API 提示等测试人员向元素，教学提示只放在靶场 UI 的区块说明里。
- **Burp**：同源部署下，用 Burp Target Scope 仅加入 `http://127.0.0.1:7080/app/api/*`（业务接口），知识库/静态资源不在 scope，不影响阅读；`LAB_BUSINESS_BASE` 保留但默认空（如需外部 origin 时可再启用）。
- 论文/方案中的“双 origin”作为可选部署模式保留，默认同源单实例。
