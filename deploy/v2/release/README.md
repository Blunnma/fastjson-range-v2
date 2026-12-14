# FastJSON 靶场 2.0.16

一个用于学习 FastJSON 反序列化漏洞的本地靶场：知识库 + 可切换版本的复现环境。
**开箱即用：内置 Java 运行时，无需安装 Java，无需 Maven，无需源码。**

> ⚠️ **本程序故意包含反序列化、远程类加载、文件写入等危险能力，仅限本机隔离环境使用。**
> 不要部署到公网或生产网络。默认监听 `0.0.0.0:7080`，如需限制访问请改 `application.yml`。

---

## 一、30 秒上手

### Windows

双击 **`start-windows.bat`**。

窗口里出现 `[URL] http://127.0.0.1:7080/range` 后，浏览器打开这个地址。

停止：在该窗口按 `Ctrl+C`，或直接关掉窗口。

### Linux

```bash
chmod +x start-linux.sh
./start-linux.sh
```

### 为什么不用装 Java

发布包自带两个精简运行时：

```
jdk/jdk8/    (JRE 8，约 140 MB)
jdk/jdk11/   (JRE 11，约 50 MB)
```

启动器优先使用**内置**的 JDK，不依赖系统的 `java`。
两套都带，是因为靶场支持在页面上直接切换 JDK 版本（8 ↔ 11）。

如果一定要用系统 Java，设置 `FASTJSON_JAVA_HOME` 即可覆盖。

### 启动脚本会自动做这些事

| 行为 | 说明 |
|---|---|
| 找 Java | 内置 `jdk/jdk8` → 内置 `jdk/jdk11` → `FASTJSON_JAVA_HOME` → `JAVA_HOME` → `PATH` |
| 选端口 | 从 7080 起，被占用就自动试 7081…7099 |
| 校验文件 | 缺 jar / libs / content 会直接提示，不会静默失败 |
| 设环境变量 | 工作目录、存储目录、运行模式全部按当前解压位置设置 |
| 守护重启 | 页面切换版本时，自动用对应的 JDK 和 classpath 重新拉起 JVM |

所以解压到任何路径都能直接跑，不用改配置。

---

## 二、跑起来之后

打开 <http://127.0.0.1:7080/range>（端口被占时看窗口里打印的 `[Port]`）。

左右两栏：

- **左栏**：漏洞知识库，按主题分类，含原理、检测特征、修复建议、Payload
- **右栏**：复现练习
  - **业务场景** —— 真实商城页面，用于练习业务字段注入
  - **专家模式** —— 直接发 Payload 到指定端点，看解析结果

### 切换版本

顶部工具栏可实时切换**四个维度**：

| 维度 | 可选版本 |
|---|---|
| Fastjson | 1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83 |
| Commons-IO | 2.6 / 2.8.0 |
| MySQL Connector | 5.1.40 / 5.1.47 / 6.0.3 / 8.0.19 |
| JDK | JDK8 / JDK11 |

选好后点「切换」，等 5-10 秒，页面顶部徽章变成新版本即生效。
**2 × 5 × 2 × 4 = 80 种组合**，全部离线可用。

切 JDK 是真实换运行时：切换后 `/api/info` 的 `jdkVersion` 会从 1.8.0_512 变成 11.0.x。

### 版本与漏洞的对应关系（学习路线建议）

| Fastjson | 特点 | 建议先看 |
|---|---|---|
| 1.2.24 | AutoType 默认开启，无黑名单 | `JdbcRowSetImpl` JNDI、`TemplatesImpl` |
| 1.2.47 | 引入黑名单 | 黑名单绕过、`Class` 缓存绕过 |
| 1.2.68 | 黑名单扩充 | `AutoCloseable` 探测、期望类绕过 |
| 1.2.80 | 继续扩充 | `Throwable` 绕过、commons-io 写文件 |
| 1.2.83 | 加固 | `@JSONType` typed-bind 路径 |

---

## 三、目录说明

```
fastjson-range-2.0.16/
├── start-windows.bat                     Windows 启动器（双击）
├── start-linux.sh                        Linux/macOS 启动器
├── fastjson-rangefield-2.0.16-thin.jar   程序内核
├── libs/                                 可切换的依赖 jar（11 个）
├── jdk/jdk8/                             内置 JRE 8
├── jdk/jdk11/                            内置 JRE 11
├── content/                              知识库内容
├── data/                                 运行时数据（自动生成，可删）
├── application.yml                       可选：自定义配置
├── README.md
├── CHANGELOG.md
└── SECURITY.md
```

---

## 四、Docker 部署（一条命令）

```bash
docker build -f deploy/v2/release/Dockerfile -t fastjson-range-v2:2.0.16 .
docker run -d --name fastjson-lab -p 7080:8080 \
  -v fastjson_lab_data:/data --restart unless-stopped \
  fastjson-range-v2:2.0.16
```

打开 `http://<host>:7080/range`。

镜像内置 JDK8 + JDK11 两个运行时，同样支持四维度热切换、容器不重启、端口不断。

常用命令：

```bash
docker logs -f fastjson-lab          # 看日志
docker stop fastjson-lab             # 停
docker rm -f fastjson-lab            # 删
```

---

## 五、常见问题

### 双击 bat 一闪而过

在命令行里手动运行，就能看到具体错误：

```cmd
cd /d 解压目录
start-windows.bat
```

最常见原因是解压不完整（缺 `jdk\` 或 `libs\`）。

### 提示 [ERROR] java.exe not found

包里的 `jdk\jdk8\bin\java.exe` 没了。重新完整解压一次；或设 `FASTJSON_JAVA_HOME` 指向本机 JDK。

### 端口被占用

脚本会自动往后找空闲端口 —— 注意看窗口里打印的 `[Port]`。也可指定：

```cmd
set FASTJSON_PORT=7090
start-windows.bat
```

### 浏览器打不开 / 页面空白

1. 确认窗口里打印了 `[URL]`
2. 地址要带 `/range`
3. 检查安全软件是否拦了本地端口

### 切换版本后一直转圈

切换会重启 JVM，约 5-10 秒。超过 30 秒看窗口日志；也可以重启程序（切换状态会保留）。

### 想改端口 / 只允许本机访问

在程序目录放 `application.yml`：

```yaml
server:
  port: 7080
  address: 127.0.0.1
```

---

## 六、卸载

直接删除整个目录。程序不写注册表，不在系统目录留任何文件。

---

## 七、安全声明

本靶场用于**授权的安全学习和研究**：仅在本机或隔离网络运行。
程序的危险能力（JNDI 远程类加载、文件写入、命令执行）是教学复现的设计特性。

详见 `SECURITY.md`。
