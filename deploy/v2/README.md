# FastJSON 靶场 v2 部署（range-only）

## 构建单版本镜像
```bash
docker build -f deploy/v2/Dockerfile \
  --build-arg FASTJSON_VERSION=1.2.47 \
  --build-arg RANGE_VERSION=1.2.47 \
  --build-arg BUILD_TIME=$(date +%Y%m%d) \
  -t fastjson-range-v2:1.2.47 .
```

## 构建全部版本
```bash
bash deploy/v2/build-all-versions.sh
# 产出：fastjson-range-v2:1.2.24 / 1.2.47 / 1.2.68 / 1.2.83
```

## 运行
```bash
docker run --rm -p 7080:8080 -v range_data:/data fastjson-range-v2:1.2.47
# 打开 http://127.0.0.1:7080/range
```

或 docker-compose：
```bash
cd deploy/v2
FASTJSON_VERSION=1.2.47 docker compose up -d
```

## 说明
- 镜像内置 `content/` 知识库（12 篇文章 + 调用链数据），内容随镜像版本固定。
- 业务演示站点 `app/*` 与靶场同源，可登录/商品/个人中心；Burp 仅把 `http://host:7080/app/api/*` 加入 Target Scope。
- `LAB_MODE=range` 隐藏工具箱，纯靶场。
- 仅用于本地教学，`127.0.0.1` 访问；容器默认不做鉴权，勿暴露公网。
