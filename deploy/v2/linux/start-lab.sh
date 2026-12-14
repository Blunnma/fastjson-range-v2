#!/usr/bin/env bash
# FastJSON 靶场启动器（systemd 托管）
# 读取 poc-temp/runtime-switch/last-target.txt 决定 classpath，
# 这样 /api/runtime/switch 杀掉进程后 systemd 重启时能带上新组合。
set -u
cd "$(dirname "$0")"
LAB="$(pwd)"

# 默认组合
FJ="1.2.47"; CIO="2.6"; MY="5.1.47"

TARGET="$LAB/poc-temp/runtime-switch/last-target.txt"
if [ -f "$TARGET" ]; then
  SPEC="$(tr -d '\r\n' < "$TARGET")"
  case "$SPEC" in
    thin\|*)
      IFS='|' read -r _ FJJ CIOJ MYJ <<< "$SPEC"
      FJ="${FJJ#fastjson-}";             FJ="${FJ%.jar}"
      CIO="${CIOJ#commons-io-}";         CIO="${CIO%.jar}"
      MY="${MYJ#mysql-connector-java-}"; MY="${MY%.jar}"
      ;;
    jar\|*)
      FJ="${SPEC#jar|}"
      ;;
  esac
fi

is_version() { case "$1" in [0-9]*.[0-9]*) return 0 ;; *) return 1 ;; esac; }
is_version "$FJ"  || FJ="1.2.47"
is_version "$CIO" || CIO="2.6"
is_version "$MY"  || MY="5.1.47"

# 三个依赖 jar 必须齐备，否则回落默认组合
if [ ! -f "$LAB/libs/fastjson-$FJ.jar" ] \
   || [ ! -f "$LAB/libs/commons-io-$CIO.jar" ] \
   || [ ! -f "$LAB/libs/mysql-connector-java-$MY.jar" ]; then
  echo "[start-lab] WARN missing jar for $FJ/$CIO/$MY -> defaults" >&2
  FJ="1.2.47"; CIO="2.6"; MY="5.1.47"
fi

CP="$LAB/fastjson-rangefield-2.0.17-thin.jar"
CP="$CP:$LAB/libs/fastjson-$FJ.jar"
CP="$CP:$LAB/libs/commons-io-$CIO.jar"
CP="$CP:$LAB/libs/mysql-connector-java-$MY.jar"

export SERVER_ADDRESS="${SERVER_ADDRESS:-0.0.0.0}"
export SERVER_PORT="${SERVER_PORT:-7080}"
export LAB_MODE="${LAB_MODE:-range}"
export LAB_RANGE_VERSION="$FJ"
export LAB_BUILD_TIME="${LAB_BUILD_TIME:-20261128}"
export FASTJSON_RUNTIME_ENABLED="${FASTJSON_RUNTIME_ENABLED:-true}"
export FASTJSON_RUNTIME_PROJECT_DIR="$LAB"
export LAB_STORAGE_ROOT="${LAB_STORAGE_ROOT:-$LAB/data}"

echo "[start-lab] fj=$FJ cio=$CIO mysql=$MY"
# JDK 8u191+ 默认禁止 JNDI 反序列化 javaSerializedData（trustSerialData=false），
# 会让「本地 ObjectFactory」绕过链只回连不执行。靶场显式放行，才能验证该链。
# 这只影响 JNDI 的序列化数据信任策略，不碰 fastjson 的 autoType 行为。
exec java -XX:TieredStopAtLevel=1 -Xverify:none \
  -Dcom.sun.jndi.ldap.object.trustSerialData=true \
  -cp "$CP" org.springframework.boot.loader.PropertiesLauncher
