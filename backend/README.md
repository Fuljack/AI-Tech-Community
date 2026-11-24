---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_4ff759bee83111f1961f525400f8a581
    ReservedCode1: Nef2e56tRm935/YSpQBwnCBoU8riWa7YlUd1kCO9NlApLAfpwEzP/Cj5yBrgEzZuncrotAOqo/3lCIGKFJEwFdd79PDHDwsUKQ5sFdwPmmSJLBc6mlqVDTGC7+wzjb5CdLrFmC/y06GTfS9Uaued7sxTcecSOrGyv29iUD0lKso++QwZkHZtTxZ7Tww=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_4ff759bee83111f1961f525400f8a581
    ReservedCode2: Nef2e56tRm935/YSpQBwnCBoU8riWa7YlUd1kCO9NlApLAfpwEzP/Cj5yBrgEzZuncrotAOqo/3lCIGKFJEwFdd79PDHDwsUKQ5sFdwPmmSJLBc6mlqVDTGC7+wzjb5CdLrFmC/y06GTfS9Uaued7sxTcecSOrGyv29iUD0lKso++QwZkHZtTxZ7Tww=
---

# Backend · Spring Boot 3

AI 增强型个人开发者主页 · 后端服务。

## 技术栈

- **Spring Boot 3.3.5** + Java 17
- **MyBatis Plus 3.5.17**（ORM + MySQL 分页方言 `DbType.MYSQL`）
- **MySQL 8.0**（InnoDB / `utf8mb4` + `utf8mb4_0900_ai_ci`，主存储；连接信息全部走环境变量注入）
- **Flyway 10.10.0**（含 `flyway-mysql` 模块，启动时自动执行 `db/migration` 下的迁移脚本）
- **Redis 7**（缓存 / 限流 / 计数器）
- **JWT (jjwt 0.12.6)**（管理端鉴权）
- **springdoc-openapi 2.6.0**（Swagger UI / OpenAPI）
- **Hutool 5.8.27**（工具集）
- **Lombok**

## 目录结构

```
src/main/java/com/fuljack/community/
├── TechCommunityApplication.java     # 启动类
├── common/                            # 通用：Result / 业务异常 / 全局异常
├── config/                            # WebMvc / MyBatis Plus / Swagger
├── controller/                        # REST 控制器（先放 TestController）
├── service/   (+ impl)                # 业务层（按模块分包）
├── mapper/                            # MyBatis Plus BaseMapper
├── entity/                            # 数据库实体
├── dto/  vo/                          # 请求 / 响应对象
├── utils/                             # JwtUtils / RedisUtils 等
└── interceptor/                       # 拦截器（AuthInterceptor 等）

src/main/resources/
├── application.yml                    # 主配置
└── mapper/                            # MyBatis XML（MP 多数场景无需）
```

## 启动方式

### 前置

- **JDK 17**（已确认：Microsoft OpenJDK 17.0.20+8，路径 `C:\Program Files\Microsoft\jdk-17.0.20.8-hotspot`）
- **Maven 3.9.15**（`D:\Develop\Maven\apache-maven-3.9.15-bin\apache-maven-3.9.15`）
- **MySQL 8.0**（必需，库与账号由 `docker compose` 的 `mysql` 服务初始化；本机自建亦可）
  连接参数通过环境变量注入，默认值见 `application.yml`：
  `MYSQL_HOST`(127.0.0.1) / `MYSQL_PORT`(3306) / `MYSQL_DATABASE`(tech_community) /
  `MYSQL_USER`(tech_community) / `MYSQL_PASSWORD`(空) / `DB_POOL_MAX_SIZE`(20) / `DB_POOL_MIN_IDLE`(5)
- **Redis 7**（`localhost:6379`，缓存 / 限流，可选）

### 本地启动

```bash
# 0) 先准备一个可连的 MySQL 8.0（推荐用 compose 里的 mysql 服务）
#    docker compose up -d mysql
#    本机自建时手工建库并授权：
#    CREATE DATABASE tech_community DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

# 1) 切到后端目录
cd d:\项目\AI-Tech-Community\backend

# 2) 编译
"D:\Develop\Maven\apache-maven-3.9.15-bin\apache-maven-3.9.15\bin\mvn.cmd" -DskipTests package

# 3) 启动（示例：显式给出 MySQL 连接；缺省走 application.yml 的默认值）
$env:MYSQL_HOST="127.0.0.1"
$env:MYSQL_PORT="3306"
$env:MYSQL_DATABASE="tech_community"
$env:MYSQL_USER="tech_community"
$env:MYSQL_PASSWORD="<你的口令>"
java -jar target\tech-community-backend.jar
# 启动日志应出现：Migrating schema "tech_community" to version "1 - baseline"
#               Successfully applied 1 migration ...

# 4) 验证
curl http://localhost:8080/api/test/hello
# {"code":200,"message":"ok","data":"hello, tech-community",...}
```

### Swagger UI

- 访问：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

## 当前接口

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/test/hello` | 基础连通 |
| GET | `/api/test/db` | 数据库连通检查 |
| GET | `/api/test/redis` | Redis 连通检查 |

## 已完成 Task

- ✅ Task-A002 初始化后端工程（Spring Boot 3 + 分层 + Result + 全局异常 + CORS + Swagger）
*（内容由AI生成，仅供参考）*
