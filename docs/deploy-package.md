# Fastjson Rangefield 打包部署说明

## 打包上线方向

当前项目的运行时切换会动态改 `pom.xml` 并重启 Maven 进程，所以第一版上线形态按“可迁移源码包 + 项目内 Maven 仓库”处理，而不是只丢一个 fat jar。这样在 Windows / Ubuntu 上都能继续通过页面切换 JDK、Fastjson、Commons-IO、MySQL Connector 版本。

依赖统一放在项目目录内：

```text
poc-temp/maven-repo
```

运行时切换和打包命令都会追加：

```bash
-Dmaven.repo.local=<项目目录>/poc-temp/maven-repo
```

这样依赖来源固定在项目内，不再依赖用户目录下的 `.m2`。

## 需要随包携带的内容

上线包至少包含：

```text
pom.xml
src/
scripts/
docs/
poc-temp/maven-repo/   # 离线或半离线部署时携带
```

不建议把 `target/`、`logs/`、运行时重启脚本日志放入 Git；这些已经在 `.gitignore` 中排除。

## 环境变量

| 变量 | 说明 | Windows 示例 | Ubuntu 示例 |
| --- | --- | --- | --- |
| `FASTJSON_RUNTIME_PROJECT_DIR` | 项目目录 | `<LEGACY_PROJECT_ROOT>` | `/opt/fastjson-rangefield` |
| `FASTJSON_RUNTIME_MAVEN` | Maven 命令或绝对路径 | `<MAVEN_HOME>/bin/mvn.cmd` | `/opt/apache-maven/bin/mvn` |
| `FASTJSON_RUNTIME_MAVEN_REPO` | 项目内 Maven 仓库 | `poc-temp/maven-repo` | `/opt/fastjson-rangefield/poc-temp/maven-repo` |
| `FASTJSON_RUNTIME_TOKEN` | 页面切换 token | `local-dev` | `local-dev` |
| `FASTJSON_JAVA8_HOME` | JDK8 路径 | `<JDK8_HOME>` | `/opt/jdks/jdk8` |
| `FASTJSON_JAVA11_HOME` | JDK11 路径 | `<JDK11_HOME>` | `/opt/jdks/jdk11` |
| `FASTJSON_JAVA17_HOME` | JDK17 路径 | `<JDK17_HOME>` | `/opt/jdks/jdk17` |
| `SERVER_PORT` | Web 端口 | `7070` | `7070` |

## Windows 打包

普通打包：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1
```

预拉取依赖并打包：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1 -GoOffline
```

生成可迁移 zip：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\package-windows.ps1 -GoOffline -CreateDist -IncludeMavenRepo
```

输出位置：

```text
target/dist/fastjson-rangefield-windows.zip
```

## Windows 启动

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-windows.ps1
```

指定端口 / JDK / Maven：

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start-windows.ps1 `
  -Port 7070 `
  -JavaHome <JDK8_HOME> `
  -Maven <MAVEN_HOME>/bin/mvn.cmd
```

## Ubuntu 打包

普通打包：

```bash
chmod +x scripts/*.sh
./scripts/package-ubuntu.sh
```

预拉取依赖并打包：

```bash
GO_OFFLINE=1 ./scripts/package-ubuntu.sh
```

生成可迁移 tar.gz：

```bash
GO_OFFLINE=1 CREATE_DIST=1 INCLUDE_MAVEN_REPO=1 ./scripts/package-ubuntu.sh
```

输出位置：

```text
target/dist/fastjson-rangefield-ubuntu.tar.gz
```

## Ubuntu 启动

```bash
chmod +x scripts/*.sh
./scripts/start-ubuntu.sh
```

推荐服务器启动前设置：

```bash
export FASTJSON_RUNTIME_PROJECT_DIR=/opt/fastjson-rangefield
export FASTJSON_RUNTIME_MAVEN=/opt/apache-maven/bin/mvn
export FASTJSON_RUNTIME_MAVEN_REPO=/opt/fastjson-rangefield/poc-temp/maven-repo
export FASTJSON_JAVA8_HOME=/opt/jdks/jdk8
export FASTJSON_JAVA11_HOME=/opt/jdks/jdk11
export FASTJSON_JAVA17_HOME=/opt/jdks/jdk17
export FASTJSON_RUNTIME_TOKEN=local-dev
export SERVER_PORT=7070
./scripts/start-ubuntu.sh
```

## 验证依赖来源

启动后访问：

```bash
curl http://localhost:7070/api/runtime/list
```

确认返回里有：

```json
"mavenRepo":"<项目目录>/poc-temp/maven-repo"
```

再用依赖探测验证 jar 来源：

```bash
curl -s -X POST http://localhost:7070/api/tools/check-class \
  -H 'Content-Type: application/json' \
  --data-binary '{"className":"com.mysql.jdbc.JDBC4Connection"}'
```

预期 `codeSource` 指向：

```text
<项目目录>/poc-temp/maven-repo/mysql/mysql-connector-java/5.1.47/mysql-connector-java-5.1.47.jar
```

## 离线部署流程

1. 在有网络的机器上执行 `GoOffline` / `GO_OFFLINE=1`。
2. 生成带 `poc-temp/maven-repo` 的 zip 或 tar.gz。
3. 上传到目标 Windows / Ubuntu。
4. 解压后配置 JDK / Maven / token / port 环境变量。
5. 通过 `scripts/start-windows.ps1` 或 `scripts/start-ubuntu.sh` 启动。
6. 页面切换版本后，再用依赖探测确认 `codeSource` 仍指向项目内仓库。
