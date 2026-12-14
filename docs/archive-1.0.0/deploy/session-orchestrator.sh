#!/usr/bin/env bash
# =====================================================================
#  模型 A：一人一容器 —— 会话容器编排脚本
#  每个 lab_sid 启动一个独立容器 + 独立数据卷 + 独立宿主端口，
#  由 Nginx 按 cookie(lab_sid) 路由，实现文件/进程/版本/命令痕迹彻底隔离。
#
#  用法：
#    ./session-orchestrator.sh start <sid>     # 创建/启动会话容器，输出宿主端口
#    ./session-orchestrator.sh port <sid>      # 查询会话宿主端口
#    ./session-orchestrator.sh stop <sid>      # 删除容器 + 数据卷（彻底清理）
#    ./session-orchestrator.sh gc <ttl_min>    # 回收空闲超过 ttl 分钟的会话
#    ./session-orchestrator.sh list
#  依赖：docker、nginx（可选，用于网关 map 生效）
# =====================================================================
set -euo pipefail

IMAGE="${LAB_IMAGE:-fastjson-lab:latest}"
REG_DIR="${LAB_REG_DIR:-/etc/lab/sessions}"
MAP_FILE="${LAB_NGINX_MAP:-/etc/nginx/lab-map.conf}"
mkdir -p "$REG_DIR"
touch "$MAP_FILE"

port_of() {
  docker port "lab-$1" 7070/tcp 2>/dev/null | head -n1 | awk -F: '{print $NF}'
}

case "${1:-}" in
  start)
    sid="${2:?sid required}"
    if docker ps -a --format '{{.Names}}' | grep -qx "lab-$sid"; then
      docker start "lab-$sid" >/dev/null || true
    else
      docker run -d --name "lab-$sid" \
        --label lab.session="$sid" \
        -v "labdata-$sid:/data" \
        -e LAB_STORAGE_ROOT=/data \
        -e LAB_CALLBACK_BASE="http://127.0.0.1:7070" \
        -p "127.0.0.1::7070" \
        --security-opt no-new-privileges:true \
        --memory 1g --cpus 1 \
        "$IMAGE" >/dev/null
      sleep 1
    fi
    p="$(port_of "$sid")"
    echo "{\"sid\":\"$sid\",\"port\":$p,\"started_at\":$(date +%s)}" > "$REG_DIR/$sid.json"
    # 更新 nginx sticky map：<sid>  <host:port>
    sed -i "/^[[:space:]]*$sid[[:space:]]/d" "$MAP_FILE" 2>/dev/null || true
    echo "  $sid 127.0.0.1:$p;" >> "$MAP_FILE"
    nginx -s reload >/dev/null 2>&1 || true
    echo "$p"
    ;;
  port)
    sid="${2:?sid required}"; port_of "$sid"
    ;;
  stop)
    sid="${2:?sid required}"
    docker rm -f "lab-$sid" >/dev/null 2>&1 || true
    docker volume rm "labdata-$sid" >/dev/null 2>&1 || true
    rm -f "$REG_DIR/$sid.json"
    sed -i "/^[[:space:]]*$sid[[:space:]]/d" "$MAP_FILE" 2>/dev/null || true
    nginx -s reload >/dev/null 2>&1 || true
    echo "stopped $sid"
    ;;
  gc)
    ttl="${2:-30}"; now="$(date +%s)"
    for f in "$REG_DIR"/*.json; do
      [ -e "$f" ] || continue
      sid="$(basename "$f" .json)"
      started="$(sed -n 's/.*"started_at":\([0-9]*\).*/\1/p' "$f")"
      [ -z "$started" ] && continue
      if [ $((now - started)) -gt $((ttl * 60)) ]; then "$0" stop "$sid"; fi
    done
    ;;
  list)
    docker ps --filter "label=lab.session" --format '{{.Names}}\t{{.Ports}}'
    ;;
  *)
    echo "usage: $0 {start <sid>|port <sid>|stop <sid>|gc <ttl_min>|list}" >&2
    exit 1
    ;;
esac
