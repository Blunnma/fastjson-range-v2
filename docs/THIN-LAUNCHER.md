# 运行时组合限制解除 + Windows Server 2019 部署验证 — 2.0.16

> 上版（2.0.15）遗留：矩阵 jar 内置固定 commons-io 2.6 + mysql 5.1.47，选其它组合会退回 Maven 路径，在无 Maven 的部署机上失败。
> 本版结论：**限制已彻底解除**，fastjson × commons-io × mysql 全部 40 组合均可热切换；已在 Windows Server 2019 上验证。

## 一、限制是怎么产生的

2.0.15 用「版本矩阵 jar」实现免 Maven 切换：每个 fastjson 版本一个 fat jar。但 fat jar 里 commons-io 与 mysql 也是固定版本（2.6 / 5.1.47），于是切换逻辑只能这样判断：

```java
if (!"2.6".equals(cio)) return null;      // 找不到矩阵 jar
if (!"5.1.47".equals(mysql)) return null;
```

命中不了就退回 `mvn compile spring-boot:run`，而部署机没有 Maven，切换必然失败。

## 二、解法对比

| 方案 | 体积 | 覆盖组合 | 结论 |
|---|---|---|---|
| 每组合一个 fat jar | 40 × 50 MB ≈ **2 GB** | 40 | 不可接受 |
| 三维全组合矩阵 | 40 × 50 MB ≈ **2 GB** | 40 | 不可接受 |
| **瘦身启动器** | **48 MB + 9.3 MB ≈ 57.5 MB** | **40** | **采用** |

### 2.1 瘦身启动器原理

fat jar 里只有三个依赖是可变的，其余（Spring Boot、Thymeleaf、Tomcat、业务类、知识库）全部固定。把这三个剔除，改成运行时从 classpath 拼接：

```
java -cp app-thin.jar:libs/fastjson-1.2.83.jar:libs/commons-io-2.8.0.jar:libs/mysql-connector-java-8.0.19.jar \
     org.springframework.boot.loader.PropertiesLauncher
```

切换时只改 classpath 上这三个 jar，内核不动。

### 2.2 依赖清单（9.3 MB）

| 组件 | 版本 | 体积 |
|---|---|---|
| fastjson | 1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83 | 0.41 – 0.64 MB |
| commons-io | 2.6 / 2.8.0 | 0.20 / 0.27 MB |
| mysql-connector-java | 5.1.40 / 5.1.47 / 6.0.3 / 8.0.19 | 0.95 – 2.25 MB |

5 × 2 × 4 = **40 组合**。

### 2.3 生成方式

```bash
python tools/make-thin-bundle.py target/fastjson-rangefield-2.0.16.jar out/ \
       --repo <maven-repo>
```

产物：`out/fastjson-rangefield-2.0.16-thin.jar` + `out/libs/*.jar`

### 2.4 查找优先级（RuntimeController）

1. **瘦身启动器**：`findThinJar()`（文件名含 `thin`）+ `libs/` 三个依赖齐备
2. 全组合矩阵：`runtimes/**/fastjson-<fj>__cio-<cio>__mysql-<my>.jar`
3. 单维度矩阵：`runtimes/**/fastjson-<fj>.jar`（仅默认组合）
4. Maven 编译（需 pom + mvn）

## 三、Windows Server 2019 部署验证（<LAB_HOST_2>）

### 3.1 环境

| 项 | 值 |
|---|---|
| 主机名 | <HOSTNAME> |
| 系统 | Microsoft Windows Server 2019 Standard |
| JDK | 1.8.0_191（`<JDK8_HOME>`） |
| Maven | **未安装**（正是限制会暴露的场景） |
| 部署目录 | `<LAB_DIR>` |
| 端口 | 7080 |

### 3.2 部署步骤

```
<LAB_DIR>\
├── fastjson-rangefield-2.0.16-thin.jar   48.2 MB
├── libs\                                  11 个依赖 jar
├── content\                               知识库
├── data\                                  运行时会话数据
└── start.bat
```

启动命令：

```
java -cp <LAB_DIR>\fastjson-rangefield-2.0.16-thin.jar;<LAB_DIR>\libs\fastjson-1.2.47.jar;<LAB_DIR>\libs\commons-io-2.6.jar;<LAB_DIR>\libs\mysql-connector-java-5.1.47.jar org.springframework.boot.loader.PropertiesLauncher
```

必需环境变量：

```
FASTJSON_RUNTIME_ENABLED=true
FASTJSON_RUNTIME_PROJECT_DIR=<LAB_DIR>
LAB_MODE=range
LAB_STORAGE_ROOT=<LAB_DIR>\data
SERVER_ADDRESS=0.0.0.0
SERVER_PORT=7080
```

> 首次部署时 Windows 防火墙拦住了 7080 入站，需放行：
> `New-NetFirewallRule -DisplayName 'FastJSON Lab 7080' -Direction Inbound -Protocol TCP -LocalPort 7080 -Action Allow`

### 3.3 热切换实测

| 组合 | 结果 | 耗时 |
|---|---|---|
| 1.2.83 / 2.8.0 / 8.0.19 | ✅ | 5.6 s |
| 1.2.24 / 2.8.0 / 6.0.3 | ✅ | 5.7 s |
| 1.2.80 / 2.6 / 5.1.40 | ✅ | 5.9 s |
| 1.2.68 / 2.8.0 / 5.1.47 | ✅ | 5.9 s |
| 1.2.47 / 2.6 / 5.1.47 | ✅ | 5.9 s |

每次切换后跑一遍冒烟：**78/78**。

### 3.4 依赖真的换了（确凿证据）

不看文件名，直接探测「只有新版本才有的类」：

| 探测类 | commons-io 2.6 | commons-io 2.8.0 |
|---|---|---|
| `org.apache.commons.io.output.AppendableWriter`（2.7+ 新增） | NO | **YES** |

| 探测类 | mysql 5.1.47 | mysql 8.0.19 |
|---|---|---|
| `com.mysql.cj.jdbc.Driver`（6.x/8.x 新增） | NO | **YES** |

进程命令行同步确认：

```
java -cp <LAB_DIR>\fastjson-rangefield-2.0.16-thin.jar;
     <LAB_DIR>\libs\fastjson-1.2.24.jar;
     <LAB_DIR>\libs\commons-io-2.6.jar;
     <LAB_DIR>\libs\mysql-connector-java-8.0.19.jar
     org.springframework.boot.loader.PropertiesLauncher
```

## 四、四节点回归

| 节点 | 运行时 | full-test | smoke |
|---|---|---|---|
| 本机 7080（Windows） | 1.2.47/2.6/5.1.47 | 34/34 | 78/78 |
| Ubuntu 7080（裸 JAR） | 1.2.47/2.6/5.1.47 | 34/34 | 78/78 |
| Ubuntu 7081（Docker） | 1.2.47/2.6/5.1.47 | 34/34 | 78/78 |
| **Windows VM 7080** | 1.2.47/2.6/5.1.47 | **34/34** | **78/78** |

Ubuntu 两节点同样跑通 5 个非默认组合：裸 JAR 7.2–7.4 s、Docker 4.7–5.2 s（容器全程 `Up`）。

## 五、过程中修掉的两个 bug

### 5.1 内核 jar 换名后切换失效

Dockerfile 里 `COPY fastjson-rangefield-2.0.16-thin.jar app-thin.jar`，而 `findThinJar()` 原按固定前缀 `fastjson-rangefield-*-thin.jar` 匹配，容器内直接报：

```
java.io.IOException: no thin launcher / matrix jar for fastjson 1.2.83 and pom.xml not found: /app/pom.xml
```

修复：改为「文件名含 `thin` 即命中」，多个命中时优先发行包命名。

### 5.2 容器首启版本错乱

`entrypoint.sh` 原本用 `ls libs/fastjson-*.jar | head -1` 猜默认版本，字典序会选中 `fastjson-1.2.24.jar`。修复：由 `DEFAULT_FASTJSON` / `DEFAULT_CIO` / `DEFAULT_MYSQL` 显式指定。

## 六、部署清单

### 6.1 Windows（裸机 / VM）

```
<LAB_DIR>\
├── fastjson-rangefield-2.0.16-thin.jar
├── libs\  (11 个 jar)
├── content\
└── start.bat
```

放行防火墙 7080。

### 6.2 Linux 裸 JAR

```
/home/<user>/fastjson/app2/fastjson-range-2.0.2/
├── fastjson-rangefield-2.0.16-thin.jar
├── libs\  (11 个 jar)
└── content\
```

启动脚本见 `run16.sh`：`exec java -cp "$CP" org.springframework.boot.loader.PropertiesLauncher`。

### 6.3 Docker

```dockerfile
COPY fastjson-rangefield-2.0.16-thin.jar app-thin.jar
COPY libs ./libs
ENV FASTJSON_SUPERVISED=1 FASTJSON_RUNTIME_ENABLED=true
ENTRYPOINT ["/app/entrypoint.sh"]
```

```bash
docker build -f deploy/v2/Dockerfile -t fastjson-range-v2:2.0.16 .
docker run -d --name fastjson-range-v2 -p 7081:8080 -v fastjson_range_data:/data fastjson-range-v2:2.0.16
```

容器内切换：`/api/runtime/switch` 写 `target-version.txt`（格式 `thin|fj|cio|mysql`）后退出，entrypoint 用新 classpath 重拉 —— **容器不重启、端口不断**。

## 七、注意事项

1. **首次启动的默认组合**由 `DEFAULT_FASTJSON` / `DEFAULT_CIO` / `DEFAULT_MYSQL`（容器）或启动脚本的 classpath（裸机）决定，不再是「取第一个 jar」。
2. **切换期间约 3–4 秒不可用**（`sleep 2` + JVM 启动），前端 `waitForRuntime` 每 2 秒轮询，控制台出现数次 `ERR_CONNECTION_REFUSED` 属预期。
3. **fastjson 1.2.80 的 `JSON.VERSION` 常量写的是 `1.2.76`**（上游问题），已按 jar 名校正，`/api/runtime/list` 的 `fastjsonVersionConstant` 可看原始值。
4. 瘦身包依赖 `libs/` 目录完整；缺任一目标组合的依赖 jar 时，该组合会在 `/api/runtime/list` 的 `unavailableCombos` 中出现，前端据此禁用按钮。
