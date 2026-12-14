# FastJSON 靶场 v2 核心功能自检

> 检查时间：2026-11-26；运行实例：http://127.0.0.1:7080/range

## 一、本轮修复的两个问题
1. **白天/黑夜模式**
   - 原问题：`toggleTheme()` 只给 body 加 `dark` 类，但没有对应深色样式，视觉上无变化。
   - 修复：补齐 `.header/.tabs/.pane/.knav/.article/.chainpanel/...` 深色覆盖；主题写入 `localStorage.fj_theme`，刷新保持；按钮图标 ☀/🌙 切换。
   - 验证：深色截图 `prototype/range-v2-dark.png`，切换后主要面板/文字/代码块均生效。
2. **版本热切换**
   - 原问题：后端 `/api/runtime/*` 存在，但 v2 页面没有入口；当前进程以 `FASTJSON_RUNTIME_ENABLED=false` 启动，接口返回 disabled。
   - 修复：页面新增「版本热切换」条（JDK / Fastjson / Commons-IO / MySQL + 切换按钮 + 状态），读取 `/api/runtime/list` 自动填充；调用 `/api/runtime/switch` 后轮询 `/api/range/version`，版本一致自动刷新。
   - 实测：`1.2.47 → 1.2.24` 成功（pid 变化、`/api/range/version` 返回 1.2.24），再 `1.2.24 → 1.2.47` 成功。
   - 运行要求：需以源码工程 + Maven + 本地 maven-repo 启动（开发目录满足）。发布包纯 jar 不包含源码/pom，`start-7080.cmd` 显式 `FASTJSON_RUNTIME_ENABLED=false`，因此发布包内不提供热切换（避免启动失败）。

## 二、核心功能逐项自检
| 功能 | 状态 | 证据/说明 |
|---|---|---|
| 知识库条目覆盖 1.0.0 全部 28 条 | ✅ | `KNOWLEDGE-COVERAGE-MATRIX.md` 28/28，11 复用 + 17 新增 |
| 知识库文章加载/渲染 | ✅ | 冒烟 29 篇全部 PASS |
| 顶部标签按原顺序/原标签 | ✅ | 含 JNDI注入/BCEL RCE 等原标签，额外内容在末尾 |
| 左侧导航新手逻辑排序 | ✅ | AutoType基础→鉴别→版本→依赖→经典链→缓存→特定链→文件→高版本→WAF→防御 |
| 调用链面板 | ✅ | 分层树/源码/参数/版本说明；9 条核心链有链数据 |
| 查看真实源码/字节码 | ✅ | 已抽取 10 个类；`/api/knowledge/source` 正常 |
| 代码块语言标签/Claude 配色 | ✅ | 亮/暗均适配 |
| Payload 复制小字 | ✅ | 代码块右上「复制」 |
| 标记已学/取消已学 | ✅ | 切换并持久化 localStorage，目录勾选/统计同步 |
| 知识库搜索 | ✅ | 实时过滤 |
| 内容校验 | ✅ | `/api/knowledge/validate` → `[]` |
| 业务商城首页 | ✅ | 12 个商品、搜索/分类/购物车/详情可交互 |
| 登录/个人中心/订单 | ✅ | 真实接口，冒烟通过 |
| 业务字段定位注入 | ✅ | `?focus=prefs/orderParams` 高亮 |
| 新窗口打开（Burp 抓包） | ✅ | `↗ 新窗口` 打开当前业务页 |
| 专家模式 `/api/poc/run` | ✅ | 冒烟通过 |
| 白天/黑夜模式 | ✅ | 本轮修复 |
| 版本热切换 | ✅ | 本轮修复，实测双向切换 |
| 全站冒烟 | ✅ | 78/78 通过 |
| Payload JSON 校验 | ✅ | 9/9 有效 |
| Docker 镜像 | ⚠️ | Dockerfile/compose/构建脚本就绪；本机无 Docker，未实际构建 |

## 三、已知限制
1. 深色模式下右侧业务商城仍是浅色（业务 iframe 是独立“真实网站”，未跟随靶场主题；如需可再为站点加暗色皮肤）。
2. 部分“原项目导入型”文章（鉴别、版本探测、依赖探测、WAF、DoS、JSP 条件等）以知识条目/场景说明为主，未逐条配深度链节点；9 条核心 RCE 链已配完整链。
3. 版本热切换依赖源码工程 + Maven + 本地仓库；纯 jar 发布包不支持热切换。
4. Docker 镜像需在安装 Docker 的机器构建。
