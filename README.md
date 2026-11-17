# AI-Tech-Community · 个人开发者主页

[![Release v0.2.0](https://img.shields.io/badge/release-v0.2.0-2ea44f?logo=github)](https://github.com/Fuljack/AI-Tech-Community/releases/tag/v0.2.0)
[![更新公告](https://img.shields.io/badge/%E6%9B%B4%E6%96%B0%E5%85%AC%E5%91%8A-Releases-blue)](https://github.com/Fuljack/AI-Tech-Community/releases/tag/v0.2.0)

> AI 增强型个人开发者主页（Vue3 + Spring Boot + **SQLite** + Redis + LLM）
>
> [更新公告 · v0.2.0](https://github.com/Fuljack/AI-Tech-Community/releases/tag/v0.2.0) — P1 结构可讲性改造：Flyway 迁移 / OpenAPI 契约工程化 / 前后端业务域垂直切

---

## 一句话

求职场景的「开发者作品集」+ RAG AI 助手。完整可上线、可面试讲解。

---

## 技术栈

| 层 | 选型 |
| --- | --- |
| 前端 | Vue 3 + TypeScript + Vite + Pinia + Vue Router + Tailwind |
| 后端 | Spring Boot 3 + MyBatis Plus + **SQLite 3** + Redis 7 + JWT |
| AI | DeepSeek / GPT（OpenAI 兼容协议）+ SSE 流式 |
| 基础设施 | Docker + docker-compose（仅 Redis） |

---

## 项目结构

```
AI-Tech-Community/
├── docs/                     # 项目文档（必读）
│   ├── PROJECT_DESIGN.md     # 整体设计
│   ├── FUNCTION_REQUIREMENTS.md  # 功能 + 任务拆分
│   ├── DATABASE_DESIGN.md    # 表结构
│   ├── API_DOCUMENT.md       # 接口定义
│   ├── TECH_STACK.md         # 技术选型
│   ├── DEVELOPMENT_PLAN.md   # 按天开发节奏
│   ├── DOCKER_SETUP.md       # Docker 安装与启动（当前阶段先看这个）
│   ├── CURRENT_STATUS.md     # 当前进度
│   └── PROBLEM_RESOLUTION.md # 问题复盘
├── backend/                  # Spring Boot 后端
│   └── src/main/
│       ├── java/com/fuljack/community/
│       │   ├── controller / service / mapper / entity
│       │   ├── dto / vo / config / utils / common / interceptor
│       └── resources/
│           ├── application.yml
│           └── db/init.sql   # 数据库初始化（Docker 自动挂载）
├── frontend/                 # Vue3 前端
│   └── src/{views,components,api,stores,router,utils,types}
├── docker-compose.yml        # redis 一键起（SQLite 是单文件库，不需要容器）
└── .data/                    # 容器数据持久化目录（git 忽略）
```

---

## 快速开始（Docker 路线，推荐）

### 1. 装 Docker Desktop（一次性）

完整步骤：[docs/DOCKER_SETUP.md § 1](./docs/DOCKER_SETUP.md#1-安装-docker-desktop跳出沙箱右键管理员-powershell)
- 下载安装包 → 静默安装 → 重启电脑 → 启动 Docker Desktop
- 不需要在本机装 MySQL / Java（除了 Maven，详见下方）
- **数据库**：SQLite 单文件库 `.data/sqlite/tech_community.db`，**不需要安装**

### 2. 启动基础设施

```powershell
cd D:\项目\AI-Tech-Community
docker compose up -d redis   # 本地开发只需 Redis；全栈容器化见下方「一键部署」
```

### 3. 启动后端（自动建 SQLite 库 + 灌种子）

需要本机有 **JDK 17 + Maven 3.9+**（项目里 .m2/ 已缓存过 Maven Wrapper 依赖）：
```powershell
cd D:\项目\AI-Tech-Community\backend
mvn spring-boot:run
```

### 4. 自检

```powershell
curl http://localhost:8080/api/test/hello
curl http://localhost:8080/api/test/db
curl http://localhost:8080/api/test/redis
```

打开 Swagger UI：http://localhost:8080/swagger-ui.html

### 5. 启动前端

```powershell
cd D:\项目\AI-Tech-Community\frontend
npm install
npm run dev
```

打开：http://localhost:5173

---

## 一键部署（容器化全栈）

不想在本机装 JDK / Node，用三个容器跑完整站点：`frontend(Nginx) + backend(JRE 17) + redis`。

```powershell
cd D:\项目\AI-Tech-Community
Copy-Item .env.example .env        # 填 JWT_SECRET；LLM_API_KEY 可留空（AI 走兜底话术）
docker compose up -d --build       # 首次 5~10 分钟，依赖层会被缓存
docker compose ps                  # 三个服务依次 healthy
```

访问 **http://localhost:8082**（端口由 `.env` 的 `WEB_PORT` 决定）。

几个和本地开发不同的点：

| 项 | 本地开发 | 容器部署 |
| --- | --- | --- |
| 访问入口 | 前端 `:5173` 直连后端 `:8080`（Vite 代理） | 只开 `:8082`，`/api/` 由 Nginx 反代；后端 8080 只绑 `127.0.0.1` |
| SQLite 位置 | `./.data/sqlite/tech_community.db` | volume `tc-sqlite` → `/app/data`，容器重建不丢 |
| 密钥 | 环境变量 / 管理页 | 同样只在运行时注入，**不写进镜像层** |
| 启动顺序 | 手动 | `redis healthy → backend healthy → frontend`，前端不会吐 502 |

完整参数、数据迁移、排障见 **[docs/DEPLOYMENT.md](./docs/DEPLOYMENT.md)**。

---

## 常用命令

```powershell
# 容器
docker compose ps
docker compose logs -f backend
docker compose stop
docker compose down       # 停全部，保留 SQLite 卷与 Redis 数据
docker compose down -v    # ⚠️ 连 tc-sqlite 卷一起删，容器内的 SQLite 数据会丢

# 进入 redis
docker exec -it tc-redis redis-cli

# 重置本地 SQLite（删库重启自动重建 + 重新灌种子）
# 注意：init.sql 已是幂等写法，正常重启不会动你的数据；只有想完全清空时才用这条
Remove-Item D:\项目\AI-Tech-Community\.data\sqlite\tech_community.db
```

---

## 当前进度

详见 [docs/CURRENT_STATUS.md](./docs/CURRENT_STATUS.md)

**P0 已全部完成，进入 P1 阶段。**

- ✅ Task-A001 前端工程初始化
- ✅ Task-A002 后端工程初始化
- ✅ Task-A003 数据库初始化（init.sql + 种子数据）
- ✅ 数据库切换 MySQL → SQLite（零运维单文件库）
- ✅ Task-B004 首页
- ✅ Task-B005 个人介绍页
- ✅ Task-B006 项目展示页
- ✅ Task-B007 博客模块（列表 / 详情 / TOC / 阅读进度 / 浏览量）
- ✅ Task-B008 管理端登录（JWT + 路由守卫）
- ✅ Task-C012 后台编辑器（文章 / 项目 CRUD + 实时预览）
- ✅ Task-C009 简历页 + PDF 导出
- ⏳ Task-C010 留言板（下一步）

**可演示范围**：首页 / 关于我 / 项目列表与详情 / 博客列表与详情 / 在线简历（导出 PDF）/ 管理端登录 + 后台文章项目编辑。

**已知遗留（暂缓实现）**：管理端个人信息编辑、简历只列推荐项目、后台图片上传、项目无 git 仓库。详见 [docs/CURRENT_STATUS.md](./docs/CURRENT_STATUS.md#已知遗留暂缓实现)。

---

## License

MIT
