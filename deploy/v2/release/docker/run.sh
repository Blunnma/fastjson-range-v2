#!/usr/bin/env bash
# =====================================================================
#  FastJSON 靶场 Docker 一键部署
#
#  用法： bash run.sh            （首次会构建镜像，约 1-2 分钟）
#         bash run.sh --no-build （已构建过镜像时跳过 build）
#
#  等价于：
#    docker build -t fastjson-range-v2:2.0.17 -f Dockerfile .
#    docker run -d --name fastjson-lab -p 7080:8080 -v fastjson_lab_data:/data fastjson-range-v2:2.0.17
#
#  访问： http://<host>:7080/range
# =====================================================================
set -euo pipefail
cd "$(dirname "$0")"

# 如果当前用户对 docker 没权限，自动用 sudo 重新执行本脚本
if ! docker info >/dev/null 2>&1; then
  if [ "$(id -u)" -ne 0 ]; then
    echo "[info] docker needs root; re-running with sudo..."
    exec sudo -E bash "$0" "$@"
  fi
fi

TAG="${TAG:-fastjson-range-v2:2.0.17}"
NAME="${NAME:-fastjson-lab}"
PORT="${PORT:-7080}"

if [[ "${1:-}" != "--no-build" ]]; then
  echo "[1/2] docker build -t $TAG ..."
  docker build -t "$TAG" -f Dockerfile .
fi

echo "[2/2] starting container $NAME on port $PORT ..."
docker rm -f "$NAME" >/dev/null 2>&1 || true
docker run -d --name "$NAME" -p "${PORT}:8080" \
  -v fastjson_lab_data:/data --restart unless-stopped "$TAG"

echo
echo "FastJSON lab is starting: http://127.0.0.1:${PORT}/range"
echo "logs: docker logs -f $NAME"
