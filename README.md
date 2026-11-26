---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_509aa5d0e83111f1a20652540072b1e8
    ReservedCode1: gYy/gcIcLpeVC9LXNmY00+4yo/PYIXjMe4q1q0b36v03ga+0JgSY6xK7XxLeL1Wp3cHWlvYMSjmERf2K7i7cmR2tyiB9z+blPjPM1YaJiBgLEdYRYG3Hyb77DTSzoakLlNaCUg4qTL+SvZrgeuCtG++0t7KbkSx8rhPepmLYYcJoeWpvaJzYPlkodio=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_509aa5d0e83111f1a20652540072b1e8
    ReservedCode2: gYy/gcIcLpeVC9LXNmY00+4yo/PYIXjMe4q1q0b36v03ga+0JgSY6xK7XxLeL1Wp3cHWlvYMSjmERf2K7i7cmR2tyiB9z+blPjPM1YaJiBgLEdYRYG3Hyb77DTSzoakLlNaCUg4qTL+SvZrgeuCtG++0t7KbkSx8rhPepmLYYcJoeWpvaJzYPlkodio=
---

# AI-Tech-Community · 个人开发者主页

[![Release v0.3.0](https://img.shields.io/badge/release-v0.3.0-2ea44f?logo=github)](https://github.com/Fuljack/AI-Tech-Community/releases/tag/v0.3.0)
[![更新公告](https://img.shields.io/badge/%E6%9B%B4%E6%96%B0%E5%85%AC%E5%91%8A-Releases-blue)](https://github.com/Fuljack/AI-Tech-Community/releases/tag/v0.3.0)

> AI 增强型个人开发者主页（Vue3 + Spring Boot + **MySQL 8.0** + **Redis Sentinel 主从** + LLM）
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
| 后端 | Spring Boot 3 + MyBatis Plus + **MySQL 8.0**（Flyway 迁移）+ Redis 7（Sentinel 主从）+ JWT |
| AI | DeepSeek / GPT（OpenAI 兼容协议）+ SSE 流式 |
| 基础设施 | Docker + docker-compose（MySQL + Redis 主从哨兵 + Nginx） |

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
│           └── db/migration/  # Flyway 迁移脚本（V1__baseline.sql 基线 + V0 模板）
├── frontend/                 # Vue3 前端
│   └── src/{views,components,api,stores,router,utils,types}
├── docker-compose.yml        # mysql + redis(主/从×2/哨兵×2) + backend(可 N 副本) + frontend 编排
└── .data/                    # 容器数据持久化目录（git 忽略）
```

---

## 快速开始（Docker 路线，推荐）

### 1. 装 Docker Desktop（一次性）

完整步骤：[docs/DOCKER_SETUP.md § 1](./docs/DOCKER_SETUP.md#1-安装-docker-desktop跳出沙箱右键管理员-powershell)
- 下载安装包 → 静默安装 → 重启电脑 → 启动 Docker Desktop
- 不需要在本机装 MySQL / Java（除了 Maven，详见下方）
- **数据库**：MySQL 8.0 跑在容器里（`tc-mysql`），数据落在 `./.data/mysql`，**不需要本机安装**

### 2. 启动基础设施

```powershell
cd D:\项目\AI-Tech-Community
docker compose up -d mysql redis   # 本地开发只要 MySQL + Redis 主节点；从节点/哨兵仅全栈时随 compose 一起起
```

### 3. 启动后端（Flyway 自动建表 + 灌种子）

需要本机有 **JDK 17 + Maven 3.9+**（项目里 .m2/ 已缓存过 Maven Wrapper 依赖）：
```powershell
cd D:\项目\AI-Tech-Community\backend
# 连接信息走环境变量，缺省值是 127.0.0.1:3306 / tech_community（见 application.yml）
$env:MYSQL_PASSWORD="<.env 里的 MYSQL_PASSWORD>"
mvn spring-boot:run
```
启动日志出现 `Migrating schema "tech_community" to version "1 - baseline"` 表示建表与种子数据已就绪。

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

不想在本机装 JDK / Node，用容器跑完整站点：`frontend(Nginx) + backend(JRE 17，可 N 副本) + mysql(8.0) + Redis(1 主 2 从 + 2 哨兵)`，共八组服务。

```powershell
cd D:\项目\AI-Tech-Community
Copy-Item .env.example .env        # 至少填 JWT_SECRET / MYSQL_PASSWORD / MYSQL_ROOT_PASSWORD；LLM_API_KEY 可留空（AI 走兜底话术）
docker compose up -d --build       # 首次 5~10 分钟，依赖层会被缓存
docker compose ps                  # 依次 healthy：mysql/redis 主 → redis 从×2 + 哨兵×2 → backend → frontend
```

访问 **http://localhost:8082**（端口由 `.env` 的 `WEB_PORT` 决定）。

几个和本地开发不同的点：

| 项 | 本地开发 | 容器部署 |
| --- | --- | --- |
| 访问入口 | 前端 `:5173` 直连后端 `:8080`（Vite 代理） | 只开 `:8082`，`/api/` 由 Nginx 反代；后端 8080 **不发布宿主机端口**（`expose`），仅 `tc-net` 内可达 |
| 数据库 | 容器内 MySQL，`127.0.0.1:3307` 映射到宿主机 | 同一套 MySQL 服务，数据卷 `./.data/mysql` → `/var/lib/mysql`，容器重建不丢 |
| 密钥 | 环境变量 / 管理页 | 同样只在运行时注入，**不写进镜像层** |
| 启动顺序 | 手动 | `mysql + redis 主 healthy → redis 从×2 + 哨兵×2 healthy → backend healthy → frontend`，后端等哨兵就绪才起，前端不会吐 502 |
| Redis 高可用 | 单节点 | 1 主 2 从 + 2 哨兵（quorum=2）：主挂了 5 秒判下线、自动提升新主，后端经 Lettuce 订阅 `+switch-master` 自动跟随，**无需重启** |
| 横向扩容 | 单进程 | `docker compose up -d --scale backend=N`；后端无状态（会话/限流在 Redis、图片走共享 `./uploads`），Nginx 按 Docker DNS 动态发现副本 |
| 生产编排 | — | `docker stack deploy -c docker-stack.yml tc`：Swarm 接管副本（`backend` 3 副本）、健康驱动自愈与滚动更新；同名服务解析为 VIP，由 IPVS 做四层负载均衡 |

完整参数、数据迁移、排障见 **[docs/DEPLOYMENT.md](./docs/DEPLOYMENT.md)**。

---

## 常用命令

```powershell
# 容器
docker compose ps
docker compose logs -f backend
docker compose stop
docker compose down       # 停全部，保留 MySQL 数据目录与 Redis 三个命名卷
docker compose down -v    # ⚠️ 连 MySQL 数据目录与 Redis 三个命名卷一起删，库内数据会丢

# 进入 redis（当前主节点；failover 后主可能已漂移，先用哨兵查真实地址）
docker exec -it tc-redis-sentinel-1 redis-cli -p 26379 sentinel get-master-addr-by-name mymaster
docker exec -it tc-redis-master redis-cli

# 重置数据库（清空 MySQL 数据卷 → 重启 backend 由 Flyway 重新建表 + 灌种子）
# 注意：正常重启不会动你的数据；只有想完全清空时才用下面这条
docker compose down -v
docker compose up -d mysql redis backend   # 只起主节点=单机直连模式（未注入 REDIS_SENTINEL_NODES 时后端自动回退）
```

---

## 当前进度

详见 [docs/CURRENT_STATUS.md](./docs/CURRENT_STATUS.md)

**P0 已全部完成，进入 P1 阶段。**

- ✅ Task-A001 前端工程初始化
- ✅ Task-A002 后端工程初始化
- ✅ Task-A003 数据库初始化（init.sql + 种子数据）
- ✅ 数据库切换 MySQL → SQLite（零运维单文件库，历史）→ **2026-11-24 迁回 MySQL 8.0**（水平扩展第一步，见下方进度）
- ✅ 数据库切回 MySQL 8.0（水平扩展第一步：持久层迁 MySQL，Flyway 基线改写 + compose 新增 mysql 服务）
- ✅ 后端多副本运行（水平扩展第二步：去 container_name + `expose`、Nginx 改 DNS 动态解析副本、`--scale backend=N` 实测通过）
- ✅ Redis 升级为 Sentinel 主从高可用（水平扩展第三步：1 主 + 2 从 + 2 哨兵，quorum=2，故障转移实测 30 秒内完成，消除链路最后一处单点）
- ✅ 编排切 Docker Swarm（水平扩展第四步：新增 `docker-stack.yml`，3 副本 backend + 8 服务全部收敛，健康驱动自愈与滚动更新；K8s 分支未做）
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
*（内容由AI生成，仅供参考）*
