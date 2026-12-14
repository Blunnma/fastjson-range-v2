# fastjson-rangefield 代码审计与优化建议

- 审计日期：2026-11-26
- 审计对象：`fastjson-rangefield`（Spring Boot + FastJSON 全版本练习靶场）
- 审计方式：静态走查（项目结构、构建配置、Java 源码、前端模板、脚本、Git 状态）
- 结论：功能完整、复现链丰富，但**工程规范、配置可移植性、运行隔离和可维护性**问题较多，建议按本报告 P0→P3 顺序治理。

---

## 一、项目结构速览

```
fastjson-rangefield/
├── pom.xml                 Spring Boot 2.1.6 + fastjson(可切换) + 大量"Gadget"依赖
├── src/main/java/com/vuln
│   ├── FastjsonApplication.java      启动类
│   ├── config/RuntimeProperties.java 运行时组合配置(@ConfigurationProperties)
│   ├── config/JspLandingConfig.java  内嵌 Tomcat JSP docBase
│   ├── controller/FastjsonController 漏洞复现 API（456 行）
│   ├── controller/RuntimeController  版本切换 API（243 行）
│   ├── controller/ToolController     工具集（1410 行，超大）
│   ├── controller/IndexController    首页
│   ├── model/User.java               未被使用的实体
│   └── util/ClassPayloadBuilder|C3p0PayloadBuilder  字节码/序列化构造
├── src/main/resources
│   ├── application.yml               端口/运行时/JDK 路径/Fastjson 版本矩阵
│   ├── templates/login.html          单文件 SPA（3080 行，内联 CSS/JS）
│   └── static/payloads/*.json        各版本 payload 模板
├── scripts/                start/package（windows.ps1 + ubuntu.sh）
├── poc-temp/               运行产物（173MB，含 edge-user-data 浏览器配置）
├── target/                 构建产物（被 Git 跟踪）
├── docs/    变更记录/部署/UI 说明
└── *.md, test_*.py         各类测试报告与页面回归脚本
```

---

## 二、结论摘要

| 维度 | 评价 | 说明 |
|---|---|---|
| 功能完整性 | 好 | 1.2.24/47/68/80/83 版本、多 JDK、BCEL/C3P0/MySQL/Commons-IO/Groovy/AspectJ 链齐备 |
| 正确性 | 中 | 存在开箱即错的默认配置、并发共享状态、路径依赖 CWD 等缺陷 |
| 安全与隔离 | 差（需整改） | 故意脆弱属预期，但监听全网卡、默认弱 Token 直接放行、无启动警告 |
| 配置可移植性 | 差 | 硬编码 Windows 绝对路径、JDK/yso jar 路径绑定本机 |
| 代码规范 | 中偏下 | 巨类、重复代码、注释乱码、System.out 打日志、死代码 |
| 工程化 | 差 | 无 README、无单元测试、无 CI、构建产物入库 |
| 文档 | 中 | 报告很多但缺统一入口 README，缺少"这是靶场/禁止对公网开放"声明 |

**综合评级：可用但需治理（B-）。** 作为内部练习靶场能用，但以"软件工程规范"衡量，主要缺口在**可移植性、隔离安全、可维护性、工程化**四块。

---

## 三、发现清单（按优先级）

### P0 — 运行正确性 / 开箱即错

**P0-1 默认 `runtime.projectDir` 指向不存在的旧路径**
- 证据：[application.yml](src/main/resources/application.yml#L31) `projectDir: ${FASTJSON_RUNTIME_PROJECT_DIR:<LEGACY_PROJECT_ROOT>}`，而实际工程在 `<V1_PROJECT_ROOT>`。
- 影响：[FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java#L326) 与 [RuntimeController](src/main/java/com/vuln/controller/RuntimeController.java#L196) 读取 `pom.xml` 声明的版本会失败并回退为 `unknown`，版本切换 `performSwitch` 也会因找不到 pom 抛异常。
- 建议：默认值改为相对 `.`（配合 `Paths.get("").toAbsolutePath()`），或干脆不设默认值、缺失即报错提示；README 明确必须用环境变量覆盖。

**P0-2 文件/工具类以进程 CWD 为根，与 `projectDir` 配置不一致**
- 证据：[ToolController](src/main/java/com/vuln/controller/ToolController.java#L349)、[L504](src/main/java/com/vuln/controller/ToolController.java#L504)、[L517](src/main/java/com/vuln/controller/ToolController.java#L517)、[L581](src/main/java/com/vuln/controller/ToolController.java#L581) 均用 `Paths.get("").toAbsolutePath()`；而运行时配置用 `runtimeProperties.getProjectDir()`。
- 影响：`java -jar target/xxx.jar` 从别的目录启动时，写文件/读文件/MySQL-Fake/JSP 产物会落到错误目录，甚至路径前缀校验 `startsWith(projectRoot)` 语义漂移。
- 建议：统一注入一个 `ProjectPaths` 组件，所有工具类只用它解析根目录，禁止裸 `Paths.get("")`。

**P0-3 全局 `ParserConfig` autoType 在并发请求间相互踩踏**
- 证据：[FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java#L43-L74) 通过 `ParserConfig.getGlobalInstance().setAutoTypeSupport()` 修改**全局单例**；`/api/parse`、`/api/jndi`、`/api/bcel`、`/api/templates` 在 `finally` 里恢复。
- 影响：多个请求并发时，A 请求进入 enable、B 请求的 finally 执行 disable，导致 A 解析中途 autoType 被关，行为不确定；`/api/raw` 直接 `disableAutoType()` 也会影响其他正在解析的请求。
- 建议：改用**每请求独立的 `ParserConfig`**（`new ParserConfig()` + `JSON.parseObject(body, Feature..., config)`），不要动全局实例；`hasAutoTypeMethod/hasAcceptMethod` 改为 `volatile` 或启动时一次性探测。

**P0-4 切换重启的竞态与端口占用**
- 证据：[RuntimeController](src/main/java/com/vuln/controller/RuntimeController.java#L87-L98) 起线程 + [L149-L150](src/main/java/com/vuln/controller/RuntimeController.java#L149) `Thread.sleep(800); System.exit(0)`；重启脚本 [buildRestartScript](src/main/java/com/vuln/controller/RuntimeController.java#L160-L178) 仅 `sleep 2` 后 `spring-boot:run`。
- 影响：旧进程退出与端口释放、新进程 `mvn` 编译耗时都不确定，容易出现 `Address already in use`；`System.exit` 与子进程生命周期也依赖平台行为。
- 建议：改为"先停（优雅 shutdown）→ 轮询端口释放 → 再启动"，或引入 `spring-boot-devtools`/外部 supervisor；至少把 sleep 换成端口探测 + 超时。

### P1 — 安全与隔离（靶场虽故意脆弱，但边界要收）

**P1-1 默认监听所有网卡**
- 证据：[application.yml](src/main/resources/application.yml#L1-L2) 只有 `server.port: 7070`，无 `server.address`。
- 影响：这是一个**故意含 RCE/反序列化链**的靶场，默认 `0.0.0.0` 会对同网段暴露，风险极高。
- 建议：默认 `server.address: 127.0.0.1`，需要局域网演示时再显式 `0.0.0.0` 并加认证网关。

**P1-2 切换 Token 默认弱口令 + 缺省即放行（fail-open）**
- 证据：[RuntimeController](src/main/java/com/vuln/controller/RuntimeController.java#L111-L114) `tokenOk`：`isBlank(expected) || expected.equals(token)`，expected 为空直接返回 true；默认值见 [application.yml](src/main/resources/application.yml#L35)、[RuntimeProperties.java](src/main/java/com/vuln/config/RuntimeProperties.java#L19)、[start-ubuntu.sh](scripts/start-ubuntu.sh#L8) 的 `local-dev`、[start-windows.ps1](scripts/start-windows.ps1#L26)。
- 影响：任何人都能调用 `/api/runtime/switch` 触发改 pom + 重启 + 执行 maven。
- 建议：`switchToken` 无默认值，启动时为空则**禁用切换接口**（fail-closed）；Token 用启动时随机生成并打印到本地控制台；比较用常量时间；不要把 Token 回显到日志/脚本。

**P1-3 硬编码外部工具绝对路径**
- 证据：[ToolController](src/main/java/com/vuln/controller/ToolController.java#L68) `MYSQL_FAKE_YSOSERIAL_JAR = <TOOL_DIR>\YsoGUI\ysoserial-...jar`；[application.yml](src/main/resources/application.yml#L31-L48) 的 maven/JDK 路径也是 `<LOCAL_PATH>`。
- 影响：换机器/换用户即失效；属于环境耦合与信息泄露（暴露本机目录结构）。
- 建议：全部外置为 `application.yml` 配置项 + 环境变量，并在启动时校验存在性、缺失时给出清晰提示而非运行期报错。

**P1-4 异常信息原样回显客户端**
- 证据：大量 `fail(e.getClass().getSimpleName() + ": " + e.getMessage())`，如 [ToolController](src/main/java/com/vuln/controller/ToolController.java#L119-L121)、[FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java#L139-L142)。
- 影响：栈信息/路径/依赖版本外泄。靶场可接受，但建议区分"教学细节"和"服务端真实异常"，后者只记录日志、对前端返回通用文案 + 内部错误码。

**P1-5 `poc-temp/edge-user-data` 浏览器配置在工程目录内**
- 证据：工作区 `poc-temp/runtime-switch/edge-user-data/Default/{Cookies,Login Data,History,...}`（173MB）。
- 影响：包含真实浏览器 Cookie/登录数据，误提交或打包会泄露个人凭据。
- 建议：立即加入 `.gitignore` 并从工作区清理；运行期浏览器 profile 放到系统临时目录。

### P2 — 配置与依赖规范

**P2-1 `spring.jackson.enabled: false` 不是有效属性**
- 证据：[application.yml](src/main/resources/application.yml#L7-L9)。
- 影响：误导性配置（不会真正禁用 Jackson，事实是控制器用 `@RequestBody String` 自行解析，与 Jackson 无冲突）。
- 建议：删除该段，或在需要时用 `spring.autoconfigure.exclude: JacksonAutoConfiguration` 并注释说明。

**P2-2 依赖版本为"故意脆弱"，但无隔离声明与可复现锁定**
- 证据：[pom.xml](pom.xml#L20-L35) fastjson 1.2.47、Spring Boot 2.1.6、mysql 5.1.47、shiro 1.5.2 等均为历史漏洞版本。
- 建议：在 pom 顶部加显著注释"仅用于隔离靶场，禁止用于生产"；对每个 Gadget 依赖注明"对应哪条链/受影响版本区间"；补充 `<dependencyManagement>` 或锁定说明，保证换机可复现。可考虑加 `maven-enforcer-plugin` 阻止被误发布/被 parent 覆盖。

**P2-3 `spring-boot-starter-thymeleaf` 未真正使用**
- 证据：[pom.xml](pom.xml#L44-L47) 引入 Thymeleaf，但 [login.html](src/main/resources/templates/login.html) 是纯静态 HTML（无 `th:*`）。
- 建议：改为 `spring-boot-starter-web` + 静态资源托管即可，减少依赖面；或正式启用模板引擎做参数化。

**P2-4 构建产物与 IDE 配置入库**
- 证据：`git ls-files` 显示 `target/`（11 个 class/jar）、`.idea/`（6 个文件）被跟踪；[.gitignore](.gitignore) 虽写了 `target/` 但历史提交已跟踪，无效。
- 建议：`git rm -r --cached target .idea`；补全 `.gitignore`：`target/`、`.idea/`、`*.iml`、`__pycache__/`、`*.pyc`、`poc-temp/`（保留必要样例或用 `poc-temp/examples/`）、`logs/`、`*.log`。
- 附带：仓库体积 360MB（poc-temp 173MB），建议拆分"代码仓"与"运行产物仓"。

### P3 — 代码规范与可维护性

**P3-1 `ToolController` 巨石类（1410 行）+ 单一职责缺失**
- 证据：[ToolController.java](src/main/java/com/vuln/controller/ToolController.java) 同时承担编码、类检查、JSONType 探针、MySQL Fake、TCP 探测、文件状态、JSP 管理等 10+ 职责。
- 建议：按职责拆分 `EncodeService / JsonTypeProbeService / MysqlFakeService / FileStatusService / JspService`，Controller 只做参数校验与编排。

**P3-2 重复代码**
- 证据：`declaredPomProperty / declaredFastjsonVersion / currentLibrary*Version / parseJavaMajor / currentPid / isBlank` 在 [FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java) 与 [RuntimeController](src/main/java/com/vuln/controller/RuntimeController.java) 各写一份；`RuntimeProperties` 又有一份 `parseJavaMajor`。
- 建议：抽 `VersionInfoService` 与 `PathUtils/CommonUtils` 公共组件。

**P3-3 注释乱码（编码损坏）**
- 证据：[FastjsonController.java](src/main/java/com/vuln/controller/FastjsonController.java#L23-L27) 及 L42/L54/L76/L86/L99/L108/L121/L268 等处中文注释显示为 `缂備胶鍘ч幃...` 类乱码（典型 UTF-8/GBK 双重编码）。
- 影响：注释不可读，等于没有文档，维护者无法理解方法意图。
- 建议：统一 UTF-8（`pom` 增加 `<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>`），用工具重写/重译这些注释；`.editorconfig` 固定编码与换行。

**P3-4 日志用 `System.out.println`/`printStackTrace`**
- 证据：`FastjsonController` 12 处 `System.out.println`，`printStackTrace` 2 处（[FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java#L178)、[RuntimeController](src/main/java/com/vuln/controller/RuntimeController.java#L93)）。
- 建议：统一 SLF4J `Logger`，级别区分（请求入参 DEBUG、异常 ERROR/WARN），便于和 `logging.level` 联动。

**P3-5 死代码 / 命名不一致**
- 证据：[User.java](src/main/java/com/vuln/model/User.java) 全项目无引用；[IndexController](src/main/java/com/vuln/controller/IndexController.java) 返回视图名 `login`，实际模板是整站测试 SPA；`login()` 永远返回 `success=true`（不会校验密码）。
- 建议：删除未用实体；模板重命名为 `index.html` 或路由改名；`/api/login` 要么改名 `demo-login` 并在文档标注"仅演示不鉴权"，要么加最小账号校验。

**P3-6 魔法值与常量不一致**
- 证据：[ToolController](src/main/java/com/vuln/controller/ToolController.java#L1060) `MAX_HTTP_PREVIEW_BYTES * 4` 与声明的 `MAX_HTTP_PREVIEW_BYTES` 语义不一致；大量内联端口/超时数字。
- 建议：统一常量并表示意图（如 `SEND_REQUEST_PREVIEW_LIMIT`）。

**P3-7 前端单文件 3080 行、内联 CSS/JS**
- 证据：[login.html](src/main/resources/templates/login.html) 单文件 3080 行，含全部样式与脚本。
- 建议：拆 `static/css/app.css`、`static/js/app.js`；模板只保留结构，便于缓存与维护（注意本靶场 UI 复杂，拆分需回归 `test_page_compat.py`）。

**P3-8 未使用的 import / 变量**
- 证据：[FastjsonController](src/main/java/com/vuln/controller/FastjsonController.java#L10-L21) 引入 `File` 已用、但 `JSONObject` 等部分导入可精简；[ToolController](src/main/java/com/vuln/controller/ToolController.java#L29-L43) 有若干未用导入（`CodeSource` 已用，`Comparator` 已用，其余如 `MessageDigest` 已用——建议 IDE 一键清理）。
- 建议：启用 `maven-compiler-plugin` 的 `-Xlint` 与 IDE 检查，CI 加 `checkstyle`/`spotless`。

### P4 — 工程化与文档

**P4-1 无 README**
- 现状：根目录有大量 `*_report.md`，但无统一 `README.md`；新人不知道"这是什么、怎么起、环境要求、默认账号/Token、怎么切版本"。
- 建议：新增 `README.md`：项目定位（**故意脆弱，仅隔离环境**）、快速启动（Windows/Linux）、依赖（JDK8/11/17、Maven）、端口与安全提示、目录说明、常见问题。

**P4-2 测试不是可回归的自动化测试**
- 现状：`test_page_compat.py / test_poc.py / test_page_poc.py / test_version_matrix.py` 依赖运行中的服务，无 JUnit 单测，无 CI。
- 建议：核心纯逻辑（`ClassPayloadBuilder` 生成的字节码、`C3p0PayloadBuilder`、版本比较 `versionBetween`、`resolveAllowedPath` 路径校验）补 JUnit；端到端脚本收敛到一个 `make test`/`scripts/test.ps1`；GitHub Actions/GitLab CI 跑 `mvn -q test` + 构建。

**P4-3 无容器化/一键环境**
- 现状：依赖本机 JDK/Maven 绝对路径与手工脚本；`.env` 覆盖项散落。
- 建议：提供 `Dockerfile`（基于 `eclipse-temurin:8`）+ `docker-compose.yml`，挂载 `poc-temp`，端口映射到 `127.0.0.1`；用 `.env.example` 统一下发 `FASTJSON_RUNTIME_*`。

**P4-4 配置项缺校验**
- 证据：[RuntimeProperties](src/main/java/com/vuln/config/RuntimeProperties.java) 无 `@Validated`/`@NotBlank`；`enabled`、`port`、`switchToken` 均无约束。
- 建议：加 `@Validated` + JSR-303 注解，启动即失败（fail-fast），避免半可用状态。

---

## 四、建议落地顺序（Roadmap）

1. **本周（止血）**
   - P1-1 默认 `server.address: 127.0.0.1`
   - P1-2 Token 改 fail-closed、随机生成、去默认弱口令
   - P0-1 修正 `projectDir` 默认值；P1-5 清理并忽略 `poc-temp/edge-user-data`
   - P2-4 `git rm -r --cached target .idea` + 补全 `.gitignore`
2. **下一迭代（正确性）**
   - P0-2 统一项目根路径组件；P0-3 改每请求 ParserConfig；P0-4 重启改端口探测
   - P3-1 拆分 ToolController；P3-2 抽公共组件
3. **规范治理**
   - P3-3 统一 UTF-8 + 修注释乱码；P3-4 换 SLF4J；P3-5 清死代码；P3-6 常量收敛
   - P2-1 删除无效 jackson 配置；P2-3 去掉未用 Thymeleaf
4. **工程化**
   - P4-1 README；P4-2 JUnit + CI；P4-3 Dockerfile/compose；P4-4 配置校验

---

## 五、附：审计证据速查

| 关注点 | 文件:行 |
|---|---|
| 端口/监听 | application.yml:1-2 |
| 错误的 projectDir 默认 | application.yml:31 |
| Token 默认值 | application.yml:35 / RuntimeProperties.java:19 / start-ubuntu.sh:8 / start-windows.ps1:26 |
| Token fail-open | RuntimeController.java:111-114 |
| 全局 autoType 并发 | FastjsonController.java:43-74 |
| 重启竞态 | RuntimeController.java:87-98,149-150 |
| CWD 依赖 | ToolController.java:349,504,517,581 |
| 硬编码 yso jar | ToolController.java:68 |
| 巨石类 | ToolController.java（1410 行） |
| 重复方法 | FastjsonController.java / RuntimeController.java / RuntimeProperties.java |
| 注释乱码 | FastjsonController.java:23-27 等 |
| 无效 jackson 配置 | application.yml:7-9 |
| 构建产物入库 | git ls-files target/.idea |
| 前端单文件 | login.html（3080 行） |

---

## 六、第二轮补充（完整覆盖，去重后新增项）

> 以下为第一轮未列或需加深的优化点，编号 A–K 便于跟踪。

### A. Payload 模板资源（数据层，高价值）
- **A1 4 个模板硬编码旧机器路径**：`v168-lockable-dir-create.json`、`v168-readfile-dnslog.json`、`v168-readfile-local-byte.json`、`v180-aspectj-readfile.json` 内 `file:///<LEGACY_PROJECT_ROOT>/...`（旧路径），当前机器直接复现失败。→ 模板统一用 `${PROJECT_DIR}`/相对路径变量，运行时替换。
- **A2 至少一个模板 JSON 非法/歧义**：`v168-readfile-local-byte.json` 顶部重复 `"@type"` 键，且 `"@type": "java.lang.String"{"$ref"...}` 缺逗号，严格 JSON 解析失败。→ 加"遍历 static/payloads 全部 `JSON.parse` 一次"的资源校验测试。
- **A3 模板缺适用环境元数据**：依赖 `jdk.nashorn`、JDK8 内部类，JDK11+ 不存在；文件本身无 `jdk/fastjson` 区间标注，仅页面侧做了兼容。→ 每个模板加 `meta`（minJdk/maxJdk/fastjsonRange）。

### B. 性能与资源（新增）
- **B1 `getRuntimeOptions()` 每次重建 120 组合笛卡尔积**（3 JDK×5 fastjson×2 commonsio×4 mysql），`/api/info`、`/api/runtime/list`、switch 每次重算。→ 启动时构建一次不可变清单缓存。
- **B2 每请求读盘 + 编译正则**：`Files.readAllBytes(pom.xml)`（FastjsonController:329/354、RuntimeController:199）与 `Pattern.compile`（RuntimeController:154/201）每次请求执行。→ 启动缓存 pom 文本、预编译 Pattern。
- **B3 `HttpServer` 线程池泄漏**：`Executors.newCachedThreadPool()`（ToolController:229）在 `stop` 时未 `shutdown`；`jsonTypeProbeServer` 无 `@PreDestroy`，应用关闭端口不释放。→ stop/销毁时 shutdown executor + 关闭 server。
- **B4 子进程无回收**：fake MySQL 进程（`mysqlFakeServerProcess`）无 `@PreDestroy`/ShutdownHook，应用停止后成孤儿进程。→ 注册 JVM shutdown hook 统一 kill。
- **B5 请求线程阻塞**：`Thread.sleep(800/700)` 出现在 start mysql/probe/switch（ToolController:757、RuntimeController:149）。→ 异步执行 + 状态轮询。

### C. 正确性与健壮性（新增）
- **C1 `classExists` 触发静态初始化**：`FastjsonController.java:395` 用 `Class.forName(name)`（initialize=true），会执行目标类 `<clinit>`；与 `ToolController:142` 的 `forName(name,false,loader)` 不一致。→ 统一 false-init + 显式 loader。
- **C2 正则改 pom 脆弱且非原子**：`RuntimeController.java:154-157` `replaceFirst` + `Files.write(TRUNCATE)`，格式变动即失败，崩溃可能截断 pom。→ DOM/XML 解析 + 临时文件 + `ATOMIC_MOVE` + 先备份。
- **C3 switch 无并发锁**：两个 `/api/runtime/switch` 并发 → 两线程同时改 pom/起进程。→ 加 `ReentrantLock`。
- **C4 `tokenOk` 非常量时间比较**（:113）。→ `MessageDigest.isEqual`。
- **C5 `isAutoTypeEnabled()` 异常返回 true**（FastjsonController:60）fail-open，状态误报。→ 异常返回上次已知值并告警。
- **C6 `jsonTypeProbe*` 多字段状态快照非原子**（ToolController 514-535）→ status 可能读到不一致组合。→ 收敛为一个 status 对象 + 锁。

### D. API 设计与后端规范（新增）
- **D1 无 DTO/类型安全/OpenAPI**：全用 `Map<String,Object>` 手拼。→ `ApiResponse<T>` + DTO + springdoc。
- **D2 业务错误一律 HTTP 200 + `{success:false}`**：无 `@ControllerAdvice`，每个方法 try/catch 样板。→ 统一异常处理 + 合适状态码（400/403/500）。
- **D3 参数校验散落正则**，无 Bean Validation。→ DTO + `@Valid` + 自定义约束。
- **D4 无 traceId/请求 ID**，日志无法串联。
- **D5 全 POST + 动词路径**（RPC 风格），可接受但应文档化。

### E. 安全加固（补充）
- **E1 前端内置默认 token `'local-dev'`**（login.html:1501）→ 切换接口实际无鉴权（任何人打开页面即可切版本/触发重启）。→ 无 token 即拒绝；token 由启动注入，不放前端常量。
- **E2 `/api/info` 泄露 java.home/pid/gadget 清单/classpath 概要** → 非本机请求应限制。
- **E3 `/api/tools/*`（ysoserial 生成、进程启动、写文件、JSP 编译执行、Burp 转发）全部无鉴权** → 统一 `127.0.0.1` 中间件 + token。
- **E4 JSP docBase + JspServlet 映射 = 任意 JSP 编译执行**（`JspLandingConfig.java:37-47`）：lab 特性，但应加 `lab.jsp.enabled` 开关默认关。
- **E5 `static/payloads/*.json` 公开可下载全部 exp 模板** → 非本机部署应限制。
- **E6 缺安全响应头**（X-Content-Type-Options / X-Frame-Options / 谨慎 CSP）。
- **E7 `send-request` 硬编码 Burp 127.0.0.1:8080**（ToolController:1042）→ 代理地址配置化、默认关。

### F. 前端质量（新增）
- **F1 单文件 3080 行、内联 CSS/JS、无 lint/模块化** → 拆分 + 轻量打包。
- **F2 12 处 `innerHTML` 拼 HTML**，部分用 `htmlEscape` 部分不用（1545 处 raw 插入 `s.Payload/s.meta`）→ 统一转义或组件化。
- **F3 22 个 `fetch` 无统一封装**（重复 headers/错误处理/无超时 abort）→ `api.js` 统一 request()。
- **F4 `localStorage` 明文 token**（E1）。
- **F5 默认深色主题**，与你常用浅色偏好相反；`applyTheme('light')` 已支持，可改默认 light 或跟 `prefers-color-scheme`。
- **F6 无障碍可加强**：缺 `aria-live` 结果区、`prefers-reduced-motion`。
- **F7 中英文案混杂**，未抽 i18n。

### G. 构建与可复现（新增）
- **G1 无 Maven Wrapper**（依赖本机 mvn 3.8.8）→ 加 `mvnw`。
- **G2 pom 未显式 `java.version`** → 显式 `<java.version>1.8</java.version>`。
- **G3 无 `build-info`/版本端点** → `spring-boot-maven-plugin` 加 `build-info` goal。
- **G4 故意脆弱依赖无豁免声明** → pom 注释 + `SECURITY.md` 说明"已知脆弱属预期，禁止生产"。
- **G5 `-Dfastjson.parser.autoTypeSupport=false` 只作用于 `spring-boot:run` fork**（pom:166-168），`java -jar` 不生效（幸好 fastjson 默认也是 false）→ 移入 `application.yml`/启动脚本统一，避免误导。

### H. 运维与可观测（新增）
- **H1 无 actuator/健康检查** → 加 `spring-boot-starter-actuator`，仅 `health`，绑 127.0.0.1。
- **H2 无优雅停机**：`server.shutdown` 未设 graceful；子进程/HttpServer 不随停机回收。
- **H3 日志非结构化/无滚动**：靠 `logs/*.log` 手工重定向（现有 15 个启动日志堆积）→ logback + RollingFileAppender。
- **H4 无访问日志开关** → `server.tomcat.accesslog` 可配。
- **H5 `logs/` ��理策略缺失**。

### I. 测试与 CI（加深）
- **I1 py 脚本互相 import**（`test_version_matrix` import `test_page_poc`/`test_page_compat`）非标准布局 → 整理 `tests/` + pytest + 参数化。
- **I2 服务未起直接失败**（无 fixture/skip）→ 加起停 fixture 或 `skipif`。
- **I3 纯逻辑无单测**：`ClassPayloadBuilder`（字节码 magic/常量池可离线断言）、`versionBetween`、`resolveAllowedPath`（越权路径）、`tokenOk`。
- **I4 无 CI 工作流文件**。
- **I5 无 payload 资源校验测试**（见 A2）。

### J. 仓库与文档卫生（加深）
- **J1 根目录散落** 14+ 报告 md、`resume-note.txt`、py 脚本、stray `poc-temp/BcelEncoder.java/.class` → 归位 `docs/`、`tests/`、`tools/`。
- **J2 `.agents/` 空目录、`.idea` 入库、`__pycache__` 未忽略**。
- **J3 缺 `.editorconfig`、`.gitattributes`(LF/编码)、`LICENSE`、`CONTRIBUTING`、`SECURITY.md`**。
- **J4 无统一 README**（P4-1）。
- **J5 报告重复/时间戳混乱**（20+ 份 `fastjson_*.md`）→ 建 `docs/reports/` 归档 + index。

### K. 架构（可选）
- **K1 单模块巨石** → 可拆 `lab-api / lab-tools / core` 或至少分层。
- **K2 "故意脆弱"缺显式开关**：autoType、JSP 执行、进程启动应集中到 `lab.features.*`，默认最小集，便于安全部署/演示切换。
- **K3 版本矩阵交叉 120 组写在 yml 易漏配** → 单一 `runtimes.yaml` + 启动校验。

### 汇总：新增项优先级
- **高**：A1（模板旧路径）、E1（前端默认 token）、C1（静态初始化）、C2/C3（pom 改坏/并发）、B4（子进程孤儿）、G5（autoType 参数误导）
- **中**：A2（非法 JSON）、B1/B2（反复计算读盘）、D1/D2/D3（API 规范）、F2（innerHTML 转义）、H1/H2
- **低/可选**：F5/F6/F7、K1/K2/K3、J3、G3

---

## 七、整改执行记录（2026-11-26）

### 7.1 已完成（代码/配置已改，编译+启动+测试验证通过）

| 审计项 | 整改动作 | 关键文件 |
|---|---|---|
| 仅本机运行 | `server.address: 127.0.0.1` | application.yml |
| P0-1 projectDir 错误 | 默认改为 `.`（CWD），并在 `/api/info` 暴露真实 projectDir | application.yml、FastjsonController |
| P0-2 CWD 依赖 | 新增 `LabPaths` 统一项目根，ToolController/JspLandingConfig/FastjsonController 全部改用它 | config/LabPaths.java 等 |
| P0-3 autoType 并发踩踏 | 全局 ParserConfig 操作统一用 `ReentrantLock` 串行化，enable→parse→restore 原子化 | FastjsonController |
| P0-4 重启竞态 | 用 `AtomicBoolean` 阻止并发切换；pom 改**原子写**（临时文件+ATOMIC_MOVE）+ 备份 `pom.xml.bak-*` | RuntimeController |
| P1-2 Token fail-open | `tokenOk` 改为 fail-closed + `MessageDigest.isEqual` 常量时间；未配置口令时切换接口直接禁用 | RuntimeController、RuntimeProperties |
| P1-3 硬编码外部路径 | ysoserial jar / Burp 代理改为配置项（`runtime.ysoserialJar`、`runtime.burpProxy`） | ToolController、application.yml |
| P1-4 异常回显 | 新增 `GlobalExceptionHandler`，通用异常只回类型不泄栈 | config/GlobalExceptionHandler.java |
| P1-5 edge-user-data | 已删除该浏览器 profile 目录；.gitignore 忽略整个 poc-temp | 仓库 |
| P2-1 无效 jackson 配置 | 删除 `spring.jackson.enabled` | application.yml |
| P2-2 依赖脆弱声明 | 新增 SECURITY.md 明示“故意脆弱、禁止生产” | SECURITY.md |
| P2-4/构建产物入库 | `git rm -r --cached target .idea`，重写 .gitignore | .gitignore |
| P3-3 注释乱码 | FastjsonController 整体重写，中文注释恢复为正常 UTF-8 | FastjsonController |
| P3-4 System.out/printStackTrace | 改为 SLF4J Logger | FastjsonController、RuntimeController、ToolController |
| P3-5 死代码/命名 | `/api/login` 不再引用无用密码变量（保留演示语义）；User 保留为示例 | FastjsonController |
| P3-6 魔法值 | `MAX_HTTP_PREVIEW_BYTES*4` → `SEND_REQUEST_PREVIEW_BYTES(16KB)` | ToolController |
| B1/B2 反复计算读盘 | `classExists` 改 `Class.forName(...,false,loader)` 不触发静态初始化；去重后统一 `probeClassLoader` | FastjsonController |
| B3/B4 资源泄漏 | `@PreDestroy` 回收 JSONType HttpServer、线程池、fake MySQL 子进程；stop 时 shutdown executor | ToolController |
| A1/A2 payload 模板 | 4 个模板去掉机器绝对路径，改用 `${PROJECT_DIR}`；修复重复 `@type` 与非法 JSON | static/payloads/*.json |
| A 前端替换 | 新增 `applyProjectDir()`，加载 payload 时把 `${PROJECT_DIR}` 换成真实路径；`/api/info` 提供 projectDir | login.html、FastjsonController |
| E1 前端默认 token | 删除 `'local-dev'` 回退；新增“切换口令”输入框，空口令不发起切换 | login.html |
| F5 默认主题 | 默认改为浅色（light），尊重用户偏好 | login.html |
| G2/G5 构建 | pom 显式 `java.version=1.8`、`sourceEncoding=UTF-8`；移除误导的 `jvmArguments` autoType | pom.xml |
| H2 优雅停机 | `server.shutdown: graceful` + `spring.lifecycle.timeout-per-shutdown-phase` | application.yml |
| I 测试 | 新增 JUnit 单测：`ClassPayloadBuilderTest`(3)、`LabPathsTest`(3) | src/test/java |
| J 工程卫生 | 新增 .editorconfig/.gitattributes/.env.example/README.md/SECURITY.md；删除 stray `poc-temp/BcelEncoder.class`、`__pycache__` | 仓库根 |

### 7.2 验证结果

- `mvn compile`：BUILD SUCCESS
- `mvn test`：**Tests run: 6, Failures: 0, Errors: 0, Skipped: 0**（ClassPayloadBuilderTest 3 + LabPathsTest 3）
- `mvn package`：生成 `target/fastjson-rangefield-1.0.0.jar`（约 52MB）
- `java -jar` 启动：`/api/info` 返回 pid、`projectDir=<PROJECT_ROOT>`、`fastjsonVersion=1.2.47`、`autoTypeEnabled=false`
- 监听检查：`Get-NetTCPConnection -LocalPort 7070` 仅 `127.0.0.1:7070`（未监听 0.0.0.0）
- 功能回归：
  - `POST /api/parse {"@type":"java.util.HashMap","a":1}` → parsedType=java.util.HashMap（autoType 生效），随后 `/api/info` 的 autoTypeEnabled 恢复 false（未污染全局）
  - `POST /api/raw`、`/api/templates`、`/api/tools/encode-command`、`/api/tools/check-class` 均正常
  - `POST /api/runtime/switch` 错误口令 → `{"success":false,"message":"invalid switch token"}`（未重启）
  - payload 模板替换 `${PROJECT_DIR}` 后为合法 JSON
- 浏览器调试：使用 **Chrome**（`<CHROME_EXE>`，headless 无头截图 `poc-temp/ui-snapshot/home-chrome-final.png`），未使用 Edge；页面浅色主题、中文正常、右上角出现“切换口令”输入框。

### 7.3 尚未执行（建议后续迭代，不影响当前运行）

- **F1** login.html 拆分（单文件约 3100 行）：工作量大，建议单独排期，需配合 `test_page_compat.py` 回归。
- **D1/D3** 全量改 DTO + Bean Validation + OpenAPI(springdoc)：会改动所有控制器返回结构，需同步改前端，风险较高，暂缓。
- **H1** 引入 actuator/health；**H3** logback 滚动文件日志；**G1** Maven Wrapper（mvnw）；**P4-3** Dockerfile/compose。
- **J5** 历史 20+ 份报告归档到 `docs/reports/`（本次仅新增本报告）。
- **poc-temp** 历史大文件（maven-repo/tools）未删除，仅加入 .gitignore；如需减小体积可另行清理。
