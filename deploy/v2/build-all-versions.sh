#!/usr/bin/env bash
# 构建多版本 range-only 镜像（每版本一镜像）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
VERSIONS=("1.2.24" "1.2.47" "1.2.68" "1.2.83")
BUILD_TIME="$(date +%Y%m%d%H%M)"
for v in "${VERSIONS[@]}"; do
  echo "==> building fastjson-range-v2:$v"
  docker build -f deploy/v2/Dockerfile \
    --build-arg FASTJSON_VERSION="$v" \
    --build-arg RANGE_VERSION="$v" \
    --build-arg BUILD_TIME="$BUILD_TIME" \
    -t "fastjson-range-v2:$v" .
done
echo "done: ${VERSIONS[*]}"
