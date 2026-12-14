# FastJSON 靶场部署（Ubuntu / Docker）

## 两种模型
| 模型 | 隔离级别 | 适用 |
|---|---|---|
| **单实例**（docker-compose） | 会话级软隔离（文件/证据/清理按 sid 隔离，但共享 JVM/版本/端口） | 演示、互信、单机几人间歇使用 |
| **一人一容器**（session-orchestrator + nginx） | **硬隔离**：每会话独立容器/数据卷/JVM/端口/版本 | 多人共享一个靶场，长期稳定 |

## 单实例
```bash
docker compose -f deploy/docker-compose.yml up -d --build
# 访问 http://127.0.0.1:7070
```
数据卷 `labdata` 挂到容器 `/data`（即 `LAB_STORAGE_ROOT`），所有 `sessions/<sid>/runs/<rid>` 落在这里，按 TTL/配额自动清理。

## 一人一容器（模型 A，推荐多人）
前置：Ubuntu + Docker + Nginx。
```bash
# 1) 构建镜像
docker build -f deploy/Dockerfile -t fastjson-lab:latest .

# 2) 配置网关（一次）
sudo cp deploy/nginx-lab.conf /etc/nginx/conf.d/lab.conf
sudo mkdir -p /etc/lab/sessions && sudo touch /etc/nginx/lab-map.conf
sudo nginx -t && sudo systemctl reload nginx

# 3) 为每个用户(会话)拉起独立容器（示例 sid=alice）
sudo LAB_IMAGE=fastjson-lab:latest deploy/session-orchestrator.sh start alice
# 输出宿主端口，例如 32768；网关会按 cookie lab_sid=alice 路由到它

# 4) 回收（销毁容器 + 数据卷，彻底清理）
sudo deploy/session-orchestrator.sh stop alice
# 或者按空闲时间批量回收（30 分钟）
sudo deploy/session-orchestrator.sh gc 30
```
会话身份：应用已自动下发签名 Cookie `lab_sid`；网关按该 Cookie 选择对应容器。若需要“加入码”分配，可在网关 `/ _lab/join?sid=xxx` 处设置同值 Cookie（见注释）。

## 关键环境变量
| 变量 | 说明 | 默认 |
|---|---|---|
| `LAB_STORAGE_ROOT` | 产物根目录（会话/运行/helper） | `<projectDir>/poc-temp` |
| `LAB_CALLBACK_BASE` | payload/helper 回连地址 | `http://127.0.0.1:{port}` |
| `LAB_RUN_TTL_MINUTES` | 单 run 保留分钟 | 30 |
| `LAB_MAX_RUNS_PER_SESSION` | 每会话最多 run | 20 |
| `LAB_MAX_SESSION_BYTES_MB` | 每会话最大 MB | 200 |
| `LAB_MAX_TOTAL_BYTES_MB` | 全局最大 MB | 2048 |
| `LAB_SWEEP_INTERVAL_MS` | 清理扫描间隔 | 300000 |
| `FASTJSON_RUNTIME_ENABLED` | 是否允许运行时切版本（容器内建议 false，靠镜像版本区分） | true |

## 版本隔离建议
容器镜像内置一个 Fastjson 版本（由构建时 `pom.xml` 决定）。需要多版本时，构建多个镜像标签：
```bash
for v in 1.2.24 1.2.47 1.2.68 1.2.80 1.2.83; do
  mvn -q -DskipTests -Dfastjson.version=$v package
  docker build -f deploy/Dockerfile -t fastjson-lab:$v .
done
```
会话创建时按用户选择 `LAB_IMAGE=fastjson-lab:1.2.68` 启动对应版本容器，实现版本级隔离。

## Windows 开发机
本目录为 Ubuntu/Docker 部署产物；Windows 上无 Docker 时以 `mvn spring-boot:run` 单实例方式开发即可（会话隔离与清理逻辑一致，仅少容器硬隔离）。
