# ============================================================
# 后端镜像（Task-E018）
# 两阶段：maven 构建 fat jar → JRE 17 运行
# 说明：
#   - 持久层已由 SQLite 单文件库迁至 MySQL 8.0（水平扩展第一步）；
#     容器内**不存放任何数据库文件**，连接信息全部由 compose 通过环境变量注入
#     （MYSQL_HOST / MYSQL_PORT / MYSQL_DATABASE / MYSQL_USER / MYSQL_PASSWORD），
#     因此镜像本身无状态，可横向复制多个实例。
#   - 主密钥 / LLM key / 数据库口令一律运行时注入，不写进镜像层
# ============================================================

# ---------- 阶段 1：构建 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先只拷 pom 拉依赖，利用镜像层缓存：源码改动不会触发重新下载依赖
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests \
 && cp target/tech-community-backend.jar /build/app.jar

# ---------- 阶段 2：运行 ----------
FROM eclipse-temurin:17-jre-jammy

ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    MYSQL_PORT=3306 \
    MYSQL_DATABASE=tech_community \
    REDIS_HOST=redis \
    REDIS_PORT=6379 \
    JAVA_OPTS="-XX:MaxRAMPercentage=70 -Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8"

# curl 用于 healthcheck；tzdata 保证日志时间与上海时区一致
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl tzdata \
 && rm -rf /var/lib/apt/lists/* \
 && ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone \
 && useradd -r -u 10001 -m appuser \
 && mkdir -p /app \
 && chown -R appuser:appuser /app

WORKDIR /app
COPY --from=build --chown=appuser:appuser /build/app.jar /app/app.jar

# 非 root 运行（/app 已 chown 给 appuser，日志与临时文件可写；业务数据在 MySQL 侧）
USER appuser
EXPOSE 8080

# 前端 / Nginx 依赖此健康检查判断何时可以开始代理
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fsS http://127.0.0.1:8080/api/profile > /dev/null || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
