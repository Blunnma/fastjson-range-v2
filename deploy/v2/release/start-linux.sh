#!/usr/bin/env bash
# =====================================================================
#  FastJSON Lab - Linux / macOS launcher (supervised)
#
#  Bundles trimmed JRE 8 + JRE 11 under jdk/, so no Java installation is
#  required. The launcher stays in the foreground and supervises the JVM:
#  a version switch (fastjson / commons-io / mysql / JDK) writes
#  poc-temp/runtime-switch/target-version.txt and exits the JVM; this
#  script reads the target and re-launches the JVM with the right JDK
#  and classpath.
# =====================================================================
set -u

LAB_HOME="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$LAB_HOME"

SWITCH_DIR="$LAB_HOME/poc-temp/runtime-switch"
TARGET_FILE="$SWITCH_DIR/target-version.txt"
mkdir -p "$SWITCH_DIR"

DEFAULT_SPEC="thin|fastjson-1.2.47.jar|commons-io-2.6.jar|mysql-connector-java-5.1.47.jar|jdk8"
CUR_SPEC=""

echo "============================================================"
echo "  FastJSON Lab"
echo "  Home: $LAB_HOME"
echo "============================================================"
echo

# ---------- preflight ----------
for f in "$LAB_HOME/fastjson-rangefield-2.0.17-thin.jar" "$LAB_HOME/libs/fastjson-1.2.47.jar"; do
  if [ ! -f "$f" ]; then echo "[ERROR] missing $f - extract the archive completely" >&2; exit 1; fi
done
if [ ! -d "$LAB_HOME/content/knowledge" ]; then
  echo "[ERROR] missing content/ - the knowledge base would be empty" >&2; exit 1
fi

echo "[Java jdk8 ] $([ -x "$LAB_HOME/jdk/jdk8/bin/java" ] && echo yes || echo no)"
echo "[Java jdk11] $([ -x "$LAB_HOME/jdk/jdk11/bin/java" ] && echo yes || echo no)"

# expose bundled JDKs to the app (runtime.jdks javaHome placeholders)
export FASTJSON_JAVA8_HOME="$LAB_HOME/jdk/jdk8"
export FASTJSON_JAVA11_HOME="$LAB_HOME/jdk/jdk11"
export JDK8_HOME="$LAB_HOME/jdk/jdk8"
export JDK11_HOME="$LAB_HOME/jdk/jdk11"
export FASTJSON_SUPERVISED=1

# ---------- port ----------
BASE_PORT="${FASTJSON_PORT:-7080}"
PORT_MAX=$((BASE_PORT + 19))
port_in_use() {
  if command -v ss >/dev/null 2>&1; then
    ss -lnt 2>/dev/null | awk '{print $4}' | grep -qE "[:.]$1$"
  elif command -v netstat >/dev/null 2>&1; then
    netstat -lnt 2>/dev/null | awk '{print $4}' | grep -qE "[:.]$1$"
  else
    return 1
  fi
}
PORT=""
p="$BASE_PORT"
while [ "$p" -le "$PORT_MAX" ]; do
  if ! port_in_use "$p"; then PORT="$p"; break; fi
  p=$((p + 1))
done
if [ -z "$PORT" ]; then echo "[ERROR] ports $BASE_PORT-$PORT_MAX all in use" >&2; exit 1; fi
echo "[Port] $PORT"

export SERVER_ADDRESS="${SERVER_ADDRESS:-0.0.0.0}"
export SERVER_PORT="$PORT"
export LAB_MODE="${LAB_MODE:-range}"
export LAB_RANGE_VERSION="1.2.47"
export LAB_BUILD_TIME="20261214"
export FASTJSON_RUNTIME_ENABLED="true"
export FASTJSON_RUNTIME_PROJECT_DIR="$LAB_HOME"
export LAB_STORAGE_ROOT="${LAB_STORAGE_ROOT:-$LAB_HOME/data}"

echo
echo "[URL] http://127.0.0.1:$PORT/range"
echo "[Stop] press Ctrl+C"
echo

resolve_java() {
  local id="${1:-jdk8}"
  if [ "$id" = "jdk11" ] && [ -x "$LAB_HOME/jdk/jdk11/bin/java" ]; then
    echo "$LAB_HOME/jdk/jdk11/bin/java"; return
  fi
  if [ "$id" = "jdk8" ] && [ -x "$LAB_HOME/jdk/jdk8/bin/java" ]; then
    echo "$LAB_HOME/jdk/jdk8/bin/java"; return
  fi
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    echo "$JAVA_HOME/bin/java"; return
  fi
  command -v java || echo java
}

while true; do
  if [ -s "$TARGET_FILE" ]; then
    CUR_SPEC="$(tr -d ' \t\r\n' < "$TARGET_FILE")"
    rm -f "$TARGET_FILE"
  fi
  [ -z "$CUR_SPEC" ] && CUR_SPEC="$DEFAULT_SPEC"

  IFS='|' read -r TAG FJ CIO MY JID <<< "$CUR_SPEC"
  [ -z "${JID:-}" ] && JID="jdk8"
  FJ="${FJ#fastjson-}"; FJ="${FJ%.jar}"
  CIO="${CIO#commons-io-}"; CIO="${CIO%.jar}"
  MY="${MY#mysql-connector-java-}"; MY="${MY%.jar}"

  CP="$LAB_HOME/fastjson-rangefield-2.0.17-thin.jar:$LAB_HOME/libs/fastjson-$FJ.jar:$LAB_HOME/libs/commons-io-$CIO.jar:$LAB_HOME/libs/mysql-connector-java-$MY.jar"
  JAVA_BIN="$(resolve_java "$JID")"

  echo "[Run] jdk=$JID fastjson=$FJ commons-io=$CIO mysql=$MY"
  "$JAVA_BIN" -XX:TieredStopAtLevel=1 -Xverify:none -cp "$CP" org.springframework.boot.loader.PropertiesLauncher
  code=$?

  if [ -s "$TARGET_FILE" ]; then
    echo "[Switch] target changed - restarting JVM..."
    continue
  fi
  echo "[Stopped] exit code $code"
  exit $code
done
