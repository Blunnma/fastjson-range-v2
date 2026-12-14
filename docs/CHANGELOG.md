# Fastjson Rangefield 改动记录

## 2026-07-21 Fastjson 1.2.83 工具箱填空提示与 Burp 复测

- 第 `⑦` 工具箱标题调整为 `Fastjson 1.2.83 POC 资源构造器（参考项目流程）`，新增“选择模式 → 构造资源 → 启动挂载 → 填入主 POC → 发送本步骤”的流程提示。
- Host、Port、Entry、Class、maxFd、命令构造窗口补充“该填什么”的中文 label 与 placeholder。
- `jdk8-http` / `fd` 模式切换时自动调整默认类名：JDK8 HTTP 使用 `a`，fd 枚举使用 `Exception`，并清空旧输出避免误发。
- Burp 复测：`prepare/start/status/stop` 接口可用；`/a.class` 与 `/probe` 资源均可通过 HTTP 访问；生成 payload 可打入 `/api/jsontype-bound`，回包保持真实且干净。
- 83 复现台的 `calc` / `id` 命令改为 `Runtime.exec(String)` 直出，避免 JSONType probe class 固定写死 `/bin/bash -c` 导致 Windows 本地不弹计算器。
- `/api/jsontype-bound` 对齐参考项目，不再看到 `@type` 后分流到 `JSON.parse(body)`，统一使用 `JSON.parseObject(body, JsonTypeBoundDto.class)` 触发 typed-bind 链路。
- `ensureJsonTypeLabClassLoader()` 对齐参考项目 URL 形态：classpath 中的 jar 统一加入为 `jar:file:...!/`，目录仍保留 `file:`，用于还原 `LaunchedURLClassLoader#getResourceAsStream` 的远程资源解析条件。
- 当前 `spring-boot:run` 运行态下，83 链主要确认资源构造、挂载和触发入口回显；发布 fat-jar 运行态建议再次观察目标侧 HTTP 资源拉取。
- 回退重点文件：`src/main/resources/templates/login.html`、`docs/CHANGELOG.md`。

## 2026-07-21 Fastjson 1.2.83 POC JAR / class 构造器收敛版
- 参考本地 `<TOOL_DIR>\FastJSON83版本通杀\fastjson-1.2.83-gadget-rce` 对齐 1.2.83 JSONType gadget 复现结构。
- 第 `⑦` 工具箱收敛为：命令构造窗口、POC class/JAR 构造、HTTP 挂载启动/停止、Payload 输出；去掉 proof marker、curl 输出和工具内直接发送按钮。
- 后端 `/api/tools/jsontype-probe/prepare|start|stop|status` 支持 `jdk8-http` 短链 class 与 `fd` probe JAR 两种模式，默认按当前 JDK8 靶场使用 `jdk8-http`。
- `/api/jsontype-bound` 回包保持真实回显收敛：成功仅返回 `ok/data`，异常仅返回 `ok/error`。
- 1.2.83 标签正文同步精简：主线说明为“工具构造资源 → 填入主 POC → 页面发包看真实回显”。
- 回退重点文件：`src/main/java/com/vuln/controller/FastjsonController.java`、`src/main/java/com/vuln/controller/ToolController.java`、`src/main/java/com/vuln/util/ClassPayloadBuilder.java`、`src/main/resources/templates/login.html`、`src/main/resources/static/payloads/v183-jsontype-bound.json`、`docs/CHANGELOG.md`。

## 2026-07-21 Fastjson 1.2.83 JSONType 无害 probe 复现台

- 辅助工具箱第 `⑦ JSONType POC 生成器` 升级为复现台：新增无害 probe class/JAR 生成、本机 HTTP 托管、停止托管、proof marker 检查。
- 后端新增 `/api/tools/jsontype-probe/prepare|start|stop|status`，托管名为 `probe` 的 JAR，匹配 `jar:http:..2130706433:8000.probe!.POC` 的资源探测格式。
- proof 分成两类：`poc-temp/write/v183-jsontype-http-hit.txt` 记录 `jar:http` HTTP 命中；`poc-temp/write/v183-jsontype-proof.txt` 记录 probe class 静态初始化 marker。
- 页面状态区明确提示：HTTP 命中代表远程资源探测到达；class marker 代表 JDK8 下 probe class 初始化执行。
- 已通过 IDEA Build Project 与前端脚本 `new Function` 语法检查。
- 回退重点文件：`src/main/java/com/vuln/controller/ToolController.java`、`src/main/resources/templates/login.html`、`docs/CHANGELOG.md`。

## 2026-07-21 Fastjson 1.2.83 JSONType POC 生成器

- 辅助工具箱新增第 `⑦ JSONType POC 生成器：1.2.83 typed-bind / jar:http`。
- 生成器支持 Host、Port、资源入口名、目标类名、发送端点和 Host 写法选择，默认按参考仓库使用整数 IP：`127.0.0.1 -> 2130706433`。
- 支持一键生成 Payload、填入 `1.2.83 JSONType 类加载` 主 POC、复制 Payload / curl、发送生成 Payload；发送逻辑复用现有带 UA 的工具发包链路，可进入 Burp HTTP History。
- 将 `v183-jsontype` 默认 payload 从 dotted host 调整为 `jar:http:..2130706433:8000.probe!.POC`，避免 `typeName.replace('.', '/')` 打散 host。
- 当前 JDK8 + Fastjson 1.2.83 复现验证：`/api/jsontype-bound` 返回 `fastjsonInRange=true`、`jdk8=true`、`launchedUrlClassLoader=true`、`jdkBehavior=JDK8: remote class-load condition`。
- 回退重点文件：`src/main/resources/templates/login.html`、`src/main/resources/static/payloads/v183-jsontype-bound.json`、`docs/CHANGELOG.md`。

## 2026-07-21 Fastjson 1.2.83 JSONType 标签完善

- 完善新加的 `v183-jsontype` 标签：标题从“条件”改为“1.2.83 JSONType 类加载”，说明其对应 `@JSONType typed-bind` 远程资源探测 / JDK8 类加载复现思路。
- 参考 `dinosn/fastjson-jsontype-rce-lab` 梳理页面文案：明确 1.2.66~1.2.83、`checkAutoType` class resource probe、Spring Boot `LaunchedURLClassLoader`、`jar:http` 资源读取、JDK8 与 JDK9+ 行为差异。
- 补齐 `复现步骤 / 分步发包`：新增链路说明、正确 payload 发包、空对象条件探测、版本/JDK 边界和响应字段解读；请求步骤保留“发送本步骤”按钮，便于进入 Burp HTTP History。
- `/api/jsontype-bound` 的 `jsonTypeLabCondition` 增加 `jdk9Plus`、`referenceLab`、`expectedResourceProbe`、`jdkBehavior` 字段，方便页面和 Burp 响应包直接判断复现条件。
- 回退重点文件：`src/main/resources/templates/login.html`、`src/main/java/com/vuln/controller/FastjsonController.java`、`docs/CHANGELOG.md`。

## 2026-07-16 Fake MySQL Server ysoserial 链自动生成

- Fake MySQL Server 工具箱的反序列化链统一改为使用 `<TOOL_DIR>\\YsoGUI\\ysoserial-0.0.6-SNAPSHOT-all.jar` 生成。
- 工具箱新增/调整 ysoserial 链选择列表，默认 `CommonsCollections6`，支持 CC1~CC7、CommonsBeanutils1、Jdk7u21、Jdk8u20、URLDNS、Spring、Groovy、JRMPClient 等常见链。
- 反序列化模式统一生成 `deser_CUSTOM` user，并由后端自动生成 `custom-gadget.ser` 后以 `fake-mysql-cli -f custom-gadget.ser` 启动。
- 后端生成 ysoserial payload 时追加 JDK9+ 常用 `--add-opens` 参数，兼容高版本 JDK 的反射模块限制。
- 保留手工 base64 gadget 的后端兼容入口，但页面默认流程不再依赖手工 base64。

## 2026-07-16 Fake MySQL Server 停止卡死修复

- 修复 Fake MySQL Server stop 请求在全局锁内长时间等待的问题，改为锁外短超时停止进程。
- stop 流程改用 `destroy -> waitFor(timeout) -> destroyForcibly -> waitFor(timeout)`，避免接口长时间阻塞拖挂页面。
- start 流程新增 unmanaged 端口判断：端口已监听但不是当前工具托管进程时，不再误提示“一键启动成功”。
- 前端 Fake Server 启动、停止、端口检查请求增加超时保护，避免按钮长期停留在“启动中/停止中”。
- 已通过 IDEA Build Project 与文件错误检查。

## 2026-07-16 工具箱去冗余清理

- 工具箱总标题改为 `辅助工具箱：发包 / 编码 / 写文件 / Fake Server`。
- 去掉隐藏的独立 `JSP 写入访问验证（无害 marker）` 面板，保留 JDK8/JDK11 写文件区自身的检查/打开流程。
- MySQL 场景文案收敛到 Java Fake MySQL Server：删除旧的 `python server.py` / `MySQL_Fake_Server` 手工步骤展示，统一改为工具箱内置启动。
- 将页面中的 `发送工具 Payload` 统一为 `发送生成 Payload`，并将 JDK8 IO2.8 文案改成中文。
- 仅整理 UI 与文案，不改动已有 payload 逻辑。

## 2026-07-15 打包上线准备版

### 目标

- 面向 Windows / Ubuntu 部署做第一版打包上线准备。
- Maven 依赖统一固定到项目内 `poc-temp/maven-repo`，减少对用户目录 `.m2` 的依赖。
- 保持页面内 JDK / Fastjson / Commons-IO / MySQL Connector 环境切换能力。

### 主要改动

- `RuntimeProperties` 新增 `runtime.mavenRepo` 配置。
- `RuntimeController` 在 `/api/runtime/list` 返回实际 Maven Repo 路径。
- 运行时切换生成的 Windows / Ubuntu 重启脚本追加 `-Dmaven.repo.local=<项目内仓库>`。
- 新增 Windows / Ubuntu 打包脚本：
  - `scripts/package-windows.ps1`
  - `scripts/package-ubuntu.sh`
- 新增 Windows / Ubuntu 启动脚本：
  - `scripts/start-windows.ps1`
  - `scripts/start-ubuntu.sh`
- 新增部署说明：`docs/deploy-package.md`。
- 页面运行时状态补充显示 `repo poc-temp/maven-repo`，方便确认依赖来源。
- `.gitignore` 排除项目内 Maven 缓存和运行时日志。

### 验证记录

- IDEA Build Project：通过。
- `/api/runtime/list`：返回 `mavenRepo=<LEGACY_PROJECT_ROOT>\poc-temp\maven-repo`。
- `/api/tools/check-class` 探测 `com.mysql.jdbc.JDBC4Connection`：`codeSource` 指向项目内 `poc-temp/maven-repo/mysql/mysql-connector-java/5.1.47/mysql-connector-java-5.1.47.jar`。

### 回退提示

如需回退本次打包上线准备改动，重点回退以下文件：

```text
src/main/java/com/vuln/config/RuntimeProperties.java
src/main/java/com/vuln/controller/RuntimeController.java
src/main/resources/application.yml
src/main/resources/templates/login.html
scripts/package-windows.ps1
scripts/package-ubuntu.sh
scripts/start-windows.ps1
scripts/start-ubuntu.sh
docs/deploy-package.md
docs/CHANGELOG.md
.gitignore
```

## 2026-07-16 Fake MySQL Server 工具内置化

### 目标

- 将 Fake MySQL Server 做到辅助工具箱内部，作为第 ⑥ 个工具。
- 参考 `mysql-fake-server-master` 增加 Java CLI 模式，保留当前已验证的 Python config.json 模式。
- 面向后续 Windows / Ubuntu 打包部署，减少对外部知识库目录的运行依赖。

### 主要改动

- 内置完整 fat jar：`poc-temp/tools/mysql-fake-server-java/fake-mysql-cli-0.0.4.jar`。
- 新增内置说明：`poc-temp/tools/mysql-fake-server-java/README-local.md`。
- `/api/tools/mysql-fake-server/start` 支持 `mode=python` 与 `mode=java-cli`。
- 工具箱第 ⑥ 项新增 Fake Server 模式切换、Java CLI Gadget 选择、base64 username 生成、一键启动和端口检查。
- Java CLI 模式按参考项目规则生成 `deser_[gadget]_[cmd]` 或 `base64...` 用户名，并同步写入 MySQL JDBC payload 的 user 字段。

### 验证记录

- `node --check poc-temp/login-ui-check.js`：通过。
- `mvn -DskipTests compile`：通过。
- `java -jar poc-temp/tools/mysql-fake-server-java/fake-mysql-cli-0.0.4.jar --help`：jar 可加载执行；该 CLI 不支持 `--help`，按预期返回 JCommander 参数提示。

### 回退提示

如需回退本次 Fake MySQL Server 内置化改动，重点回退以下文件或目录：

```text
src/main/java/com/vuln/controller/ToolController.java
src/main/resources/templates/login.html
poc-temp/tools/mysql-fake-server-java/
docs/CHANGELOG.md
```
## 2026-07-16 Fake MySQL Server yso 链选择器

### 目标

- 将 Fake MySQL Server 工具中的 Python ysoserial 链从手工输入升级为预置选择器。
- 保留自定义链名入口，兼容不同 ysoserial jar 中的扩展 payload 名称。

### 主要改动

- 第 ⑥ 个工具新增 `Python ysoserial 链` 下拉框。
- 预置链包括：CommonsCollections1~7、CommonsBeanutils1、C3P0、Groovy1、Spring1、Spring2、Jdk7u21、JRMPClient、URLDNS。
- 选择 `自定义 ysoserial 链名` 时自动展开自定义输入框。
- 生成 config、写入 config.json、Toast 状态都会显示当前 yso 链名，降低误配概率。
- Java CLI 模式仍使用 `Java CLI Gadget`，不与 Python ysoserial 链混用。

### 验证记录

- `node --check poc-temp/login-ui-check.js`：通过。
- `mvn -DskipTests compile`：通过。
- 访问 `http://127.0.0.1:7070/`：页面已返回 `Python ysoserial 链`、`CommonsCollections6（默认推荐）`、`自定义 ysoserial 链名`。

### 注意

当前 `poc-temp/tools/MySQL_Fake_Server/server.py` 会调用配置中的 `ysoserialPath`。某条链是否能实际生成，取决于运行时指定的 ysoserial jar 是否包含对应 payload。
## 2026-07-16 Fake MySQL Server 单一集成版

### 目标

- 去掉第 ⑥ 工具中 Python config 与 Java CLI 并列的混用体验。
- 按 `mysql-fake-server-master` 的原始模型统一移植：Java Fake Server + user 参数规则。

### 主要改动

- 第 ⑥ 工具更名为 `Fake MySQL Server 集成版`。
- 统一使用内置 `poc-temp/tools/mysql-fake-server-java/fake-mysql-cli-0.0.4.jar`。
- 支持参考项目核心 user 规则：
  - `deser_[gadget]_[cmd]`
  - `fileread_[path]`
  - `base64` + Base64(user)
- 支持内置 gadget：`CB`、`CC31`、`CC44`、`JDK7U21`、`JDK8U20`、`URLDNS`、`CUSTOM`。
- 支持 CUSTOM gadget：页面填入 base64，后端写入 `custom-gadget.b64` 并启动时传入 `-f custom-gadget.b64`。
- 前端生成详情中补充 raw user、payload user、启动命令和参考 JDBC URL。
- 后端 `/api/tools/mysql-fake-server/start` 收敛为 `java-cli` 单一集成。
- 本版已取代上一版 `Python ysoserial 链选择器` 的混用方案，页面不再展示 Python/config 相关入口。

### 验证记录

- `node --check poc-temp/login-ui-check.js`：通过。
- `mvn -DskipTests compile`：通过。
- `POST /api/tools/mysql-fake-server/start` 使用临时端口 `33306`：返回 `success=true/open=true`，随后已停止临时进程。
- 访问 `http://127.0.0.1:7070/`：页面显示 `Fake MySQL Server 集成版`，旧的 `Python ysoserial 链` / `config.json 模式` 文案已消失。

### 回退提示

如需回退，重点回退：

```text
src/main/resources/templates/login.html
src/main/java/com/vuln/controller/ToolController.java
docs/CHANGELOG.md
```
## 2026-07-16 Fake MySQL Server 停止功能

### 目标

- 补齐第 ⑥ 工具的启动 / 检查 / 停止闭环。
- 停止操作只针对当前靶场一键启动并托管的 Fake MySQL Server 进程，避免误杀本机其他 MySQL/3306 服务。

### 主要改动

- 新增后端接口：`POST /api/tools/mysql-fake-server/stop`。
- 后端记录一键启动的 Fake Server host / port / process，并在停止时 `destroy`，必要时 `destroyForcibly`。
- 第 ⑥ 工具 `Java Fake Server 内置启动` 区新增 `停止 Fake Server` 按钮。
- 前端新增 `window.stopMysqlFakeServer()`，停止后同步更新流程状态和 Toast 提示。
- 如果端口仍监听但不是本工具托管的进程，页面会提示“端口仍在监听：可能不是本工具托管的进程”。

### 验证记录

- `node --check poc-temp/login-ui-check.js`：通过。
- `mvn -DskipTests compile`：通过。
- 运行页面 `http://127.0.0.1:7070/` 已包含 `停止 Fake Server` 按钮和 `/api/tools/mysql-fake-server/stop` 调用。
- 临时端口 `33307` 测试：启动后 `open=true`，调用 stop 后 `stopped=true`，端口不再监听。
## 2026-07-21 Fastjson 1.2.83 JSONType 同名类缓存复现优化

### 目标

- 解决 1.2.83 JSONType 链在同一 JVM/ClassLoader 中同一个远程类名通常只触发一次，二次发送从 `cannot be cast` 变为 `type not match` 时用户不易理解的问题。
- 让工具箱支持一键生成新远程类名，方便连续复现 Windows 本地 calc / whoami 等验证。

### 主要改动

- 第 ⑦ 工具箱新增 `换新类名` 与 `换新类名并构造` 操作。
- 工具箱和 1.2.83 正文复现步骤新增提示：再次触发需要换远程 className 并重新构造资源。
- `/api/tools/jsontype-probe/start` 在 HTTP 挂载已启动时，会刷新当前 class/JAR 与 payload，不再只返回旧状态。

### 验证记录

- `mvn -DskipTests compile`：通过。
- `node --check poc-temp/login-ui-check.js`：通过。

### 回退提示

如需回退本次修改，重点回退：

```text
src/main/java/com/vuln/controller/ToolController.java
src/main/resources/templates/login.html
docs/CHANGELOG.md
```
## 2026-07-21 Fastjson 1.2.83 真实 autoType OFF 环境对齐

### 目标

- 将 1.2.83 JSONType typed-bind 复现环境对齐参考靶场：`autoTypeSupport=false`，目标入口为 `JSON.parseObject(body, JsonTypeBoundDto.class)`。
- 避免老版本标签请求临时开启 autoType 后污染全局状态，影响 1.2.83 复现判断。

### 主要改动

- `pom.xml` 中 Spring Boot 启动 JVM 参数从 `-Dfastjson.parser.autoTypeSupport=true` 调整为 `false`。
- `FastjsonController` 构造时主动关闭 autoType，启动后 `/api/info.autoTypeEnabled=false`。
- `/api/parse`、`/api/jndi`、`/api/bcel`、`/api/templates` 改为请求内临时开启 autoType，请求结束后恢复进入前状态。
- `/api/raw` 与 `/api/jsontype-bound` 强制使用 autoType OFF 行为。
- 移除目标端 `JsonTypeBoundDto` 的 `@JSONType` 注解；`@JSONType` 只保留在工具生成的远程 probe class 上，更贴近参考靶场。
- 修复 `/api/info` endpoints 列表中的乱码字符串，避免 Java 编译被破坏。

### 验证记录

- `mvn -DskipTests compile`：通过。
- 重启后 `GET /api/info`：`fastjsonVersion=1.2.83`，`jdkVersion=1.8.0_191`，`autoTypeEnabled=false`。
- Burp 代理发包 UA：`Burp-MCP-Codex-83Calc-AutoTypeOff`。
- `POST /api/tools/jsontype-probe/start`：新类名 `a171913`，返回 `success=true/running=true/open=true`。
- `POST /api/jsontype-bound` 首次发送：返回 `{"ok":true,"data":"http:..2130706433:8000.a171913@..."}`，且 `poc-temp/write/v183-jsontype-http-hit.txt` 记录 `/a171913.class` 拉取。
- 同名二次发送：返回 `type not match ... -> JsonTypeBoundDto`，符合 JVM/ClassLoader 已加载同名类后的缓存现象。
- 二次发送后 `GET /api/info` 仍为 `autoTypeEnabled=false`。

### 回退提示

如需回退本次修改，重点回退：

```text
pom.xml
src/main/java/com/vuln/controller/FastjsonController.java
docs/CHANGELOG.md
```