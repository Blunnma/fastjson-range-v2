# =====================================================================
#  纯靶场镜像（LAB_MODE=range，无工具箱）
#  每版本一镜像：构建时通过 --build-arg FASTJSON_VERSION 固定 Fastjson 版本
# =====================================================================
FROM maven:3.8-openjdk-8 AS build
ARG FASTJSON_VERSION=1.2.47
WORKDIR /build
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline || true
COPY src ./src
RUN mvn -q -DskipTests -Dfastjson.version=${FASTJSON_VERSION} package

FROM eclipse-temurin:8-jre
ARG FASTJSON_VERSION=1.2.47
ARG RANGE_VERSION=1.2.47
ARG BUILD_TIME=
WORKDIR /app
COPY --from=build /build/target/fastjson-rangefield-1.0.0.jar /app/app.jar

ENV LAB_MODE=range \
    LAB_STORAGE_ROOT=/data \
    LAB_CALLBACK_BASE=http://127.0.0.1:7070 \
    LAB_RANGE_VERSION=${RANGE_VERSION} \
    LAB_BUILD_TIME=${BUILD_TIME} \
    FASTJSON_RUNTIME_ENABLED=false \
    FASTJSON_RUNTIME_PROJECT_DIR=/data \
    TZ=Asia/Shanghai

RUN mkdir -p /data && useradd -r -u 10001 labuser && chown -R labuser /data /app
USER labuser
EXPOSE 7070
ENTRYPOINT ["java","-jar","/app/app.jar"]
