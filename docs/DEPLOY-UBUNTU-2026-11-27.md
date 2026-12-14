# Ubuntu 部署测试报告 — fastjson-rangefield 2.0.2

> 测试时间：2026-11-27 03:00–03:20（UTC+8）
> 目标主机：`<LAB_HOST_1>`（Ubuntu 20.04 LTS / 5.4.0-21-generic / x86_64）
> 账号：`<USER>`（sudo 可用）
> 测试范围：**本地 jar 部署** + **Docker 镜像部署**

## 一、环境基线

| 项 | 值 |
|---|---|
| OS | Ubuntu 20.04 LTS (Focal Fossa) |
| 内核 | 5.4.0-21-generic |
| 内存 | 3.9 GB（可用 2.5 GB） |
| 磁盘 | 39 GB，已用 7.7 GB |
| Docker | 26.1.3（overlay2），默认需 sudo |
| Java | 测试前未安装 → 安装 `openjdk-8-jre-headless 8u452` |
| Maven | 未安装（部署使用预构建 jar，无需 Maven） |
| 网络 | 直连 Docker Hub 超时；经代理 `<LAB_GATEWAY>:65532` 可正常拉取 |

## 二、本地 jar 部署

### 2.1 步骤

```bash
# 1. 安装 JRE 8
sudo apt-get update -qq
sudo apt-get install -y openjdk-8-jre-headless

# 2. 解压发布包
cd ~/fastjson && mkdir -p app2 && unzip -q fastjson-range-2.0.2-bin.zip -d app2

# 3. 启动
cd app2/fastjson-range-2.0.2
SERVER_ADDRESS=0.0.0.0 SERVER_PORT=7080 \
LAB_MODE=range LAB_RANGE_VERSION=2.0.2 LAB_BUILD_TIME=20261127 \
FASTJSON_RUNTIME_ENABLED=false LAB_STORAGE_ROOT=~/fastjson/data \
setsid nohup java -jar fastjson-range-2.0.2.jar > ~/fastjson/app2.log 2>&1 &
```

### 2.2 结果

| 检查项 | 结果 |
|---|---|
| 启动耗时 | 4.3 s（JVM 4.9 s） |
| 监听 | `*:7080`（`SERVER_ADDRESS=0.0.0.0` 生效） |
| `GET /api/range/health` | `{"ok":true,"mode":"range","rangeVersion":"2.0.2"}` |
| `GET /range` | 200，77,762 字节，含「漏洞知识库」 |
| `GET /` | 302 → `/range` |
| `GET /api/knowledge/list` | **29 篇** |
| 冒烟测试 | **78/78 通过** |

报告：[SMOKE-UBUNTU-JAR.md](SMOKE-UBUNTU-JAR.md)

## 三、Docker 镜像部署

### 3.1 镜像构建

由于目标机无法直连 Docker Hub，先给 Docker 守护进程配置代理：

```bash
sudo mkdir -p /etc/systemd/system/docker.service.d
sudo tee /etc/systemd/system/docker.service.d/http-proxy.conf <<'EOF'
[Service]
Environment="HTTP_PROXY=http://<LAB_GATEWAY>:65532"
Environment="HTTPS_PROXY=http://<LAB_GATEWAY>:65532"
Environment="NO_PROXY=localhost,127.0.0.1,<LAB_SUBNET>/24"
EOF
sudo systemctl daemon-reload && sudo systemctl restart docker
sudo docker pull eclipse-temurin:8-jre
```

构建上下文（`~/fastjson/docker/`）：

```dockerfile
FROM eclipse-temurin:8-jre
WORKDIR /app
COPY fastjson-range-2.0.2.jar app.jar
COPY content ./content
ENV SERVER_ADDRESS=0.0.0.0 SERVER_PORT=8080 LAB_MODE=range \
    LAB_RANGE_VERSION=2.0.2 LAB_BUILD_TIME=20261127 \
    FASTJSON_RUNTIME_ENABLED=false LAB_STORAGE_ROOT=/data
VOLUME ["/data"]
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
```

```bash
cd ~/fastjson/docker
sudo docker build -t fastjson-range-v2:2.0.2 .
sudo docker run -d --name fastjson-range-v2 -p 7081:8080 \
  -v fastjson_range_data:/data fastjson-range-v2:2.0.2
```

### 3.2 结果

| 检查项 | 结果 |
|---|---|
| 镜像大小 | 332 MB（含 content） |
| 容器状态 | `Up`，`0.0.0.0:7081->8080/tcp` |
| 容器内启动 | 4.9 s |
| `GET :7081/api/range/health` | `{"ok":true,"mode":"range","rangeVersion":"2.0.2"}` |
| `GET :7081/range`（从 Windows 访问） | 200，77,762 字节 |
| 容器内知识库 | **29 篇** |
| 冒烟测试 | **78/78 通过** |

报告：[SMOKE-UBUNTU-DOCKER.md](SMOKE-UBUNTU-DOCKER.md)

## 四、测试中发现并修复的问题

### P1. Windows 打包 zip 丢失目录执行位（严重）
- **现象**：`Compress-Archive` 生成的 zip 在 Linux 解压后，`content/` 下所有目录权限为 `drw-rw-r--`（无 `x`），导致 `ls`/`cp` 报 `Permission denied`，应用读不到文章（知识库为空）。
- **根因**：Windows ZIP 不记录 Unix 权限位，`unzip` 按默认 umask 生成目录。
- **修复**：
  1. 新增 `tools/pack-release.py`，用 Python `zipfile` 显式写入 `0o40755`（目录）/ `0o100644`（文件）/ `0o100755`（脚本），并统一 `/` 分隔符；
  2. 重新生成 2.0.2 源码包与二进制包，Ubuntu 解压后权限正确（`drwxr-xr-x`，脚本 `-rwxr-xr-x`）；
  3. 部署文档补充 `chmod -R a+rX` 兜底命令。
- **验证**：重新上传、解压、启动，健康检查与 29 篇文章均正常。

### P2. Docker Hub 不可达
- **现象**：`docker pull` 报 `Client.Timeout exceeded`。
- **处理**：为 dockerd 配置 `<LAB_GATEWAY>:65532` 代理后拉取成功（见 3.1）。

### P3. `SERVER_ADDRESS` 未在镜像中覆盖（2.0.2 已修）
- 2.0.1 的 Dockerfile 只设了 `SERVER_PORT`，容器内仍监听 `127.0.0.1`，宿主无法访问。
- 2.0.2 已在 Dockerfile 增加 `SERVER_ADDRESS=0.0.0.0`，本次测试验证生效。

## 五、访问地址

| 部署方式 | 地址 | 状态 |
|---|---|---|
| 本地 jar | <http://<LAB_HOST_1>:7080/range> | 运行中 |
| Docker | <http://<LAB_HOST_1>:7081/range> | 运行中 |

## 六、结论

- **本地 jar 部署通过**：健康检查、页面、29 篇文章、冒烟 78/78；
- **Docker 部署通过**：镜像 332 MB，容器启动 4.9 s，冒烟 78/78；
- 两个部署实例并存，端口 7080 / 7081 无冲突；
- 发布包权限问题已修复并回归验证，2.0.2 包可**开箱即用**。

## 七、2.0.3 热修（Ubuntu 实机回归发现）

### 问题
Ubuntu 上四个运行时下拉框显示「请选择」，展开后无任何选项；Windows 本地正常。

### 根因
`range.html` 的 `loadRuntime()`：
```js
if(!d.switchEnabled){ setRuntimeStatus('disabled',true); q('rtBtn').disabled=true; return; }
```
`return` 在 `fillSelect(...)` 之前执行。Ubuntu 部署使用 `FASTJSON_RUNTIME_ENABLED=false`（Docker 镜像默认值），于是四个 `<select>` 从未被填充，只剩占位符。
Windows 本地因 `FASTJSON_RUNTIME_ENABLED=true` 未触发。

### 修复
把「回填选项」提到判断之前：无论是否允许切换，都先用 `d.jdks / d.fastjsonVersions / d.commonsIoVersions / d.mysqlVersions` 填充并选中当前值；仅在 `switchEnabled=false` 时禁用「切换」按钮与四个下拉框。

### 回归结果（2.0.3）

| 部署 | JDK | Fastjson | CIO | MySQL | 选中值 | 冒烟 |
|---|---|---|---|---|---|---|
| Ubuntu 本地 jar | 3 项 | 5 项 | 2 项 | 4 项 | jdk8 / 1.2.47 / 2.6 / 5.1.47 | 78/78 |
| Ubuntu Docker | 3 项 | 5 项 | 2 项 | 4 项 | 同上 | 78/78 |

截图：`prototype/ubuntu-select-fixed.png`