# =====================================================================
#  FastJSON 靶场 —— 生产镜像（模型 A：一人一容器）
#  多阶段构建：Maven 构建 -> JRE8 运行
# =====================================================================
FROM maven:3.8-openjdk-8 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline || true
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:8-jre
WORKDIR /app
COPY --from=build /build/target/fastjson-rangefield-1.0.0.jar /app/app.jar

# 产物根目录（会话/运行目录、helper 脚本都落在这里），挂载独立卷实现会话级彻底隔离
ENV LAB_STORAGE_ROOT=/data \
    LAB_CALLBACK_BASE=http://127.0.0.1:7070 \
    FASTJSON_RUNTIME_PROJECT_DIR=/data \
    FASTJSON_RUNTIME_ENABLED=false \
    TZ=Asia/Shanghai

RUN mkdir -p /data && useradd -r -u 10001 labuser && chown -R labuser /data /app
USER labuser

EXPOSE 7070
ENTRYPOINT ["java","-jar","/app/app.jar"]
