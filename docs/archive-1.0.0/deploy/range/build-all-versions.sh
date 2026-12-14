#!/usr/bin/env bash
# =====================================================================
#  构建“每版本一镜像”的纯靶场镜像：fastjson-range:<version>
#  用法：在仓库根目录执行 deploy/range/build-all-versions.sh [版本列表]
# =====================================================================
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
VERSIONS="${*:-1.2.24 1.2.47 1.2.68 1.2.80 1.2.83}"
BUILD_TIME="$(date -u +%Y%m%dT%H%M%SZ)"

for v in $VERSIONS; do
  echo "=== building fastjson-range:$v (fastjson=$v, build=$BUILD_TIME) ==="
  docker build -f deploy/range/Dockerfile \
    --build-arg FASTJSON_VERSION="$v" \
    --build-arg RANGE_VERSION="$v" \
    --build-arg BUILD_TIME="$BUILD_TIME" \
    -t "fastjson-range:$v" .
done
echo "done. images:"; docker images --filter "reference=fastjson-range:*"
