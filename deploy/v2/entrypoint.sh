#!/usr/bin/env bash
# =====================================================================
# FastJSON 靶场 v2 — 容器守护启动器（支持热切换版本组合）
#
# 容器里 java 进程是 PID 1 的子进程，kill 后容器不会自动重拉，无法像
# 裸机那样靠 restart.sh 杀端口重启。因此改为：entrypoint 常驻守护，
# 循环启动 java；/api/runtime/switch 只写 target-version.txt 并退出，
# 守护进程读回目标组合后用对应 classpath 重新拉起 —— 容器不重启、端口不断。
#
# target-version.txt 两种格式：
#   thin|fastjson-x.jar|commons-io-y.jar|mysql-connector-java-z.jar
#   jar|<fastjson 版本>                       （回退：runtimes/fastjson-<ver>.jar）
#
# 用法（Dockerfile ENTRYPOINT）：/app/entrypoint.sh
# =====================================================================
set -uo pipefail

APP_DIR="${APP_DIR:-/app}"
LIBS_DIR="${LIBS_DIR:-$APP_DIR/libs}"
RUNTIMES_DIR="${RUNTIMES_DIR:-$APP_DIR/runtimes}"
SWITCH_DIR="${SWITCH_DIR:-$APP_DIR/poc-temp/runtime-switch}"
TARGET_FILE="$SWITCH_DIR/target-version.txt"
DEFAULT_THIN="${DEFAULT_THIN:-$APP_DIR/app-thin.jar}"
DEFAULT_JAR="${DEFAULT_JAR:-$APP_DIR/app.jar}"
# 首次启动使用的默认组合（与 LAB_RANGE_VERSION / pom 默认保持一致），
# 不能用 ls 的字典序猜——那会选中 fastjson-1.2.24.jar 这类最小版本。
DEFAULT_FASTJSON="${DEFAULT_FASTJSON:-1.2.47}"
DEFAULT_CIO="${DEFAULT_CIO:-2.6}"
DEFAULT_MYSQL="${DEFAULT_MYSQL:-5.1.47}"
JAVA_BIN="${JAVA_BIN:-java}"
JAVA_OPTS="${JAVA_OPTS:--XX:TieredStopAtLevel=1 -Xverify:none}"

mkdir -p "$SWITCH_DIR"

default_cp() {
  echo "-cp $DEFAULT_THIN:$LIBS_DIR/fastjson-$DEFAULT_FASTJSON.jar:$LIBS_DIR/commons-io-$DEFAULT_CIO.jar:$LIBS_DIR/mysql-connector-java-$DEFAULT_MYSQL.jar"
}

# 输出：以换行分隔的启动参数（-cp a:b:c 或 -jar x）
resolve_launch() {
  local spec=""
  [[ -s "$TARGET_FILE" ]] && spec="$(tr -d ' \t\r\n' < "$TARGET_FILE")"

  if [[ -z "$spec" ]]; then
    default_cp
    return
  fi

  if [[ "$spec" == thin\|* ]]; then
    IFS='|' read -r _ fj cio my <<< "$spec"
    if [[ -f "$LIBS_DIR/$fj" && -f "$LIBS_DIR/$cio" && -f "$LIBS_DIR/$my" ]]; then
      echo "-cp $DEFAULT_THIN:$LIBS_DIR/$fj:$LIBS_DIR/$cio:$LIBS_DIR/$my"
      return
    fi
    echo "  ! missing lib for $spec; falling back" >&2
  elif [[ "$spec" == jar\|* ]]; then
    local ver="${spec#jar|}"
    if [[ -f "$RUNTIMES_DIR/fastjson-$ver.jar" ]]; then
      echo "-jar $RUNTIMES_DIR/fastjson-$ver.jar"
      return
    fi
    echo "  ! missing runtimes/fastjson-$ver.jar; falling back" >&2
  fi

  rm -f "$TARGET_FILE"
  default_cp
}

echo "[entrypoint] app=$APP_DIR libs=$LIBS_DIR"
echo "[entrypoint] available deps: $(ls "$LIBS_DIR" 2>/dev/null | tr '\n' ' ')"

fast_fails=0

while true; do
  LAUNCH="$(resolve_launch)"
  started=$(date +%s)
  echo "[entrypoint] starting ($LAUNCH) at $(date -Is)"

  if [[ "$LAUNCH" == -cp* ]]; then
    CP="${LAUNCH#-cp }"
    $JAVA_BIN $JAVA_OPTS -cp "$CP" org.springframework.boot.loader.PropertiesLauncher
  else
    $JAVA_BIN $JAVA_OPTS $LAUNCH
  fi
  code=$?

  elapsed=$(( $(date +%s) - started ))
  echo "[entrypoint] java exited code=$code after ${elapsed}s at $(date -Is)"

  if [[ -s "$TARGET_FILE" ]]; then
    echo "[entrypoint] switch requested -> $(cat "$TARGET_FILE"); restarting"
    sleep 0.5
    fast_fails=0
    continue
  fi

  if [[ $code -eq 0 ]]; then
    echo "[entrypoint] clean exit; stopping container"
    exit 0
  fi
  fast_fails=$(( fast_fails + 1 ))
  [[ $elapsed -ge 20 ]] && fast_fails=0
  if [[ $fast_fails -ge 5 ]]; then
    echo "[entrypoint] crash loop detected ($fast_fails fast failures); stopping container"
    exit "$code"
  fi
  echo "[entrypoint] crash #$fast_fails; retrying in 3s"
  sleep 3
done
