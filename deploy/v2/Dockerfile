# FastJSON 靶场 v2（range-only，知识库 + 业务场景）镜像
#
# 热切换说明（瘦身启动器方案）：
#   镜像内置「内核 jar（剔除 fastjson / commons-io / mysql 三个可变依赖）+ libs/ 各版本依赖」，
#   一个内核覆盖 fastjson × commons-io × mysql 全部组合（约 60 MB），
#   由 entrypoint.sh 常驻守护：/api/runtime/switch 只写 target-version.txt 后退出，
#   守护进程用对应依赖组合的 classpath 重新拉起 java —— 容器不重启、端口不断。
#
# 构建：
#   docker build -f deploy/v2/Dockerfile -t fastjson-range-v2:2.0.16 .
FROM eclipse-temurin:8-jre
LABEL org.opencontainers.image.title="fastjson-rangefield" \
      org.opencontainers.image.version="2.0.16"
WORKDIR /app
# 内核 jar（thin）与版本矩阵依赖
COPY fastjson-rangefield-2.0.16-thin.jar app-thin.jar
COPY libs ./libs
COPY content ./content
COPY entrypoint.sh ./entrypoint.sh
RUN chmod +x /app/entrypoint.sh && mkdir -p /app/poc-temp/runtime-switch
ENV SERVER_ADDRESS=0.0.0.0 \
    SERVER_PORT=8080 \
    LAB_MODE=range \
    LAB_RANGE_VERSION=1.2.47 \
    LAB_BUILD_TIME=20261128 \
    FASTJSON_RUNTIME_ENABLED=true \
    FASTJSON_SUPERVISED=1 \
    FASTJSON_RUNTIME_PROJECT_DIR=/app \
    LAB_STORAGE_ROOT=/data
VOLUME ["/data"]
EXPOSE 8080
ENTRYPOINT ["/app/entrypoint.sh"]
