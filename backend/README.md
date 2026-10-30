# Backend · Spring Boot 3

AI 增强型个人开发者主页 · 后端服务。

## 技术栈

- **Spring Boot 3.3.5** + Java 17
- **MyBatis Plus 3.5.7**（ORM + SQLite 分页方言）
- **SQLite 3**（单文件主存储，文件位于 `data/tech_community.db`）
- **Redis 7**（缓存 / 限流 / 计数器）
- **JWT (jjwt 0.12.6)**（管理端鉴权）
- **springdoc-openapi 2.6.0**（Swagger UI / OpenAPI）
- **Hutool 5.8.27**（工具集）
- **Lombok**

## 目录结构

```
src/main/java/com/example/techcommunity/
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
- **SQLite 3**（嵌入式，无需安装，文件由后端启动时自动创建 `data/tech_community.db`）
- **Redis 7**（`localhost:6379`，缓存 / 限流，可选）

### 本地启动

```bash
# 1) 切到后端目录
cd d:\项目\AI-Tech-Community\backend

# 2) 编译
"D:\Develop\Maven\apache-maven-3.9.15-bin\apache-maven-3.9.15\bin\mvn.cmd" -DskipTests package

# 3) 启动
java -jar target\tech-community-backend.jar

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