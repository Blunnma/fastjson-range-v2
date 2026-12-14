#!/usr/bin/env bash
# =====================================================================
#  FastJSON 靶场 —— 容器守护启动器
#
#  职责：让「fastjson × commons-io × mysql × JDK」四个维度都能热切换，
#        且容器不重启、端口不断。
#
#  容器里 java 是 PID 1 的子进程，kill 后容器不会自动重拉，所以不能像
#  裸机那样靠 restart.sh 杀端口重启。改为：本脚本常驻守护，
#  循环启动 java；/api/runtime/switch 只写 target-version.txt 并退出，
#  守护进程读回目标组合后用对应 classpath / JDK 重新拉起。
#
#  target-version.txt 格式：
#    thin|<fj.jar>|<cio.jar>|<mysql.jar>|<jdkId>
#    jar|<fastjson 版本>
#  jdkId 可选：jdk8 / jdk11，缺省用 DEFAULT_JDK
# =====================================================================
set -uo pipefail

APP_DIR="${APP_DIR:-/app}"
LIBS_DIR="${LIBS_DIR:-$APP_DIR/libs}"
SWITCH_DIR="${SWITCH_DIR:-$APP_DIR/poc-temp/runtime-switch}"
TARGET_FILE="$SWITCH_DIR/target-version.txt"
DEFAULT_THIN="${DEFAULT_THIN:-$APP_DIR/app-thin.jar}"

# 默认组合（与 LAB_RANGE_VERSION / pom 保持一致）
DEFAULT_FASTJSON="${DEFAULT_FASTJSON:-1.2.47}"
DEFAULT_CIO="${DEFAULT_CIO:-2.6}"
DEFAULT_MYSQL="${DEFAULT_MYSQL:-5.1.47}"
DEFAULT_JDK="${DEFAULT_JDK:-jdk8}"

# 内置 JDK 根目录（镜像里预置 jdk8 / jdk11 两个精简运行时）
JDK_ROOT="${JDK_ROOT:-$APP_DIR/jdk}"
JDK8_HOME="${JDK8_HOME:-$JDK_ROOT/jdk8}"
JDK11_HOME="${JDK11_HOME:-$JDK_ROOT/jdk11}"

JAVA_OPTS="${JAVA_OPTS:--XX:TieredStopAtLevel=1 -Xverify:none}"

mkdir -p "$SWITCH_DIR"

# 按 jdkId 解析 java 可执行文件；找不到则回退 PATH 上的 java
resolve_java() {
  local id="${1:-$DEFAULT_JDK}"
  case "$id" in
    jdk11) [[ -x "$JDK11_HOME/bin/java" ]] && { echo "$JDK11_HOME/bin/java"; return; } ;;
    jdk8)  [[ -x "$JDK8_HOME/bin/java"  ]] && { echo "$JDK8_HOME/bin/java";  return; } ;;
  esac
  command -v java || echo "java"
}

default_cp() {
  echo "$DEFAULT_THIN:$LIBS_DIR/fastjson-$DEFAULT_FASTJSON.jar:$LIBS_DIR/commons-io-$DEFAULT_CIO.jar:$LIBS_DIR/mysql-connector-java-$DEFAULT_MYSQL.jar"
}

# 输出三行：JAVA 路径 / classpath 或 jar / jdkId
resolve_launch() {
  local spec="" jdk="$DEFAULT_JDK"
  [[ -s "$TARGET_FILE" ]] && spec="$(tr -d ' \t\r\n' < "$TARGET_FILE")"

  if [[ -z "$spec" ]]; then
    echo "$(resolve_java "$jdk")"
    echo "-cp $(default_cp)"
    echo "$jdk"
    return
  fi

  if [[ "$spec" == thin\|* ]]; then
    IFS='|' read -r _ fj cio my specjdk <<< "$spec"
    [[ -n "${specjdk:-}" ]] && jdk="$specjdk"
    if [[ -f "$LIBS_DIR/$fj" && -f "$LIBS_DIR/$cio" && -f "$LIBS_DIR/$my" ]]; then
      echo "$(resolve_java "$jdk")"
      echo "-cp $DEFAULT_THIN:$LIBS_DIR/$fj:$LIBS_DIR/$cio:$LIBS_DIR/$my"
      echo "$jdk"
      return
    fi
    echo "  ! missing lib for $spec; falling back" >&2
  fi

  rm -f "$TARGET_FILE"
  echo "$(resolve_java "$DEFAULT_JDK")"
  echo "-cp $(default_cp)"
  echo "$DEFAULT_JDK"
}

echo "[entrypoint] app=$APP_DIR"
echo "[entrypoint] deps: $(ls "$LIBS_DIR" 2>/dev/null | tr '\n' ' ')"
echo "[entrypoint] jdk8=$( [[ -x "$JDK8_HOME/bin/java" ]] && echo yes || echo no ) jdk11=$( [[ -x "$JDK11_HOME/bin/java" ]] && echo yes || echo no )"

fast_fails=0

while true; do
  LAUNCH="$(resolve_launch)"
  JAVA_BIN="$(echo "$LAUNCH" | sed -n '1p')"
  ARGS="$(echo "$LAUNCH" | sed -n '2p')"
  JDK_ID="$(echo "$LAUNCH" | sed -n '3p')"

  started=$(date +%s)
  echo "[entrypoint] starting [$JDK_ID] $JAVA_BIN $ARGS at $(date -Is)"

  if [[ "$ARGS" == -cp* ]]; then
    CP="${ARGS#-cp }"
    "$JAVA_BIN" $JAVA_OPTS -cp "$CP" org.springframework.boot.loader.PropertiesLauncher
  else
    "$JAVA_BIN" $JAVA_OPTS $ARGS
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
