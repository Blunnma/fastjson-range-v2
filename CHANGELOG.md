# Changelog

本文件记录 fastjson-rangefield 的版本变更。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)。

## [2.0.17] - 2026-12-15

**国际化：全站界面中英文切换 + GitHub 项目链接**

### 新增

- 全站界面支持中英文切换：右上角 `EN / 中文` 按钮，或 URL 参数 `?lang=en|zh`，选择保存在 localStorage。
- 新增 `src/main/resources/static/i18n.js` 中英文文案表与页面翻译运行时（主页面与业务站点页面）。
- 右上角 GitHub 链接指向项目仓库：https://github.com/Blunnma/fastjson-range-v2
- 新增英文版 `README.en.md`，README 页面中英双语互链（`README.md` ⇄ `README.en.md`）。
- README 升级：新增 banner、徽章、功能列表与界面截图（主界面、版本切换、专家模式、英文界面、标签栏收起/展开、独立商城页面）。
- 新增 GitHub Actions 每日自动更新 README 日期（中英文同步，每天 00:05 Asia/Shanghai）。

### 变更

- 版本号 2.0.16 → 2.0.17；发布包名同步为 2.0.17。

### 修复

- 精简右上角中英文切换按钮样式，避免切换时顶栏挤压。
- 默认配置移除不存在的 JDK17 选项，JDK 下拉框只显示 JDK8 / JDK11。
- 全量英文知识库：30 篇知识文章与 16 份调用链数据新增英文副本（`content/knowledge-en/`），`/api/knowledge/*?lang=en` 返回英文内容，切换英文后正文不再残留中文。
- 修复英文界面顶栏换行挤压：版本切换组不换行，窄屏收缩副标题/徽章占位，标题栏保持单行。
- 统一品牌图标：页面左上角改用项目 `favicon.svg` 图标（替换闪电 emoji），商城 / 登录 / 个人中心页面同步声明 favicon。

## [2.0.16-bundled] - 2026-12-14

**内置 Java 的双平台发布包 + 四维度热切换 Docker 镜像（一条命令部署）**

### 新增

- **发布包内置 JRE**：`fastjson-range-2.0.16-win.zip` / `-linux.zip` 自带 `jdk/jdk8` 和 `jdk/jdk11`，无需安装 Java。
- **四维度热切换**：`fastjson × commons-io × mysql × JDK` 全部可切（2×5×2×4 = 80 组合）。
  - Windows：`start-windows.bat` 改为 supervisor 循环，按 target-version.txt 第 5 段选择 JDK 并重新拉起 JVM
  - Linux：`start-linux.sh` 同样改为 supervisor 循环
  - 容器：`entrypoint.sh` 读 target 第 5 段选择 `/app/jdk/jdk8` 或 `/app/jdk/jdk11`
- **Docker 一体化镜像**（多阶段构建，基于 eclipse-temurin）：内置 JRE8 + JRE11 + libs + content
  - `deploy/v2/release/docker/run.sh` 一条命令：`bash run.sh`（自动 build + run）
  - `deploy/v2/release/docker-compose.yml` 同样的 compose 形式
  - 镜像 `fastjson-range-v2:2.0.16` 实测 JDK 8 ↔ 11 热切换、容器 RestartCount=0
- `application-container.yml`：容器内 JDK 路径 `/app/jdk/jdk8`、`/app/jdk/jdk11`
- `tools/pack-release-win-jre.py`：打 Windows 内置 JRE 包

### 关键实现

- `RuntimeController.performSwitch`：supervised 的 target-version.txt 追加第 5 段 `|<jdkId>`
- `isSupervised()` 分支不再限定 `!windows`：Windows 的 bat 也可做 supervisor
- 启动器通过 `FASTJSON_JAVA8_HOME` / `FASTJSON_JAVA11_HOME` 把内置 JDK 路径喂给 `runtime.jdks`
- 精简 JRE：Slimme JRE8 222.9 → 141.8 MB（裁 JavaFX/deploy/plugin）；jlink JRE11 285 → 51.3 MB

### 实测

| 布局 | 结果 |
|---|---|
| Windows zip 全新解压（清空 JAVA_HOME/PATH）→ `jdk8` 启动 | jdk=1.8.0_191，34/34 + 79/79 |
| Windows zip → 切 jdk11 + 1.2.83 | pid 41684→42840，java=11.0.2，34/34 + 79/79 |
| Linux zip → 切 jdk11 + 1.2.83 | pid 488082→489110，34/34 + 79/79 |
| Docker zip `bash run.sh` 一条命令 | UP，pid 27→84，javaMajor=11，34/34 + 79/79 |
| Docker 四维度往返 | jdk8→jdk11→jdk8→jdk11 各 5-7s，容器 RestartCount=0 |
## [2.0.16-release] - 2026-12-14

**发布包重做：解压即用，不再需要 Maven 与源码。**

### 修复（影响上手体验）

- **启动脚本依赖 Maven**：原有 `scripts/start-windows.ps1` / `start-ubuntu.sh` 用
  `mvn spring-boot:run` 启动，而发布包不含源码，用户必然启动失败。
  新增零依赖启动器 `start-windows.bat` / `start-linux.sh`，直接 `java -cp` 启动瘦身内核。
- **发布包体积 326 MB**：旧包内含 `runtimes/`（249 MB 单维度矩阵），瘦身启动器方案下已无必要。移除后 **53 MB**。
- **启动器无环境自检**：新启动器会校验 java、jar、libs、content，缺失时给出可操作提示而不是静默失败或空知识库。
- **端口写死**：新启动器从 7080 起自动寻找空闲端口（最多 +19），并在启动时打印实际地址。
- **批处理编码**：`start-windows.bat` 强制纯 ASCII 写入，避免 cmd 按 GBK 读取 UTF-8 导致命令被截断。
- **Linux 脚本 CRLF**：统一 LF 换行，避免 `bash^M: bad interpreter`。

### 新增

- `tools/pack-release-v2.py`：一键产出 bin/source 两个包 + SHA256SUMS。
- 发布包内 `README.md`：30 秒上手、目录说明、版本与漏洞对照表、6 类常见问题排查。

### 验收

- 全新解压到空目录，双击 `start-windows.bat` → 自动选端口 7081（7080 被占）→ `/range` 200，87876 字节
- 该全新安装 full-test **34/34**、smoke **79/79**
- 发布布局下版本切换正常：1.2.47/2.6/5.1.47 → 1.2.83/2.8.0/8.0.19（pid 6716 → 30752）
- Linux 同布局实测 full-test **34/34**、smoke **79/79**
## [2.0.16] - 2026-11-28

**解除运行时组合限制（fastjson × commons-io × mysql 全 40 组合可切），并完成 Windows Server 2019 部署验证**。

### 新增
- **瘦身启动器（thin launcher）**：内核 jar（`fastjson-rangefield-<ver>-thin.jar`，剔除 fastjson/commons-io/mysql 三个可变依赖）+ `libs/` 各版本依赖，用
  `java -cp app-thin.jar;libs/fastjson-x.jar;... org.springframework.boot.loader.PropertiesLauncher` 启动。
  体积 **48 MB 内核 + 9.3 MB 依赖 ≈ 57.5 MB 覆盖全部 40 组合**（对比每组合一个 fat jar 需 ~2 GB）。
- `tools/make-thin-bundle.py`：从 fat jar 生成瘦身包（自动剔除三个依赖并复制各版本 jar）。
- `scripts/build-runtime-matrix-full.ps1`：三维全组合矩阵构建（`fastjson-<fj>__cio-<cio>__mysql-<my>.jar`），作为瘦身方案的备选。
- `/api/runtime/list` 新增 `thinLauncher` / `libsFastjson` / `libsCommonsIo` / `libsMysql` / `thinComboCount` / `unavailableCombos` 诊断字段。
- `deploy/v2/entrypoint.sh` 支持 `thin|fastjson-x.jar|commons-io-y.jar|mysql-z.jar` 规格的容器内组合切换。

### 修复
- **运行时组合限制**（2.0.15 遗留）：矩阵 jar 内置固定 commons-io 2.6 + mysql 5.1.47，选 2.8.0 / 6.0.3 / 8.0.19 会退回 Maven 路径，在无 Maven 的部署机上失败。瘦身启动器改为 classpath 拼接，任意组合均可切。
- **瘦身内核 jar 换名后失效**：`findThinJar()` 原按 `fastjson-rangefield-*-thin.jar` 固定前缀匹配，Docker 镜像里内核改名 `app-thin.jar` 后切换报 `no thin launcher / matrix jar`。改为「文件名含 thin 即命中」并优先发行包命名。
- **容器首启版本错乱**：`entrypoint.sh` 用 `ls` 字典序取第一个依赖 jar，会选中 `fastjson-1.2.24.jar`。改为由 `DEFAULT_FASTJSON`/`DEFAULT_CIO`/`DEFAULT_MYSQL` 显式指定默认组合。
- **`runningComboVersions()` 覆盖瘦身启动器**：`-cp` 启动时从 classpath 解析三个依赖 jar 名，`/api/range/version` 才能报告真实加载版本。

### 实测

**Windows Server 2019（<LAB_HOST_2>，JDK 1.8.0_191，无 Maven）**

| 组合 | 结果 | 耗时 |
|---|---|---|
| 1.2.83 / 2.8.0 / 8.0.19 | ✅ | 5.6 s |
| 1.2.24 / 2.8.0 / 6.0.3 | ✅ | 5.7 s |
| 1.2.80 / 2.6 / 5.1.40 | ✅ | 5.9 s |
| 1.2.68 / 2.8.0 / 5.1.47 | ✅ | 5.9 s |
| 1.2.47 / 2.6 / 5.1.47 | ✅ | 5.9 s |

**Ubuntu 裸 JAR（<LAB_HOST_1>:7080）**：同样 5 组合全通过，7.2–7.4 s。
**Ubuntu Docker（<LAB_HOST_1>:7081）**：同样 5 组合全通过，4.7–5.2 s，容器全程不重启。

**依赖替换的确凿证据**（类存在性探测，非文件名推断）

| 探测类 | commons-io 2.6 | commons-io 2.8.0 |
|---|---|---|
| `org.apache.commons.io.output.AppendableWriter`（2.7+ 新增） | NO | **YES** |

| 探测类 | mysql 5.1.47 | mysql 8.0.19 |
|---|---|---|
| `com.mysql.cj.jdbc.Driver`（6.x/8.x 新增） | NO | **YES** |

java 进程命令行同步确认：`-cp ...fastjson-1.2.24.jar;...commons-io-2.6.jar;...mysql-connector-java-8.0.19.jar`。

**四节点回归**：full-test 34/34、smoke 78/78（本机 7080、Ubuntu 7080、Ubuntu 7081、Windows VM 7080）。
## [2.0.15] - 2026-11-28

**Linux 热部署版本切换（Ubuntu 裸 JAR + Docker 容器均可切）**。

### 新增
- `runtimes/fastjson-<ver>.jar` **版本矩阵**（1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83）：切换时直接 `java -jar` 对应矩阵 jar，**不再依赖 Maven 与源码**。
- `deploy/v2/entrypoint.sh` **容器守护启动器**：`FASTJSON_SUPERVISED=1` 时切换只写 `target-version.txt` 并退出，守护进程用对应矩阵 jar 重新拉起 java —— 容器不重启、端口不断。
- `/api/runtime/list` 新增 `switchAvailable` / `matrixVersions` / `hasPom` / `fastjsonVersionConstant` 诊断字段；前端在无法切换时禁用按钮并提示原因。

### 修复
- **Ubuntu 无法热切换**：`restart.sh` 依赖 `mvn compile spring-boot:run`，而部署机无源码/pom/Maven，且 `FASTJSON_RUNTIME_ENABLED=false`。现改为矩阵 jar 直启，`FASTJSON_RUNTIME_ENABLED=true`。
- **Linux 端口清理**：`kill_port()` 三级回退（fuser → lsof → ss），适配无 curl 的最小化 Ubuntu。
- **目标 JDK 路径不存在**：`resolveJavaHome()` 校验 `javaHome/bin`，不存在则回退当前 JVM（Linux 上配置的仍是 Windows 路径）。
- **矩阵 jar 启动后版本判定错误**：新增 `runningMatrixVersion()`，从 `java.class.path` / CodeSource 反查启动 jar 名；矩阵 jar 不改写 pom，不能再以 pom 声明值判定。
- **fastjson 1.2.80 版本常量错误**：该版本 `JSON.VERSION` 返回 `1.2.76`（上游问题），现按 jar 名校正，另暴露 `fastjsonVersionConstant` 供诊断。
- **矩阵构建污染基底 jar**：`build-runtime-matrix.*` 循环后 `target/` 残留最后一个版本，导致后续基底 jar 带错 fastjson。脚本现于 `finally`/`trap` 恢复 pom 后重建基底 jar。
- **切换完成后头部徽标不刷新**：对齐 1.0.0 的 `applyInfo(d)`，每次探活刷新徽标与底栏，切换完成再 `refreshVersionStates()`。

### 实测（Ubuntu <LAB_HOST_1>）
| 节点 | 1.2.80 | 1.2.83 | 1.2.24 | 1.2.47 |
|---|---|---|---|---|
| 7080 裸 JAR | 8.3 s | 8.0 s | 7.9 s | 8.4 s |
| 7081 Docker | 4.9 s | 4.9 s | 4.6 s | 4.7 s |

三节点回归：full-test 34/34、smoke 78/78。
## [2.0.14] - 2026-11-27

**全量代码审计 + 软件测试修复版**。

### 修复
- **缺失请求参数返回 500**：新增 `MissingServletRequestParameterException` / `MethodArgumentTypeMismatchException` 处理，统一返回 400。
- **不支持的 HTTP 方法返回 500**：新增 `HttpRequestMethodNotSupportedException` 处理，返回 405。
- **`POST /api/poc/run` 请求体为 `null` 时 NPE 500**：增加空对象判断，返回 400。
- **验证回连接口假成功**：`/api/verify/beacon`、`/api/verify/output` 对不存在的 rid/sid 曾返回 `{"ok":true}`；现返回 404，`RunService` 相关方法改为返回布尔结果。
- 新增 `tools/full-test.mjs` 全量功能测试（34 项：知识库全量、会话隔离、并发、清理、异常路径、Beacon）。
## [2.0.13] - 2026-11-27

### 修复
- **响应区 JSON 未格式化**：`sendExpert()` 直接输出 `rec.parseResult` 原始字符串。
  - 统一改用 `formatJsonText()`（2 空格缩进），与 Payload 编辑区格式化规则一致；
  - 非 JSON 或畸形响应保持原文，避免破坏错误信息。
## [2.0.12] - 2026-11-27

**切换逻辑完全复刻 1.0.0（原样移植，不再自造）**。

### 后端
- `RuntimeController` 整体替换为 1.0.0 版本：改 pom → `restart.ps1/sh`（sleep 2 → 杀端口 → sleep 0.8 → `mvn compile spring-boot:run`）→ 当前进程 `Thread.sleep(800)` 后退出。
- 移除 2.0.5 起自行加入的预检、看门狗、版本矩阵启动等逻辑。

### 前端
- `switchRuntime()` / `waitForRuntime()` 按 1.0.0 `login.html` 原样移植：
  - `loadInfo()` → `/api/range/version`；
  - `infoMatchesRuntime()` 比较 fastjson/commons-io/mysql 三版本；
  - 首次 2.5s、之后每 2s 轮询，成功只更新状态与下拉，**不刷新页面、无遮罩**。
- 知识库内容改为页面初始化时全量预加载（等价 1.0.0 的 `SCENARIOS` 内联），`loadArticle()` 纯本地渲染，切换期间点标签零网络请求。
- 移除 2.0.11 的 `SWITCHING` 拦截逻辑。
## [2.0.11] - 2026-11-27

**切换期间知识库可正常阅读（对齐 1.0.0 的内容本地化）**。

### 新增
- `ARTICLE_CACHE`：页面加载后后台预取全部文章（并发 3），相当于 1.0.0 的 `SCENARIOS` 内联。
- `SWITCHING` 全局标志：切换期间标签/导航/搜索/滚动全部可用，`loadArticle` 命中缓存直接渲染，不发请求。
- 切换期间点击未缓存文章 → 保留当前文章 + toast 提示，不再覆盖阅读内容。

### 修复
- `loadArticle` 失败不再把 `#article` 覆盖成「加载失败」，改为 toast。
- 切换期间仅禁用发包（`sendExpert` 拦截并提示），其余功能不受影响。
## [2.0.10] - 2026-11-27

### 调整
- 切换体验完全对齐 1.0.0：**移除全屏遮罩**，仅保留右上角按钮 `switching` 与状态文字 `restarting...`；
  页面不跳转、不刷新，完成后原地恢复 `切换` 按钮与 `pid xxx` 状态。
- 清理 `switchMask / switchcard / spinner` 相关 CSS、DOM 与函数。
## [2.0.9] - 2026-11-27

**切换体验对齐 1.0.0：原地更新，不整页刷新**。

### 修复
- 2.0.8 在切换完成后执行 `location.reload()`，刷新瞬间若新进程尚未完全就绪仍可能命中空窗。
- 按 1.0.0 的实现改为**不刷新页面**：切换完成后原地调用 `loadRuntime() / loadVersion()` 并重载当前文章，
  版本下拉、适用性标签、文章提示条同步更新；服务重启期间的轮询失败只重试，不跳转。
- 保留切换遮罩（1.0.0 为状态文字），避免误以为页面卡死。
## [2.0.8] - 2026-11-27

### 修复
- **切换环境时页面出现「拒绝连接」**：`waitForRuntime()` 用 `v.fastjsonVersion`（pom 声明值）判断完成，旧进程在退出前已把 pom 改成目标版本，前端误判为切换完成并立即 `location.reload()`，正好落在旧进程已死、新进程未起的空窗。
  - 改为同时校验 `fastjsonLibraryVersion`（实际加载版本）与 **PID 变化**；
  - 切换期间显示全屏「正在切换环境」遮罩，带进度秒数，避免用户看到浏览器错误页；
  - 切换成功后 200ms 再刷新，确保新进程已在监听。
## [2.0.7] - 2026-11-27

### 修复
- **「已学/未学」按钮点击无变化**：`markLearned()` 调用了不存在的 `applyLearnBtn()`，点击后仅写入 localStorage，按钮 DOM 未更新。
  - 新增 `applyLearnBtn()`：切换 `.btn.primary` 类并同步文案；
  - 复用原型 `.btn.primary` 样式（未学白底、已学主色蓝），不再单独定义 `#learnToggleBtn.learned`。
## [2.0.6] - 2026-11-27

**环境切换可靠性修复**。

### 修复
- **点击切换后服务掉线**：`performSwitch` 先杀进程再启动，若目标版本缺少依赖（如 1.2.80 未在本地 Maven 仓库）会导致新进程起不来且无回滚。
  - 切换前预检：目标版本无预构建 jar 且 Maven 不可用时**直接拒绝切换**，服务保持在线；
  - 启动脚本增加**看门狗**：新进程 30s 内未监听端口则自动回滚到切换前的 jar；
  - Maven 切换命令增加 `-o` 离线参数，避免网络不通时长时间挂起。
- **预构建矩阵包内容错版**：`build-runtime-matrix` 未加 `clean`，增量打包复用了上一版本的 fastjson 依赖，导致 jar 名与内部版本不一致（如 `fastjson-1.2.80.jar` 内是 1.2.68）。已改为 `clean package` 并逐个校验 `BOOT-INF/lib/fastjson-*.jar`。
- 版本矩阵启动路径暂时禁用（`useJar=false`），统一走 Maven，确保可启动；待 JSP 类路径验证通过后再启用。

### 说明
- 实测 Maven 路径切换 1.2.80 → 1.2.47：**9.2 秒**，`fastjsonVersion` 与 `fastjsonLibraryVersion` 一致。
## [2.0.5] - 2026-11-27

**版本适用性标签（对齐 1.0.0 交互）**。

### 新增
- 顶部 POC 标签与左侧导航按当前运行环境标注适用性：适用版本正常显示，不适用版本**半透明**（仍可点击阅读）。
- 文章顶部新增可用性提示条：适用为绿色 `Available：...`，不适用为红色 `Preview only：...`，与 1.0.0 一致。
- 29 篇文章补充 `versions` / `jdks` 显式元数据，避免仅靠标题推断版本区间。
- 适用性判断同时考虑 fastjson 版本与 JDK 主版本（如 JDK11 写文件在 JDK8 下显示 Preview only）。
## [2.0.4] - 2026-11-27

**运行时切换性能优化版**。详见 `docs/RUNTIME-SWITCH-OPTIMIZATION.md`。

### 优化
- 切换脚本去掉固定 `sleep 2`，改为 300ms 启动 + 100ms 端口轮询，省约 1.7s。
- 前端切换轮询 2s → 300ms（首轮 2.5s → 300ms），体感减少 2–4s。
- 新增 `runtimes/fastjson-<version>.jar` 预构建矩阵，命中时直接 `java -jar`，省去 Maven 引导与编译（实测 9.13s → 6.59s）；未命中自动回退 Maven，保证版本正确性。
- JVM 启动参数增加 `-XX:TieredStopAtLevel=1 -Xverify:none`。
- pom 备份只保留最近 3 份，避免 `pom.xml.bak-*` 无限堆积。
- 新增 `scripts/build-runtime-matrix.ps1` / `.sh` 构建脚本。

### 说明
- JDK 版本无法热切换，仍需进程重启；进一步优化方案（蓝绿双实例 <300ms、类加载器隔离 <50ms）见优化文档。
## [2.0.3] - 2026-11-27

**缺陷修复版**（Ubuntu 部署回归发现）。

### 修复
- **运行时下拉框在 `runtime.enabled=false` 时显示「请选择」空白**：
  `loadRuntime()` 在 `switchEnabled=false` 时提前 `return`，跳过了 `fillSelect` 填充，导致 JDK / Fastjson / Commons-IO / MySQL 四个下拉框无选项。
  现在无论是否允许切换，都会先回填当前组合（并选中当前值），随后再禁用切换按钮与下拉框。
- 影响范围：所有以 `FASTJSON_RUNTIME_ENABLED=false` 部署的镜像/实例（Docker 镜像默认即是）。

### 验证
- Ubuntu 本地 jar：四框选项数 3 / 5 / 2 / 4，选中值 jdk8 / 1.2.47 / 2.6 / 5.1.47；
- Ubuntu Docker：同上；
- 冒烟测试 78/78。
## [2.0.2] - 2026-11-27

**代码审计整改版**。在 2.0.1 基础上完成全量代码审计与整改，详见 `docs/CODE-AUDIT-2.0.2.md`。

### 修复
- 统一 Payload 填入格式化逻辑（2 空格缩进），畸形探测 Payload 保持原样。
- 修复进度下拉被面板 `overflow:hidden` 裁剪的问题，改为 fixed 浮层。
- 修复报表页脚在脚本执行后才渲染导致数值为空的问题。
- 修复 `/api/knowledge/source` 只认 `.txt` 导致 Java 源码 404 的问题。
- **修复 Windows 打包 zip 丢失目录执行位**：新增 `tools/pack-release.py`，显式写入 Unix 权限位（目录 0755 / 文件 0644 / 脚本 0755），Linux 解压即可直接运行。
- **修复 Docker 镜像只监听 127.0.0.1**：`deploy/v2/Dockerfile` 增加 `SERVER_ADDRESS=0.0.0.0`。
- **修复 `/` 仍指向 1.0.0 旧页面**：改为 `redirect:/range`，旧模板归档。

### 新增
- `GET /api/range/health` 轻量健康检查，供容器编排与部署脚本探活。
- `RunService` 运行记录上限（500 条）与 `lastOutputs` LRU（200 条），避免长时间运行内存膨胀。
- `tools/pack-release.py` 发布打包脚本。

### 优化
- 壁纸动效改为纯视差（`transform` 合成层），移除 Canvas 光效，静置零开销。
- 精简重复的 deploy 目录与历史 pom 备份文件。
- 抽取公共前端工具函数，去掉重复的 `esc`/`copyText` 实现。

### 移除
- 移除已废弃的 `poc-temp-demo`、根目录历史测试报告与 `pom.xml.bak-*`。

## [2.0.1] - 2026-11-27

**首个 v2 纯净源码发布版**。

### 新增
- 知识库：29 篇 FastJson 漏洞文章，覆盖检测、AutoType、RCE 链、文件读写、WAF 绕过、防御。
- 调用链追踪面板：分层展示入口 → 解析 → 校验 → gadget → sink，节点含参数、版本差异、关键代码。
- 真实 Java 源码：集成 CFR 0.152，反编译 30 个关键类，可在链节点查看。
- 复现环境：可交互电商站点（商城 / 登录 / 个人中心）+ 专家模式直发 Payload。
- 语义化判定：`自动判定 / 解析成功 / 必须产生产物 / 出现异常回显` 四态；识别报错探测型 Payload。
- 学习进度：标题栏内嵌进度条，随搜索筛选实时更新，可展开查看分类完成度。
- 依赖探测：复用 1.0.0 能力，28 个常用依赖标签 + 单类检测 + 批量枚举。
- 主题：亮/暗双主题，业务站点同步换肤；壁纸支持轻微视差。
- 会话隔离：签名 Cookie `lab_sid`，独立工作区与产物清理（底栏「清理我的产物」）。

### 变更
- 版本号由 1.0.0 提升至 2.0.1，`lab.rangeVersion` 默认值同步更新。
- `deploy/v2/Dockerfile` 改为通配 jar 名，避免版本升级后构建失败。

## [0.2.0-basic-payload-complete] - 2026-07-13

1.0.0 时代的「基础 Payload 完成版」：JDK/Fastjson 版本切换、1.2.80/1.2.83 标签、Commons-IO 读写链、
JSP 无害 marker 验证、Payload 编码工具、文件状态检查接口。历史记录保留，不再维护。
