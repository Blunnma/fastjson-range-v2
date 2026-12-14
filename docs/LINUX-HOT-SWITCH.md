# Linux 热部署版本切换 — 2.0.15

> 问题：Ubuntu 部署后无法像 Windows 那样随时切换 Fastjson 版本
> 结论：已打通，Ubuntu 裸 JAR（7080）与 Docker 容器（7081）均可热切换，容器全程不重启
> 版本：**2.0.15**

## 一、Windows 为什么能切，Linux 为什么不能

2.0.14 及之前的切换实现完全沿用 1.0.0 原型：

1. 改写 `pom.xml` 里的 `<fastjson.version>`；
2. 写 `restart.ps1` / `restart.sh`；
3. 脚本 `sleep 2` → 杀端口 → `mvn compile spring-boot:run`；
4. 当前 JVM `Thread.sleep(800)` 后 `System.exit(0)`。

Windows 侧之所以可用，是因为开发机上同时具备**源码 + pom.xml + Maven + 本地仓库**四件套。Ubuntu 部署侧四项全缺：

| 前提 | Windows 开发机 | Ubuntu 部署机（2.0.14 前） |
|---|---|---|
| 源码 `src/` | 有 | **无**（只部署了 jar） |
| `pom.xml` | 有 | **无** |
| Maven | 有 | **无**（`which mvn` 为空） |
| 本地仓库 | 有 | **无** |
| `FASTJSON_RUNTIME_ENABLED` | true | **false**（run14.sh 显式关闭） |

即：Linux 上 `restart.sh` 第一步 `mvn compile spring-boot:run` 就会失败，且 `runtime.enabled=false` 让接口直接返回 `switching is disabled`。

## 二、2.0.15 的解法：预构建版本矩阵 + 免 Maven 启动

### 2.1 版本矩阵

`runtimes/fastjson-<ver>.jar` —— 每个 Fastjson 版本一个完整可执行 fat jar（内置 commons-io 2.6 + mysql-connector 5.1.47）。切换时不再编译，直接 `java -jar` 对应矩阵 jar。

构建：`scripts/build-runtime-matrix.ps1`（Windows）/ `.sh`（Linux）

产物（各约 50 MB）：

| 版本 | 内置 fastjson |
|---|---|
| 1.2.24 | fastjson-1.2.24.jar |
| 1.2.47 | fastjson-1.2.47.jar |
| 1.2.68 | fastjson-1.2.68.jar |
| 1.2.80 | fastjson-1.2.80.jar |
| 1.2.83 | fastjson-1.2.83.jar |

### 2.2 切换逻辑改动（RuntimeController）

- `findMatrixJar()`：在 `runtimes/` 下按 `fastjson-<ver>.jar` 查找；找到即走「免 Maven」分支，跳过 pom 改写与 `mvn`；
- `buildRestartScript()`：Linux 分支改为 `kill_port()`（fuser → lsof → ss 三级回退）+ `exec java -jar <matrix jar>`；
- `resolveJavaHome()`：目标 JDK 的 `javaHome` 在本机不存在时（Linux 上配置的还是 Windows 路径）回退到当前 JVM 的 `java.home`；
- `runningMatrixVersion()`：从 `java.class.path` / CodeSource 反查启动 jar 名，据此报告当前版本（矩阵 jar 启动不改写 pom，pom 声明值已过期）；
- `currentLibraryFastjsonVersion()`：矩阵 jar 启动时以 jar 名为准，绕开 fastjson 1.2.80 的 `JSON.VERSION` 常量错误（该版本常量写的是 `1.2.76`，上游已知问题）；
- `/api/runtime/list` 新增 `switchAvailable` / `matrixVersions` / `hasPom` / `fastjsonVersionConstant` 诊断字段。

### 2.3 容器场景：entrypoint 守护

容器里 java 是 PID 1 的子进程，kill 后容器不会自动重拉，裸机那套「杀端口 + 重拉」不成立。改为：

- `deploy/v2/entrypoint.sh` 常驻循环启动 java；
- `/api/runtime/switch` 在 `FASTJSON_SUPERVISED=1` 时只写 `poc-temp/runtime-switch/target-version.txt` 并 `System.exit(0)`；
- entrypoint 读回目标版本 → 用对应矩阵 jar 重新拉起 java，**容器不重启、端口不断**；
- 目标版本无矩阵 jar 时清空请求，避免死循环；异常崩溃过快时退避并在连续 5 次后停止容器。

## 三、实测数据（Ubuntu <LAB_HOST_1>）

### 3.1 裸 JAR 节点 7080

| 目标 | 结果 | 耗时 | PID |
|---|---|---|---|
| 1.2.80 | ✅ | 8.3 s | 465440 → 465890 |
| 1.2.83 | ✅ | 8.0 s | 465890 → 465936 |
| 1.2.24 | ✅ | 7.9 s | 465936 → 465980 |
| 1.2.47 | ✅ | 8.4 s | 465980 → 466025 |

### 3.2 Docker 容器节点 7081

| 目标 | 结果 | 耗时 | PID（容器内） |
|---|---|---|---|
| 1.2.80 | ✅ | 4.9 s | 14 → 64 |
| 1.2.83 | ✅ | 4.9 s | 64 → 112 |
| 1.2.24 | ✅ | 4.6 s | 112 → 160 |
| 1.2.47 | ✅ | 4.7 s | 160 → 208 |

容器状态全程 `Up`，`docker ps` 未出现重启计数。

### 3.3 三节点回归

| 节点 | full-test | smoke |
|---|---|---|
| 本机 7080（Windows） | 34/34 | 78/78 |
| Ubuntu 7080（裸 JAR） | 34/34 | 78/78 |
| Ubuntu 7081（Docker） | 34/34 | 78/78 |

## 四、部署方式（Ubuntu）

### 4.1 裸 JAR

```
/home/<USER>/fastjson/app2/fastjson-range-2.0.2/
├── fastjson-rangefield-2.0.15.jar
└── runtimes/
    ├── fastjson-1.2.24.jar
    ├── fastjson-1.2.47.jar
    ├── fastjson-1.2.68.jar
    ├── fastjson-1.2.80.jar
    └── fastjson-1.2.83.jar
```

启动脚本关键环境变量：

```bash
export FASTJSON_RUNTIME_ENABLED=true
export FASTJSON_RUNTIME_PROJECT_DIR=/home/<USER>/fastjson/app2/fastjson-range-2.0.2
export FASTJSON_JAVA8_HOME=/usr/lib/jvm/java-8-openjdk-amd64
export FASTJSON_JAVA11_HOME=/usr/lib/jvm/java-8-openjdk-amd64
export FASTJSON_JAVA17_HOME=/usr/lib/jvm/java-8-openjdk-amd64
```

> 三个 JDK 都指向系统唯一的 JDK8；切换时 `resolveJavaHome()` 会做存在性校验，不存在则回退当前 JVM。

### 4.2 Docker

`deploy/v2/Dockerfile` 已内置矩阵与 entrypoint：

```dockerfile
COPY runtimes ./runtimes
COPY deploy/v2/entrypoint.sh ./entrypoint.sh
ENV FASTJSON_RUNTIME_ENABLED=true \
    FASTJSON_SUPERVISED=1 \
    FASTJSON_RUNTIME_PROJECT_DIR=/app
ENTRYPOINT ["/app/entrypoint.sh"]
```

构建与运行：

```bash
docker build -f deploy/v2/Dockerfile -t fastjson-range-v2:2.0.15 .
docker run -d --name fastjson-range-v2 -p 7081:8080 -v fastjson_range_data:/data fastjson-range-v2:2.0.15
```

## 五、顺手修掉的两个隐患

### 5.1 矩阵构建脚本会污染基底 jar

`build-runtime-matrix` 循环改 pom 后，`target/` 里留下的是**最后一个版本**（1.2.83）。之后若直接 `mvn package`，打出的「基底 jar」就带错版本（实际发生过：2.0.15 首版基底 jar 内是 fastjson 1.2.83）。

修复：脚本 `finally`/`trap` 中恢复 pom 后**再构建一次**基底 jar。

### 5.2 切换完成后头部徽标不刷新

`waitForRuntime` 只更新 `runtimeStatus`，`#rangeVersion` 徽标停留在旧值。对齐 1.0.0 的 `applyInfo(d)`：每次 `loadInfo()` 探活都刷新徽标、底栏、`RUNTIME` 缓存，切换完成后再 `refreshVersionStates()` 重算适用性。

实测：切到 1.2.80 后徽标显示 `Range 1.2.80`，底栏 `Fastjson 1.2.80`；切回后恢复 `Range 1.2.47`。

## 六、注意事项

1. **矩阵 jar 的依赖组合固定**：内置 commons-io 2.6 + mysql 5.1.47。选择 commons-io 2.8.0 或 mysql 6.0.3/8.0.19 时会退回 Maven 路径（Linux 无 Maven 则失败）。需要全组合请在部署机也构建对应矩阵或安装 Maven。
2. **1.2.80 版本常量**：`JSON.VERSION` 返回 `1.2.76`，属 fastjson 上游问题；`/api/range/version` 已按 jar 名校正，`/api/runtime/list` 额外暴露 `fastjsonVersionConstant` 供诊断。
3. **切换期间仍有 3–4 秒不可用**：与 Windows 一致（`sleep 2` + JVM 启动），前端 `waitForRuntime` 每 2 秒轮询，控制台会出现数次 `ERR_CONNECTION_REFUSED`，属预期。
