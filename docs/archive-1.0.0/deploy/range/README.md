# 纯靶场（LAB_MODE=range）部署说明

本目录只部署「靶场」：POC 场景/复现步骤、发送、验证、会话隔离与清理、版本信息；**不含辅助工具箱**（工具箱后续独立发布）。

## 模式开关
应用新增 `LAB_MODE`：
- `range`：纯靶场（隐藏工具箱与右侧标签栏，右侧只保留日志/结果）
- `toolbox`：纯工具箱（后续发布）
- `full`：两者合一（默认，兼容旧行为）

## 版本信息接口
- `GET /api/range/version`：模式、rangeVersion、buildTime、JDK/Fastjson/Commons-IO/MySQL 当前版本、pid、port
- `GET /api/range/versions`：版本矩阵（JDK / Fastjson / Commons-IO / MySQL / 组合）

## 每版本一镜像（推荐）
镜像内固定 Fastjson 版本，多人/多版本隔离最彻底：
```bash
# 构建所有版本
deploy/range/build-all-versions.sh
# 或指定版本
deploy/range/build-all-versions.sh 1.2.47 1.2.68
```
得到 `fastjson-range:1.2.47`、`fastjson-range:1.2.68` …，启动时按需选择：
```bash
docker run -d --name fastjson-range-1.2.47 \
  -p 127.0.0.1:7070:7070 -v range-data-1.2.47:/data \
  -e LAB_MODE=range -e LAB_RANGE_VERSION=1.2.47 \
  fastjson-range:1.2.47
```
镜像内 `FASTJSON_RUNTIME_ENABLED=false`（版本由镜像固定，不做运行时切换）。

## docker compose
```bash
docker compose -f deploy/range/docker-compose.yml up -d --build
```

## 说明
- 数据卷 `/data` 存放 `sessions/<sid>/runs/<rid>` 与 helper 脚本，按 TTL/配额自动清理。
- 若需“运行时切版本”的单机调试镜像，可用 `LAB_MODE=range` + `FASTJSON_RUNTIME_ENABLED=true` 并挂载 maven/JDK 环境，但仅建议单用户。
- 工具箱独立后可配置 `RANGE_BASE_URL` 指向本靶场（`/api/parse`、`/api/poc/run`）。
