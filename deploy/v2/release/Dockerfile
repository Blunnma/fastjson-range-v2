# =====================================================================
#  FastJSON 靶场 v2 —— 一体化镜像（多阶段，双 JDK 内置）
#
#  内置：瘦身内核 + 全版本依赖 + 知识库 + JRE8 + JRE11
#
#  四个维度全部支持热切换，容器不重启、端口不断：
#    fastjson (1.2.24 / 1.2.47 / 1.2.68 / 1.2.80 / 1.2.83)
#    commons-io (2.6 / 2.8.0)
#    mysql-connector (5.1.40 / 5.1.47 / 6.0.3 / 8.0.19)
#    JDK (jdk8 / jdk11)  ← entrypoint 按 target-version.txt 第 5 段选择
#
#  构建（在 fastjson-range-v2 目录下）：
#    docker build -f deploy/v2/release/Dockerfile -t fastjson-range-v2:2.0.16 .
#
#  运行（一条命令）：
#    docker run -d --name fastjson-lab -p 7080:8080 \
#      -v fastjson_lab_data:/data --restart unless-stopped \
#      fastjson-range-v2:2.0.16
#
#  访问： http://<host>:7080/range
# =====================================================================

# ---- 阶段 1：取 JRE8（官方镜像自带完整运行时，直接整目录拷出）----
FROM eclipse-temurin:8-jre AS jre8
RUN set -eux; \
    JH="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"; \
    echo "jre8 home = $JH"; \
    mkdir -p /out/jdk8; \
    cp -a "$JH"/. /out/jdk8/; \
    /out/jdk8/bin/java -version 2>&1 | head -2

# ---- 阶段 2：取 JRE11 ----
FROM eclipse-temurin:11-jre AS jre11
RUN set -eux; \
    JH="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"; \
    echo "jre11 home = $JH"; \
    mkdir -p /out/jdk11; \
    cp -a "$JH"/. /out/jdk11/; \
    /out/jdk11/bin/java -version 2>&1 | head -2

# ---- 阶段 3：运行镜像 ----
FROM eclipse-temurin:11-jre

LABEL org.opencontainers.image.title="fastjson-rangefield" \
      org.opencontainers.image.version="2.0.16" \
      org.opencontainers.image.description="FastJSON vulnerability lab: knowledge base + multi-version replay, JDK8/JDK11 hot-switchable"

WORKDIR /app

# 双运行时
COPY --from=jre8  /out/jdk8  /app/jdk/jdk8
COPY --from=jre11 /out/jdk11 /app/jdk/jdk11

# 内核 jar（thin）+ 全版本依赖 + 知识库
COPY fastjson-rangefield-2.0.16-thin.jar app-thin.jar
COPY libs ./libs
COPY content ./content
COPY entrypoint.sh ./entrypoint.sh
COPY application-container.yml ./application.yml

RUN set -eux; \
    chmod +x /app/entrypoint.sh; \
    mkdir -p /app/poc-temp/runtime-switch /data; \
    /app/jdk/jdk8/bin/java  -version 2>&1 | head -1; \
    /app/jdk/jdk11/bin/java -version 2>&1 | head -1; \
    ls /app/libs | wc -l

ENV SERVER_ADDRESS=0.0.0.0 \
    SERVER_PORT=8080 \
    LAB_MODE=range \
    LAB_RANGE_VERSION=1.2.47 \
    LAB_BUILD_TIME=20261214 \
    FASTJSON_RUNTIME_ENABLED=true \
    FASTJSON_SUPERVISED=1 \
    FASTJSON_RUNTIME_PROJECT_DIR=/app \
    LAB_STORAGE_ROOT=/data \
    JDK_ROOT=/app/jdk \
    JDK8_HOME=/app/jdk/jdk8 \
    JDK11_HOME=/app/jdk/jdk11 \
    DEFAULT_JDK=jdk8

VOLUME ["/data"]
EXPOSE 8080

HEALTHCHECK --interval=20s --timeout=5s --start-period=45s --retries=3 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /api/info HTTP/1.0\r\n\r\n" >&3 && head -c 2000 <&3 | grep -q fastjsonLibraryVersion' || exit 1

ENTRYPOINT ["/app/entrypoint.sh"]
