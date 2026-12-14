#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="${FASTJSON_RUNTIME_PROJECT_DIR:-$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)}"
MAVEN="${FASTJSON_RUNTIME_MAVEN:-mvn}"
REPO_VALUE="${FASTJSON_RUNTIME_MAVEN_REPO:-poc-temp/maven-repo}"
PORT="${SERVER_PORT:-7080}"

if [[ "$REPO_VALUE" = /* ]]; then
  REPO="$REPO_VALUE"
else
  REPO="$PROJECT_DIR/$REPO_VALUE"
fi
mkdir -p "$REPO"

export FASTJSON_RUNTIME_PROJECT_DIR="$PROJECT_DIR"
export FASTJSON_RUNTIME_MAVEN="$MAVEN"
export FASTJSON_RUNTIME_MAVEN_REPO="$REPO"
export SERVER_PORT="$PORT"
if [[ -n "${JAVA_HOME:-}" ]]; then
  export PATH="$JAVA_HOME/bin:$PATH"
fi

echo "[fastjson-rangefield] Starting on http://localhost:$PORT/"
echo "[fastjson-rangefield] ProjectDir=$PROJECT_DIR"
echo "[fastjson-rangefield] Maven=$MAVEN"
echo "[fastjson-rangefield] MavenRepo=$REPO"

cd "$PROJECT_DIR"
"$MAVEN" "-Dmaven.repo.local=$REPO" spring-boot:run -DskipTests
