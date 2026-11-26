---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_53159dcae83111f1a20652540072b1e8
    ReservedCode1: qFbQPrgrBLftWUnDaZq8OUb5J3TDjaImdI517IuveTEfoHARNKBFD45gV7ps5Y0+jRW0ssyrsIBdYIrSnDzRrv5QYGzV2jpv03j+i/s93Fst4ZrmDeyYKyI/NW4T0nXcAwizQbb4r0P4e/sjV1aopgr183ACcQgVvkqsjmXAqPJ4+oE8+UIBzOh7aj8=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_53159dcae83111f1a20652540072b1e8
    ReservedCode2: qFbQPrgrBLftWUnDaZq8OUb5J3TDjaImdI517IuveTEfoHARNKBFD45gV7ps5Y0+jRW0ssyrsIBdYIrSnDzRrv5QYGzV2jpv03j+i/s93Fst4ZrmDeyYKyI/NW4T0nXcAwizQbb4r0P4e/sjV1aopgr183ACcQgVvkqsjmXAqPJ4+oE8+UIBzOh7aj8=
---

# 部署说明（Task-E018）

> 目标：一条 `docker compose up -d --build` 拉起 **frontend(Nginx) + backend(Spring Boot，可 N 副本) + Redis 主从哨兵(3+2) + mysql** 八组服务，MySQL 8.0 空库由 Flyway 首次启动自动执行 `V1__baseline.sql` 建表并写种子，数据落在宿主机 `./.data/mysql`，LLM Key 只在运行时注入。
> 持久层已于 2026-11-24 由 SQLite 迁到 MySQL（水平扩展第一步），backend 因此不再持有任何数据库文件，可横向复制多实例。
> Redis 已于 2026-11-26 由单节点升级为 **Sentinel 主从（1 主 + 2 从 + 2 哨兵）**（水平扩展第三步 · Task-E023），消除了链路中最后一处单点故障。

---

## 一、拓扑

```
浏览器
  │  http://localhost:8082
  ▼
┌───────────────────────────┐
│ tc-frontend (nginx:1.27)   │  静态 dist + SPA 回退
│  /          → index.html   │
│  /assets/*  → 长缓存 30d    │
│  /api/ai/chat → SSE 不缓冲  │──┐
│  /api/*     → 反代          │  │
└───────────────────────────┘  │
                               ▼
                     ┌────────────────────────────────────┐
                     │ backend 副本 ×N (JRE 17)            │  :8080（无状态，可 --scale 多副本）
                     │  backend-1/-2/-3 …                  │  Nginx 按 DNS 轮询分摊 /api 流量
                     │  MySQL    → mysql:3306              │  会话 / 限流状态全在 Redis，副本可随意增减
                     │  Sentinel → sentinel:26379          │  主挂了哨兵自动切换，后端自动跟随，无需重启
                     └────────────────────────────────────┘
```

Redis 组（Sentinel 主从，容器间一律走 tc-net 内的服务名）：

```
                backend ×N ──「sentinel get-master-addr-by-name mymaster」──► 哨兵组
                     │                                                         │
                     │ 拿到当前主地址后直连                          ┌───────────┴───────────┐
                     ▼                                               ▼                       ▼
        ┌─────────────────────────┐                    ┌────────────────────┐  ┌────────────────────┐
        │ redis（主，可读写）       │◄─── 异步复制 ──────│ sentinel-1         │  │ sentinel-2         │
        │ tc-redis-master :6379   │◄───────────┐       │ tc-redis-sentinel-1│  │ tc-redis-sentinel-2│
        │ volume: redis-data      │            │       │ :26379             │  │ :26379             │
        └─────────────────────────┘            │       └────────────────────┘  └────────────────────┘
                     ▲                         │         quorum=2：两哨兵一致才判客观下线
                     │ replicaof（异步复制）     │
        ┌────────────┴──────────┐   ┌──────────┴────────────┐
        │ tc-redis-replica-1    │   │ tc-redis-replica-2    │   主挂 → 哨兵 5s 判下线 → 选举提升
        │ volume: redis-        │   │ volume: redis-        │   一个从为新主，其余改挂；后端经
        │        replica-1-data │   │        replica-2-data │   Lettuce 订阅 +switch-master 自动跟随
        └───────────────────────┘   └───────────────────────┘
```

MySQL：

```
┌───────────────────────────┐
│ tc-mysql (mysql:8.0)       │  data: ./.data/mysql（仅绑 127.0.0.1:3307）
└───────────────────────────┘
```

端口分配：

| 服务 | 容器端口 | 宿主机端口 | 说明 |
| --- | --- | --- | --- |
| frontend | 80 | `${WEB_PORT:-8082}` | 唯一对外入口 |
| backend | 8080 | **不发布**（`expose: 8080`） | 多副本下没有固定宿主机端口——N 个副本都想绑 8080 必然冲突；只在 `tc-net` 内可达，外部统一经 Nginx 反代 |
| redis（主） | 6379 | `127.0.0.1:${REDIS_HOST_PORT:-6380}` | 只绑回环，给本机 redis-cli / IDE 直连调试用。**默认 6380 而非 6379**：本机常驻的 Windows 版 redis-server 通常占住 6379，直接映射会 bind 失败；容器内一律走 `redis:6379`，与本项无关 |
| redis-replica-1/2 | 6379 | **不发布** | 从节点只服务主从复制与故障转移，不对外暴露 |
| redis-sentinel-1/2 | 26379 | **不发布** | 哨兵只在 `tc-net` 内可达。不开放宿主机端口是有意为之：哨兵无 ACL，暴露即等于把「主节点地址查询」和「故障转移指令」开给外部 |
| mysql | 3306 | `127.0.0.1:${MYSQL_HOST_PORT:-3307}` | 只绑回环；宿主机用 3307 是为了避开本机已装的 MySQL 服务（占 3306） |

---

## 二、前置条件

1. **Docker Desktop 已安装且引擎就绪**：`docker info` 能返回 `ServerVersion`。
   - Windows 上 Docker Desktop 依赖 **WSL2**。若 `wsl -l -v` 报「未安装用于 Linux 的 Windows 子系统」，需先执行 `wsl --update`（或 `wsl --install`）并重启一次，否则 `dockerDesktopLinuxEngine` 管道不存在，`docker compose build` 会直接报 `failed to connect to the docker API`。
2. 首次构建需拉取 `maven:3.9-eclipse-temurin-17`、`eclipse-temurin:17-jre-jammy`、`node:22-alpine`、`nginx:1.27-alpine`、`redis:7-alpine`、`mysql:8.0`，约 2 GB，需可访问 Docker Hub。

---

## 三、首次部署

```powershell
cd D:\项目\AI-Tech-Community

# 1) 准备密钥（.env 已在 .gitignore，永不入库）
Copy-Item .env.example .env
# 编辑 .env：至少填 JWT_SECRET、MYSQL_PASSWORD、MYSQL_ROOT_PASSWORD；LLM_API_KEY 可留空（AI 会自动走兜底话术）

# 2) 构建 + 启动（首次 5~10 分钟，Maven / npm / mysql 镜像层会被缓存）
docker compose up -d --build

# 3) 看启动顺序与健康状态
docker compose ps          # 应依次 healthy：mysql / redis(主) → redis-replica-1/2 / sentinel-1/2 → backend → frontend
docker compose logs -f mysql      # 首次可见 "ready for connections"
docker compose logs -f backend    # 可见 Flyway "Migrating schema `tech_community` to version 1"
```

访问：

- 站点首页 <http://localhost:8082>
- AI 助手 <http://localhost:8082/ai>
- 接口文档 <http://localhost:8082/swagger-ui/index.html> —— **仅开发环境可见**。容器默认以 `SPRING_PROFILES_ACTIVE=prod` 启动，该路径与 `/v3/api-docs` 已由 `application-prod.yml` 关闭，且 nginx 两段 `location` 直接返回 404（双保险）。**要看文档必须同时放开两层**：`SPRING_PROFILES_ACTIVE=dev` **且** 临时注释掉 nginx 两段 `location`——nginx 那层是硬编码 404，不看 profile。本地开发建议直接 `mvn spring-boot:run` 访问 `localhost:8080/swagger-ui/index.html`，不绕 nginx 最省事

---

## 四、环境变量

来源优先级：`docker-compose.yml` 的 `environment` ← 由根目录 `.env` 插值。

| 变量 | 默认值 | 作用 |
| --- | --- | --- |
| `WEB_PORT` | `8082` | 宿主机访问端口 |
| `JWT_SECRET` | 内置弱默认值 | JWT 签名密钥，**生产必须覆盖**，否则 token 可被伪造 |
| `CONFIG_SECRET` | 空（回落 JWT_SECRET 派生） | AES-256-GCM 主密钥，用于加密 `sys_config` 里的 LLM key。**存过 key 后不要更换**，否则旧密文解不开 |
| `LLM_ENABLED` | `true` | AI 总开关；`false` 时直接走兜底话术、不调上游 |
| `LLM_API_KEY` | 空 | 上游 Key。**只在运行时注入，不写进镜像层**；也可在 `/admin/settings` 页面录入（加密落库，优先级高于环境变量） |
| `LLM_BASE_URL` | 百炼兼容模式 | OpenAI 兼容端点 |
| `LLM_MODEL` | `qwen-plus` | 模型名 |
| `MYSQL_DATABASE` | `tech_community` | 业务库名；compose 用它建库，Flyway 在该库内建表 |
| `MYSQL_USER` | `tech_community` | 业务账号（非 root）；mysql 与 backend 两侧共用同一个变量 |
| `MYSQL_PASSWORD` | 占位默认值 | 业务账号口令。**上线必填**，`openssl rand -base64 32` 生成 |
| `MYSQL_ROOT_PASSWORD` | 占位默认值 | root 口令，仅容器初始化与备份用。**上线必填**，且不要与业务口令相同 |
| `MYSQL_HOST_PORT` | `3307` | MySQL 映射到宿主机的端口；默认避开本机已装的 MySQL（3306） |
| `DB_POOL_MAX_SIZE` | `20` | HikariCP 最大连接数。多实例部署时按 `实例数 × 连接数 < MySQL max_connections` 收敛 |
| `DB_POOL_MIN_IDLE` | `5` | 最小空闲连接 |
| `REDIS_PASSWORD` | 空 | Redis 认证口令。非空时主节点 `--requirepass`、从节点 `--requirepass` + `--masterauth`、哨兵 `sentinel auth-pass` 三处同步生效，后端同名变量注入 Lettuce；**上线必填**，`openssl rand -base64 32` 生成 |
| `REDIS_SENTINEL_MASTER` | `mymaster` | 哨兵监视的主节点名。**必须**与 `sentinel monitor <master-name>` 逐字一致（compose 一处变量同时喂给哨兵与后端）。写错的表现是后端启动即报 `ERR Unknown sentinel master name` |
| `REDIS_SENTINEL_NODES` | 空（compose 默认注入两个哨兵） | 后端经哨兵发现主节点的地址列表，`host:port` 逗号分隔。**留空 = 直连 `REDIS_HOST:REDIS_PORT` 单机模式**，这是「只起一个 redis 容器 + IDE 本地跑后端」的路径 |
| `CORS_ALLOWED_ORIGINS` | 空 | 跨域白名单（逗号分隔、精确来源）。同源部署下浏览器不触发跨域，**容器部署留空即不开放跨域**（compose 以空值透传，覆盖 `application.yml` 的本地默认值）；本地 `npm run dev` 直连 8080 时用 `application.yml` 默认的 5173 / 8082 四来源。**留空或含 `*` 一律不开放跨域**（不会回落通配） |
| `HTTPS_PORT` | `443` | HTTPS 版前端（`--profile https`）在宿主机映射的 443 端口 |
| `SPRING_PROFILES_ACTIVE` | `prod` | Spring 生效 profile。`prod` 关闭 springdoc（`/v3/api-docs`、`/swagger-ui` 不再输出任何内容）；本地要看接口文档用 `SPRING_PROFILES_ACTIVE=dev` |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=70 …` | JVM 参数 |

容器内另有几组由 compose 固定注入的关键变量（对应 `application.yml` 的占位符，**不在 `.env` 里**）：
- `MYSQL_HOST=mysql`、`MYSQL_PORT=3306` —— 容器内走服务名，不能写 `127.0.0.1`
- `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD` —— 从 `.env` 透传，mysql 与 backend 两侧同值
- `REDIS_HOST=redis`、`REDIS_PORT=6379` —— 服务名刻意仍叫 `redis`（而不是 `redis-master`），这样「只起一个 redis 容器」的本地开发路径不变
- `REDIS_SENTINEL_NODES=redis-sentinel-1:26379,redis-sentinel-2:26379`、`REDIS_SENTINEL_MASTER=mymaster` —— 非空即启用哨兵模式，后端不再直连 `REDIS_HOST`

> 迁到 MySQL 后容器内**不再有** `SQLITE_PATH`，`/app/data` 目录与 `tc-sqlite` 卷都已移除；backend 镜像内不含任何数据库文件。

---

## 五、数据持久化

- **MySQL**：bind mount `./.data/mysql` → 容器 `/var/lib/mysql`（InnoDB 数据文件 + binlog）。容器删除重建不丢数据。
  - 字符集与排序规则由 compose 的 `--character-set-server=utf8mb4 --collation-server=utf8mb4_0900_ai_ci` 固定，时区 `--default-time-zone=+08:00`
  - 数据目录属主为容器内 mysql 用户（uid 999），**不要把宿主机文件直接拷进去**；迁移数据请走逻辑导入（见 §5.1）
- **Redis**：三个节点各用**独立 docker 命名卷**（`redis-data` / `redis-replica-1-data` / `redis-replica-2-data`），`appendonly yes`。
  - **不再用 `./.data/redis` bind mount**：Docker Desktop(Windows) 下，「同一进程刚写出的 RDB 立刻读回」在 bind mount 上语义不成立，副本做全量同步时稳定失败并打 `Failed trying to load the MASTER synchronization DB from disk`（实测踩过，见 `PROBLEM_RESOLUTION.md`）。命名卷挂在虚拟磁盘上，读写语义正常。
  - 各节点数据**互相独立**，不共享目录：主从是网络复制关系，共享磁盘反而会让重启后的角色错乱。
  - 升级不清档：原 `./.data/redis` 里的 AOF 不会被自动迁移，`docker compose up -d` 后主节点从空库开始（Redis 里全是会话/限流/计数这类可重建数据，丢失无业务影响）。若确需保留，先 `docker cp ./.data/redis/. tc-redis-master:/data/` 再重启主节点。
  - 备份：`docker run --rm -v ai-tech-community_redis-data:/d -v "$PWD":/b alpine tar czf /b/redis-data.tgz -C /d .`
- **图片（uploads）**：**不用云 OSS**，直接放服务器本地磁盘的项目根 `./uploads`，bind mount 进容器：
  - backend 的**每个副本**：`./uploads:/app/uploads`（读写，配置项 `UPLOAD_DIR=/app/uploads`）——N 个副本共用同一份宿主机目录，数据结构天然一致，无需副本间同步
  - `tc-frontend` / `tc-frontend-https`：`./uploads:/usr/share/nginx/uploads:ro`（只读，Nginx `location /uploads/` 直出）

  | 项目 | 说明 |
  | --- | --- |
  | 落盘规则 | `./uploads/yyyy/MM/{uuid32}.{ext}`，扩展名仅 `jpg/jpeg/png/webp/gif` |
  | URL 形态 | `/uploads/yyyy/MM/{uuid32}.{ext}`，数据库只存这个相对路径 |
  | 单文件上限 | 5MB（后端 `app.upload.max-size`，Nginx `client_max_body_size 20m` 留余量） |
  | 备份 / 迁移 | 直接拷 `./uploads` 目录即可；`docker compose down -v` **不会**删它（不在卷里） |
  | 手工加图 | 直接把文件拷进 `./uploads/yyyy/MM/`，再在管理端用 `GET /api/admin/upload/list` 就能看到并选用 |

  > 目录权限：容器内后端以非 root 用户运行（`uid=10001(appuser)`、`gid=999`），bind mount 保留宿主机属主。
  > 若从 git / 压缩包恢复 `uploads` 后出现上传失败（后端日志报 `Permission denied`），在服务器上执行
  > `sudo chown -R 10001:999 uploads` 后重试。`uploads/*` 已在 `.gitignore` 里忽略，只提交 `uploads/.gitkeep` 占位。

  **管理页上的图片入口（2026-11-13 起全部由页面控制，无需改库、无需改代码）**：

  | 入口 | 路径 | 说明 |
  | --- | --- | --- |
  | 个人资料头像 | `/admin/profile` | 侧栏「个人资料」；圆形预览 + 「从媒体库选择」+ 手填 URL + 保存 |
  | 项目封面 | `/admin/projects/new`、`/admin/projects/:id/edit` | 单图字段，可从媒体库选或手填外链 |
  | 项目 Gallery | 同上 | 多图字段，支持增删、上移 / 下移调序、多选去重 |
  | 文章封面 | `/admin/articles/new`、`/admin/articles/:id/edit` | 单图字段 |

  - 选图弹窗直接列 `uploads` 目录实盘文件（含运维手工拷入的），支持关键词搜索、分页、当场上传、删除。
  - 删除被引用的图片会被后端拦下（409「该图片仍被引用，无法删除」），先在对应表单里解除引用再删。
  - 前台无图或加载失败时统一显示占位块与「可在管理后台上传」提示，不会出现静默破图。

  > ⚠️ **改了 `V1__baseline.sql` 却发现容器里没生效**：Flyway 只执行**新增**的迁移脚本（`V2__xxx.sql`、`V3__xxx.sql` …）。
  > 直接改 V1 对已迁移过的库不起作用，且 `validate-on-migrate=true` 会因 checksum 不符启动失败：
  > `Validate failed: Migration checksum mismatch for migration version 1`。正确做法是新增 V2 脚本；仅开发期可清库重来（`docker compose down -v` 后重新 `up -d`）。

### 5.1 既有 SQLite 数据迁入 MySQL（一次性）

历史 SQLite 库（`./.data/sqlite/tech_community.db`）里已录入的数据按**逻辑导入**搬进 MySQL，不搬数据文件：

```powershell
# 1) 先让 Flyway 建好空表：空库首启时执行 V1__baseline.sql
docker compose up -d mysql backend
docker compose logs -f backend    # 看到 "Successfully applied 1 migration" 即可 Ctrl+C

# 2) 从 SQLite 逐表导出 CSV（时间列先用 strftime 规整成 yyyy-MM-dd HH:mm:ss）
sqlite3 .data/sqlite/tech_community.db "SELECT id,title,subtitle,description,cover,category,tech_stack,gallery,links,highlight,sort,status,strftime('%Y-%m-%d %H:%M:%S',create_time),strftime('%Y-%m-%d %H:%M:%S',update_time) FROM project" > temp/project.csv

# 3) 导入空表（显式列名、utf8mb4），随后把自增值抬到 MAX(id)+1
Get-Content temp/project.csv | docker compose exec -T mysql mysql --local-infile=1 \
  -uroot -p"$env:MYSQL_ROOT_PASSWORD" --default-character-set=utf8mb4 tech_community
```

> 完整字段清单、逐表命令与验收清单见 [`backend/src/main/resources/db/migration/README.md`](../backend/src/main/resources/db/migration/README.md) §9。
> 导完的库已有数据但没有 `flyway_schema_history`，靠 `baseline-on-migrate=true` + `baseline-version=1` 打基线，**V1 不会重跑**。
> **不要**把 SQLite 的 `CREATE TABLE` 语句导进 MySQL，**不要**手删 `flyway_schema_history`。

数据库版本管理由 **Flyway** 接管（2026-11-17 起，2026-11-24 起脚本改为 MySQL 方言）：空库首次启动执行 `db/migration/V1__baseline.sql` 建表 + 写入 profile / project / article / admin 种子数据；已有业务表的库按 `baseline-on-migrate` + `baseline-version=1` 打基线，**不会重跑 V1、不重启清数据**。执行记录见库内 `flyway_schema_history` 表，`spring.sql.init.mode` 为 `never`（旧的 `db/init.sql` 已删除）。

彻底重置（**会删库**）：

```powershell
docker compose down -v      # -v 同时删掉 ./.data/mysql 数据目录与 Redis 三个命名卷
```
```

---

## 六、健康检查与启动顺序

| 服务 | 健康检查 | 参数 |
| --- | --- | --- |
| mysql | `mysqladmin ping -h 127.0.0.1 -u root -p"$$MYSQL_ROOT_PASSWORD" --silent` | 10s 间隔 / 5s 超时 / 12 次，`start_period 40s`（首次初始化数据目录较慢） |
| redis（主） | `redis-cli ping`（有口令时带 `--no-auth-warning -a`） | 10s 间隔 / 5s 超时 / 10 次重试 |
| redis-replica-1/2 | `info replication` 同时含 `role:slave` **且** `master_link_status:up` | 10s / 5s / 10 次，`start_period 20s` |
| redis-sentinel-1/2 | `sentinel get-master-addr-by-name mymaster` 能返回地址 | 10s / 5s / 10 次，`start_period 15s` |
| backend | `curl -fsS http://127.0.0.1:8080/api/profile` | 15s / 5s / 5 次，`start_period 60s`（Spring 冷启动慢，避免被误判失败） |
| frontend | `wget -q -O /dev/null http://127.0.0.1/healthz` | 15s / 3s / 5 次 |

启动依赖链：`mysql(healthy) + redis 主(healthy) → redis-replica-1/2(healthy) + sentinel-1/2(healthy) → backend(healthy) → frontend`。mysql 未 healthy 时 backend 不启动，避免 Flyway 连不上库直接崩、进重启循环；后端也等哨兵组就绪后才起，否则 Lettuce 首次建连找不到哨兵会直接抛异常把 Spring 启动打断。前端不会在后端冷启动时把 502 吐给用户。

> **副本探针为什么不用 `ping`**：从节点 `ping` 通只说明进程活着，`master_link_status:down` 时读到的是旧数据。所以从节点健康 = `role:slave` 且链接 up，避免「容器 healthy 但数据是脏的」。

> 后端探针选 `/api/profile` 而不是 actuator：项目未引入 `spring-boot-starter-actuator`，而 `/api/profile` 是公开只读接口，能真实反映「DB 已连通 + SQL 可执行」。

### 6.1 后端多副本运行（水平扩展第二步 · Task-E022）

后端在 Task-E021 之后已经无状态：数据库连接走 MySQL、会话与三级限流状态全在 Redis、上传文件走宿主机 `./uploads` 共享目录。因此可以直接把 `backend` 复制成 N 个副本。

```powershell
cd D:\项目\AI-Tech-Community

# 1) 先单实例起一遍：让 Flyway 独占完成表结构迁移（多副本同时首启会争抢 DDL）
docker compose up -d --build
docker compose logs -f backend        # 看到 Flyway 迁移完成、健康检查 healthy 再继续

# 2) 拉起多副本（Nginx 自动把 /api 流量分摊到各副本）
docker compose up -d --scale backend=3

# 3) 确认副本都在跑（容器名为 ai-tech-community-backend-1/-2/-3）
docker compose ps

# 4) 回退单实例（随时可退，无需改任何配置）
docker compose up -d --scale backend=1
```

为让 `--scale` 真正生效，本轮做了三处改动，缺一不可：

| 改动 | 位置 | 不改会怎样 |
| --- | --- | --- |
| 去掉 `container_name: tc-backend` | `docker-compose.yml` | compose 直接拒绝扩容：`can't scale a service with container_name` |
| `ports: 127.0.0.1:8080` → `expose: 8080` | `docker-compose.yml` | 第 2 个副本绑同一宿主机端口失败：`port is already allocated`，只剩 1 个副本在跑 |
| `upstream backend_upstream` → `resolver 127.0.0.11` + `set $backend_pool` + 变量 `proxy_pass` | `frontend/nginx.conf`、`frontend/nginx-https.conf` | 最隐蔽的一种：能扩容、全部 healthy，但 nginx 只在启动时解析一次服务名、只拿到一个 IP，**3 个副本里只有 1 个吃流量**，另外 2 个空转 |

关于第三点的取舍：改用变量 `proxy_pass` 后，nginx 每次请求按 DNS 结果重新选副本（`valid=10s`），代价是**无法复用 `upstream` 块的 `keepalive` 连接池与 `proxy_next_upstream` 重试**：
- 普通 `/api/*` 请求每个都新开一条到副本的连接。本机/同交换机场景 RTT 亚毫秒级，实测成本可忽略；若将来 QPS 上到需要连接复用的量级，再换 DNS 动态 `upstream` 方案。
- 某个副本刚挂掉时，DNS 缓存期内（≤10 秒）会有一小批请求收到 502，10 秒后 nginx 自动不再解析到该 IP。需要零 502 就要引入主动健康检查（`max_fails` / 第三方模块），本轮不做。

容量与约束：

| 项 | 说明 |
| --- | --- |
| DB 连接 | 副本数 × `DB_POOL_MAX_SIZE` < MySQL `max_connections`（默认 151，留 10 给运维）。默认池 20 → 最多 7 副本；10 副本请把池降到 10 |
| 会话 / 限流 | 全在 Redis（`ai:chat:ctx:*`、`ai:chat:lock:*`、`ai:chat:quota:*`、`ai:chat:budget:*`），副本之间天然共享，L3 全站日预算跨副本计数准确 |
| 上传图片 | 所有副本挂同一个宿主机目录 `./uploads`，谁上传的图另一副本都能读到；`/uploads/*` 由 frontend 直出，不经过后端 |
| SSE | 一次请求由 nginx 固定转发到某一个副本（不轮询中途切换），该副本内完成整个流式；心跳与 `[DONE]` 帧序不受副本数影响 |
| JVM 内存 | 每个副本各自一套 JVM（`-XX:MaxRAMPercentage=70`），N 个副本 = N 份堆，注意宿主机内存预算 |

验收清单（多副本专项）：

```powershell
# ① 副本数对不对
docker compose ps | Select-String backend

# ② 各副本自身健康（--index 指定副本序号）
1..3 | ForEach-Object { docker compose exec --index $_ backend curl -s -o NUL -w "副本$_ HTTP %{http_code}`n" http://127.0.0.1:8080/api/profile }

# ③ 经 Nginx 连续打 30 次，看流量是否分散（日志里出现 backend-1/2/3 三种前缀）
1..30 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code}`n" http://localhost:8082/api/profile }
docker compose logs --tail=40 backend

# ④ SSE 跨副本不断流：多次提问，确认每次都能收到 [DONE]
#    浏览器打开 http://localhost:8082/ai 连续提问 5 次即可

# ⑤ 限流仍然生效（L1 5 秒 1 次，连发两次应看到 42902）
```

**运行期实测（2026-11-26，Docker Desktop 4.87.0 / Engine 29.7.2，linux/amd64）**

- **副本起来且都健康**：`docker compose up -d --build --force-recreate backend frontend` 后 `up -d --scale backend=3 --no-recreate`，`ai-tech-community-backend-1/-2/-3` 全部 `Up (healthy)`；`docker compose ps` 里 backend 端口列为 `8080/tcp`（未发布到宿主机，只剩 nginx 一个入口）。
- **流量真的分散**：经 nginx（`127.0.0.1:8082`）连打 30 次 `GET /api/profile`，30/30 均 200；按临时开启的 `$upstream_addr` 日志统计为 backend-1 = 9、backend-2 = 11、backend-3 = 10（`172.18.0.3` / `.7` / `.6`）。该日志只是容器内临时改动，验证后 `--force-recreate --no-deps frontend` 已还原成镜像原配置。
- **SSE 跨副本不断流**：`POST /api/ai/chat` 返回 `Content-Type: text/event-stream`、`X-Accel-Buffering: no`，帧序 `sessionId → content → references → [DONE]` 完整收齐；当前未配 LLM key，内容走 `FALLBACK_REPLY` 兜底，链路本身（含 15s 心跳位）不受副本数影响。
- **跨副本限流仍准确**：同一 `X-Forwarded-For` 先打 backend-1 得 200（SSE 完整），紧接着打 backend-2、backend-3，均返回 `{"code":42902,"message":"提问太快了，请 5 秒后再试"}` —— 三级限流键在 Redis，与落到哪个实例无关。
- **共享上传卷**：在 backend-1 写入 `/app/uploads/e022_probe.txt`，backend-2/3 读到同一内容；`GET /uploads/e022_probe.txt` 经 nginx 返回 200。探针文件已删除。

仍待补：多副本同时首启时的 Flyway 并发迁移、副本故障窗口内的少量 502（见下「已知遗留」）。

已知遗留（本轮明确不做）：
- Flyway 多副本并发迁移：目前靠「先单实例起一次」的人工约定规避，未做分布式迁移锁前置检查
- 日志仍是各副本独立 stdout，未接集中式日志；跨副本排查用 `docker compose logs -f backend`（带容器名前缀）
- 未做副本故障的主动健康摘除（见上文 `proxy_next_upstream` 取舍）

### 6.2 Redis Sentinel 主从高可用（水平扩展第三步 · Task-E023）

第二步之后链路里只剩 Redis 一处单点：它挂了，会话上下文丢失、三级限流失效、PV 统计停止，虽然代码里都是「降级放行」不至于白屏，但已经不是「高可用」。本轮把它换成 **1 主 + 2 从 + 2 哨兵**。

| 角色 | 服务名 / 容器名 | 说明 |
| --- | --- | --- |
| 主 | `redis` / `tc-redis-master` | 唯一可写节点。**服务名仍叫 `redis`**，保证「只起一个 Redis」的本地开发路径不变 |
| 从 ×2 | `redis-replica-1/2` | 只读副本，`replicaof redis 6379`，可被哨兵提升为主 |
| 哨兵 ×2 | `redis-sentinel-1/2` | `quorum=2`：两哨兵都判定主不可达才做客观下线，避免单哨兵网络抖动误切主 |

为什么是 2 哨兵而不是 3：哨兵的 quorum 是「判客观下线需要几个哨兵同意」，而**执行 failover 还需要多数派授权**（`majority = N/2 + 1`）。2 哨兵时 majority=2，两个全同意才切，本机单宿主场景够用，且省一个容器。**生产上多机部署请改成 3 哨兵**（分到 3 台机器），否则一台机器整机故障就带走了两个哨兵，无人能完成切换。

```powershell
# 只看当前主是谁（这是排查 Redis 一切问题的第一条命令）
docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel get-master-addr-by-name mymaster

# 三节点各自角色与复制状态
docker exec tc-redis-master    redis-cli info replication | Select-String "role|connected_slaves"
docker exec tc-redis-replica-1 redis-cli info replication | Select-String "role|master_host|master_link_status"
docker exec tc-redis-replica-2 redis-cli info replication | Select-String "role|master_host|master_link_status"

# 哨兵眼里有几个从、几个同伴
docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel replicas mymaster
docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel sentinels mymaster

# 主动演练一次故障转移（不改任何配置，纯运行时动作）
docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel failover mymaster
```

**后端如何跟随新主**：`application.yml` 的 `spring.data.redis` 增加了 `sentinel.master` / `sentinel.nodes`，值分别来自 `REDIS_SENTINEL_MASTER` 与 `REDIS_SENTINEL_NODES`。Lettuce 会向哨兵订阅 `+switch-master` 事件，主挂了自动重建到新主的连接池，**应用无需重启、Nginx 无感知**。变量为空时回落成原来的单机直连 `REDIS_HOST:REDIS_PORT`，IDE 本地跑后端不受影响。

**重启语义（重要，容易踩）**：
- Redis 节点的启动命令是**声明式**的：主节点无 `--replicaof`（重启即为主），从节点带 `--replicaof redis 6379`（重启即为从）。因此**整组重启后拓扑自动回到「`redis` 为主、两个 replica 为从」的初始布局**，不需要人工干预。
- 但 **failover 之后**，角色是漂移的（比如原 replica-1 成了主）。此时**不要只重启单个 Redis 节点**——单独重启 replica-1 会让它变回从、去跟一个同样是从的 `redis`，短暂出现「两个从互相复制、没有主」，靠哨兵 60s 内再做一次 failover 自愈。
- 正确姿势：failover 后需要重启时，**整组一起重建**，回到初始布局最简单：
  ```powershell
  docker compose up -d --force-recreate redis redis-replica-1 redis-replica-2 redis-sentinel-1 redis-sentinel-2
  ```
- 哨兵自己的状态文件写在容器内 `/tmp/sentinel.conf`（failover 后需重写），**容器重建即丢**，重建后重新按 `redis:6379` 发现主节点。这是刻意的取舍：单机 compose 下容器 IP 会变，持久化一份带旧 IP 的哨兵配置反而会让它去追一个不存在的地址，不如每次重建干净。

**为什么不用 bind mount 存 Redis 数据**：副本首次全量同步时，主节点会把 RDB 写到磁盘再让副本加载。Docker Desktop(Windows) 的 bind mount 上「刚写出的文件立刻读回」不成立，副本会稳定报 `Failed trying to load the MASTER synchronization DB from disk` 并无限重连（本轮实测踩过，详见 `PROBLEM_RESOLUTION.md`）。改用命名卷后一次通过。

已知遗留（哨兵相关）：
- 单机 compose 只解决**进程级**高可用，不解决宿主机级：宿主机关机/重启，整组一起起来，期间不可用
- 未做哨兵配置持久化（见上「重启语义」），多机部署时应改为 3 哨兵 + 配置文件落宿主目录
- 未接 Redis 主从延迟监控：`INFO replication` 的 `master_repl_offset` 差值目前靠人工看，量大后再接 Prometheus
---

## 七、Nginx 关键点

1. **SSE（`/api/ai/chat`）**：`proxy_buffering off` + `proxy_cache off` + `chunked_transfer_encoding on` + `X-Accel-Buffering: no` + `proxy_read_timeout 300s`。任一项缺失，流式就会「攒够一坨再吐」或直接超时断开。
2. **`/index.html` 禁缓存**：入口 HTML 带 `no-store`，避免发版后用户仍加载旧 index、引用已被删掉的 hash 资源导致白屏。`/assets/` 则相反，文件名带 content hash，给 30 天 `immutable`。
3. **SPA 回退**：`try_files $uri $uri/ /index.html`，保证直接刷新 `/projects/1`、`/blog/xxx` 这类前端路由不 404。
4. **副本发现**：`resolver 127.0.0.11 valid=10s ipv6=off;` + `set $backend_pool backend:8080;`，两处 `proxy_pass` 都写 `http://$backend_pool`。**不要把 `backend:8080` 写成字面量域名**——那样 nginx 只在启动时解析一次、只拿到一个副本 IP，扩容后大部分副本空转（详见 §6.1）。`127.0.0.11` 是 Docker 内置 DNS，只在容器内有效，本机直接跑 nginx 校验时该行会解析失败但不影响 `-t` 语法检查。

改完配置后校验语法：

```powershell
docker compose exec frontend nginx -t
docker compose exec frontend nginx -s reload
```

---

## 八、常用运维

```powershell
docker compose ps                       # 状态
docker compose logs -f --tail=100 backend
docker compose restart backend
docker compose up -d --build backend    # 只重建后端
docker compose down                     # 停全部，保留数据
docker stats                            # 资源占用
docker compose config                   # 校验 compose 与 .env 插值
```

只想起本地开发用的 Redis（后端用 IDE / `java -jar` 跑时）：`docker compose up -d redis`。服务名就是 `redis`，只起主节点一个容器，不拉从节点与哨兵；本机后端用 `REDIS_SENTINEL_NODES` 留空直连 `127.0.0.1:${REDIS_HOST_PORT:-6380}` 即可。想连整套主从哨兵做本地演练再执行 `docker compose up -d redis redis-replica-1 redis-replica-2 redis-sentinel-1 redis-sentinel-2`。

---

## 九、排障

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `docker compose build` 报 `failed to connect to the docker API at npipe://.../dockerDesktopLinuxEngine` | Docker Desktop 引擎没起来（多为 WSL2 内核缺失） | `wsl --update` 后重启，再启动 Docker Desktop 并确认左下角 Engine running |
| 访问 8082 返回 502 | backend 未 healthy 或已崩溃 | `docker compose logs --tail=100 backend`；确认 `/api/profile` 能通 |
| AI 对话没有流式效果，整段一次性出现 | Nginx 缓冲未关 | 确认 `location = /api/ai/chat` 段未被后续 `location /api/` 覆盖（nginx 取最长前缀，`= /api/ai/chat` 精确匹配优先） |
| 后端启动报 `Communications link failure` / `Connection refused` | mysql 还没起来或没 healthy | `docker compose ps` 看 mysql 状态；`docker compose logs --tail=100 mysql`；确认 backend 的 `MYSQL_HOST=mysql`（不是 127.0.0.1） |
| 后端启动报 `Access denied for user 'tech_community'@'...'` | `.env` 的 `MYSQL_PASSWORD` 与库里已初始化的口令不一致（口令只在**首次建数据目录**时生效） | 改回首次启动时的口令，或 `docker compose down -v` 清盘重建（**会丢数据**，先备份） |
| 后端启动报 `Unknown database 'tech_community'` | `MYSQL_DATABASE` 与建库时不一致 | 改回 `.env` 中的库名；compose 的 `MYSQL_DATABASE` 只在首次初始化生效 |
| 报 `No database found to handle jdbc:mysql://...` | 缺失 `flyway-mysql` 模块（MySQL 支持不在 `flyway-core` 内） | `pom.xml` 显式引入 `org.flywaydb:flyway-mysql`（版本走 BOM） |
| 报 `Found non-empty schema(s) "tech_community" without schema history table` | 库里已有表但无 `flyway_schema_history`（手工导入过数据） | 确认 `spring.flyway.baseline-on-migrate=true` + `baseline-version=1`；V1 会被登记为 baseline 而不执行 |
| 报 `Migration checksum mismatch for migration version 1` | 迁移过的库被改了 `V1__baseline.sql` | 新增 V2 脚本，或开发期 `down -v` 清库重来 |
| 改完 `.env` 不生效 | compose 只在 `up` 时插值 | `docker compose up -d --force-recreate backend` |
| 管理页存过 LLM key 后 AI 突然「未就绪」 | 更换了 `CONFIG_SECRET`，旧密文解不开 | 用原 `CONFIG_SECRET` 重启，或在管理页重新录入 key |
| `--profile https` 启动后 frontend-https 反复重启 | 缺 `certs/fullchain.pem` / `privkey.pem`，nginx 启动即失败 | 按 §10.1 生成证书；确认挂载路径为 `/etc/nginx/certs` |
| 设置 `REDIS_PASSWORD` 后后端报 `NOAUTH Authentication required` | Redis 已启用口令但后端未拿到同名变量 | `docker compose config` 确认 backend 的 `REDIS_PASSWORD` 已插值，`--force-recreate` 后端 |
| 后端启动报 `ERR Unknown sentinel master name` | `REDIS_SENTINEL_MASTER` 与哨兵的 `sentinel monitor <name>` 不一致（哨兵侧名字来自 compose 同一变量，通常是被 `.env` 单独覆盖了后端侧） | 统一 `.env` 的 `REDIS_SENTINEL_MASTER`，`--force-recreate` 哨兵与后端 |
| 后端启动报 `Unable to connect to Redis` / `RedisConnectionFailureException` | 哨兵未就绪或 `REDIS_SENTINEL_NODES` 里的主机名解析不到 | `docker compose ps` 确认两个哨兵 healthy；`docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel get-master-addr-by-name mymaster` 必须返回地址 |
| `redis-replica-1/2` 一直 `Up (unhealthy)`，日志刷 `Failed trying to load the MASTER synchronization DB from disk` | 主节点数据目录在 bind mount 上，同步 RDB 写完读不回（Docker Desktop/Windows 语义问题） | 确认三个 Redis 节点都用**命名卷**（`redis-data` / `redis-replica-*-data`），不是 `./.data/redis`；改完 `docker compose up -d --force-recreate` |
| `info replication` 里 `master_link_status:down` 长期不恢复 | 主节点有口令而从节点 `--masterauth` 没跟上，或主节点数据目录残留旧 AOF | 先核对 `REDIS_PASSWORD` 是否被 `.env` 改成新值（三处必须同值）；再 `docker compose down` 后重建从节点数据卷 |
| `docker compose up` 报 `Bind for 127.0.0.1:6380 failed: port is already allocated` | 宿主机 6380 已被占用（或 `.env` 的 `REDIS_HOST_PORT` 与别的服务撞车） | 改 `.env` 的 `REDIS_HOST_PORT`；该端口只用于宿主机调试，容器内部通信不依赖它 |
| 哨兵显示主节点地址是一个已经失效的容器 IP | 只重启了部分 Redis 节点，角色漂移且哨兵记着旧地址 | 整组重建：`docker compose up -d --force-recreate redis redis-replica-1 redis-replica-2 redis-sentinel-1 redis-sentinel-2`（见 §6.2「重启语义」） |
| 本地 `npm run dev` 调接口报 CORS 错误 | `CORS_ALLOWED_ORIGINS` 未包含 `http://localhost:5173` | 在 `.env` 或启动参数中补上该来源；确认不要填 `*`（会被丢弃） |

---

## 十、HTTPS 与安全加固（Task-E019）

上线前补齐的三项硬性缺口，默认 `docker compose up -d` 的行为完全不变（仍是纯 HTTP），只有显式启用时才生效。

### 10.1 HTTPS + HSTS（可选 profile）

1. **准备证书**（约定 `certs/fullchain.pem` + `certs/privkey.pem`，目录与 `.pem` 均已在 `.gitignore` 中排除，**证书永不入库**）：

```powershell
mkdir certs
# 自签（本地/内网验证用，浏览器会报不受信任）
openssl req -x509 -nodes -newkey rsa:2048 -days 365 `
  -keyout certs/privkey.pem -out certs/fullchain.pem `
  -subj "/CN=localhost"

# 公网：用 certbot 签发后把 fullchain.pem / privkey.pem 复制进 certs/
```

2. **启动**：

```powershell
docker compose --profile https up -d --build
```

3. **生效内容**：

| 项 | 配置 |
| --- | --- |
| 80 端口 | 除 `/healthz`（容器探针用，直出 200）外，全部 `301` 跳 `https://$host$request_uri` |
| 443 端口 | `TLSv1.2 TLSv1.3` + 现代 ECDHE 套件 + `shared:SSL:10m` 会话缓存，`ssl_session_tickets off` |
| HSTS | `Strict-Transport-Security: max-age=31536000; includeSubDomains`（各 location 单独声明，避免 `add_header` 继承被覆盖） |
| 其他安全头 | `X-Content-Type-Options: nosniff`、`X-Frame-Options: SAMEORIGIN`、`Referrer-Policy: strict-origin-when-cross-origin`、`Permissions-Policy` 关闭 camera/microphone/geolocation |

4. **注意**：`nginx-https.conf` 里 SSE 免缓冲三件套、`/api/` 反代、`/assets/` 长缓存、`index.html` no-store、SPA 回退与 HTTP 版完全一致，改其中一处时**两个文件都要改**。

### 10.2 Redis 认证

`.env` 中设置 `REDIS_PASSWORD`（`openssl rand -base64 32`）后整组重建：

```powershell
docker compose up -d --force-recreate redis redis-replica-1 redis-replica-2 redis-sentinel-1 redis-sentinel-2 backend
```

口令在**四个地方**同步生效，缺任意一处都会出问题：

| 位置 | 生效方式 | 漏配的表现 |
| --- | --- | --- |
| 主节点 | `redis-server --appendonly yes --requirepass <pwd>`（`sh -c` 分支判断，空则不带该参数） | 口令配了但主节点没带 → 哨兵 `auth-pass` 认证失败，永远发现不了主 |
| 从节点 | `--requirepass <pwd>` + `--masterauth <pwd>` | 缺 `masterauth` → `master_link_status:down`，复制中断 |
| 哨兵 | `sentinel auth-pass <master> <pwd>`（口令非空时才写） | 缺该项 → 哨兵 ping 主节点被拒，判成下线并误切主 |
| 后端 | `REDIS_PASSWORD` 注入 Lettuce | 报 `NOAUTH Authentication required` |

其他要点：
- 各节点 healthcheck 同步适配（`redis-cli --no-auth-warning -a <pwd> ...`），不会因认证失败被误判不健康。
- 主节点端口只绑 `127.0.0.1:${REDIS_HOST_PORT:-6380}`；从节点与哨兵**完全不发布宿主机端口**，即使口令泄露也没有公网入口。
- 哨兵本身没有 ACL 体系（Redis 6 的 ACL 不覆盖 Sentinel 命令），这也是不给它开宿主机端口的原因。

### 10.3 CORS 白名单

后端 `WebConfig` 已移除 `allowedOriginPatterns("*")`，改为精确来源白名单：

- 来源取自 `app.cors.allowed-origins`（环境变量 `CORS_ALLOWED_ORIGINS`），逗号分隔，尾斜杠自动去掉。
- **含 `*` 或非 `http(s)://` 开头的条目会被丢弃并打 WARN**，不会因为误配置重新放大攻击面。
- 白名单为空 → 完全不注册 CORS 映射（不打 `Access-Control-Allow-Origin`），同源部署的线上站点不受影响。
- 生产为同源部署（Nginx 反代 `/api`），浏览器不触发跨域，因此**生产环境建议直接留空**，只在本地前后端分离开发时配置 `http://localhost:5173`。
- **注意两处默认值的差异（排查时容易误判）**：`application.yml` 的内联默认值是本地四来源（5173 / 8082 各两个），而 compose 会以 `${CORS_ALLOWED_ORIGINS:-}` 把空值透传进容器 —— 因此**容器部署时后端日志出现「不开放任何跨域来源」的 WARN 是预期行为**，不是配置丢失。启动日志 `CORS 白名单已生效，允许来源 N 个：[...]` 可直接确认最终生效值。

### 10.4 上线前安全自检清单

- [ ] `.env` 中 `JWT_SECRET`、`CONFIG_SECRET`、`REDIS_PASSWORD` 均为随机强口令，且 `.env` 未入库
- [ ] 使用 `--profile https` 启动，浏览器确认 301 跳转、HSTS 头、证书链有效
- [ ] 后端返回头中 `Access-Control-Allow-Origin` 只出现真实来源（或不出现）
- [ ] `docker compose ps` 八组服务（frontend / backend×N / redis×3 / sentinel×2 / mysql）均 healthy，`redis-replica-*` 的探针是 `master_link_status:up` 而非仅 `ping`
- [ ] `grep -r "sk-" frontend/dist` 与后端日志均零命中
- [ ] 生产 profile 下两条链路都要验：经 nginx 访问返回 404 + `Not Found` 纯文本（nginx 层拦截），直连后端 8080 返回业务 404 JSON（springdoc 层关闭）。注意直连时 **HTTP 状态码仍是 200** —— 全局异常处理器会把未匹配路由包成统一响应体，判定以**响应体**为准

---

## 十一、本机验证记录

### 11.1 2026-11-08 / 11-12（SQLite 时代，历史记录）

> 以下为持久层迁移**之前**的实测记录，保留原样备查；其中「空库自动建表」指的是 SQLite 单文件库，现已不适用。

| 项 | 结果 |
| --- | --- |
| `docker compose config` 语法与 `.env` 插值 | ✅ 通过（exit 0），三服务与健康检查、依赖条件解析正常 |
| 后端产物构建 `mvn clean package -DskipTests` | ✅ BUILD SUCCESS（18.0s，`target/tech-community-backend.jar` 79.7 MB，与 Dockerfile 中拷贝路径一致） |
| **容器等价启动**（历史·SQLite；显式注入 `SQLITE_PATH` / `REDIS_HOST` / `TZ` / `JAVA_OPTS`，等价 Dockerfile ENTRYPOINT） | ✅ 空库自动建表 + 种子写入；`GET /api/profile` 200、`GET /api/articles?page=1` 200；`/api/profile` 可作为 healthcheck 端点 |
| 前端产物 | ✅ `frontend/dist`（index.html + assets）已就绪，与 Nginx `root` 对应 |
| 镜像构建 / 容器全链路（历史·SQLite） | ✅ 通过（2026-11-12 复跑）：`docker compose build` backend / frontend 均 Built；`up -d` 后 `tc-frontend` / `tc-backend` / `tc-redis` 三服务 healthy；经 Nginx 反代 `/api/profile`、`/api/projects`、`/api/articles`、`/api/stats/overview`、`/healthz` 全 200，SPA 回退与非命中路由 200；`/api/ai/chat` SSE 为 `chunked` + `X-Accel-Buffering: no` + 多帧分片 + `[DONE]`；Redis 探针键与 SQLite 库文件在 `restart` 后均保留 |
| `nginx -t` 校验 | ✅ 通过：`docker exec tc-frontend nginx -t` → `syntax is ok` / `test is successful`；HTTPS 实例 `tc-frontend-https` 同 |
| HTTPS 端到端（`--profile https`） | ✅ 通过：`tc-frontend-https` healthy，宿主 `443→443` + `8083→80`；8083 对 `/` 返回 `301 → https://127.0.0.1/`、对 `/healthz` 直出 200；443 首页 200 且 `Strict-Transport-Security: max-age=31536000; includeSubDomains` 与 `nosniff` / `SAMEORIGIN` / `strict-origin-when-cross-origin` / `Permissions-Policy` 齐全；`/api/profile` 反代 200（1156 B）；TLSv1.2 与 TLSv1.3 握手均成功 |
| CORS 白名单生效性 | ✅ 通过：`CORS_ALLOWED_ORIGINS` 为空时，带 `Origin: https://evil.example.com` 的预检返回 403 且响应无 `Access-Control-Allow-Origin` |
| 静态资源缓存头 | ✅ 通过：首页 `Cache-Control: no-cache, no-store, must-revalidate`（单次）、`/assets/*` 为 `public, max-age=2592000, immutable`，HTTP / HTTPS 两侧一致 |

> HTTPS 实例的 HTTP 入口使用独立变量 `HTTPS_WEB_PORT`（默认 `8083`），不复用 `WEB_PORT`，因此 `docker compose --profile https up -d` 可与默认前端（8082）并存，便于逐路径对照验收。


### 11.2 2026-11-24 持久层迁 MySQL（本机只做静态与单元级验证）

| 项 | 结果 |
| --- | --- |
| `docker compose config`（默认与 `--profile https`） | ✅ 通过（exit 0）：四个服务、mysql 健康检查、`depends_on: service_healthy`、数据卷与 `.env` 插值均正确解析 |
| 后端构建与测试 `mvn -B clean verify` | ✅ BUILD SUCCESS：34 个测试全部通过；契约测试改用 H2 内存库（`MODE=MySQL`）跑 Flyway，`flyway_schema_history` 正常建立并执行 V1 |
| `V1__baseline.sql` 在 MySQL 兼容模式下的可执行性 | ✅ 通过：7 张表 + 12 条 DDL/种子语句全部执行成功（H2 `RUNSCRIPT`，`MODE=MySQL`） |
| 容器实测（`docker compose up` + MySQL 真实读写） | ⏸ 未做：本机 Docker 引擎不可用，且按任务约束不得启动本机 MySQL 84 服务。**首次上线前需在目标机执行 `docker compose up -d` 并核对 backend 日志中 Flyway 的 `Successfully applied 1 migration`** |

> 迁移后首次运行前请确认：`.env` 已填 `MYSQL_PASSWORD` / `MYSQL_ROOT_PASSWORD`；若从旧 SQLite 库带数据过来，按 §5.1 逻辑导入后再启动 backend。
### 11.3 2026-11-26 Redis Sentinel 主从（本机实测通过）

| 项 | 结果 |
| --- | --- |
| `docker compose config`（默认与 `--profile https`） | ✅ exit 0：八组服务、哨兵 `sentinel monitor` 与 `auth-pass` 条件分支、三个数据卷、健康检查依赖链均正确解析 |
| 主从复制建立 | ✅ 主节点 `role:master` + `connected_slaves:2`，两从 `state=online`、`lag=0`，`master_repl_offset` 三节点一致（实测 101683） |
| 哨兵发现 | ✅ 两哨兵 `sentinel get-master-addr-by-name mymaster` 返回同一地址；互认为同伴，各看到 2 个从节点 |
| 故障转移演练 | ✅ `sentinel failover mymaster` 返回 OK，30 秒内完成：主从 `172.18.0.9` 切到 `172.18.0.6`；两从自动 `replicaof` 到新主，`master_link_status:up` |
| 后端自动跟随 | ✅ 切换后经 nginx 打 `/api/test/redis` 连续 3 次均 200（`{"code":200,"message":"ok","data":{"connected":true,"set":"test:ping","get":"pong"}}`），**后端未重启**；新主上可见 2 条 Lettuce（6.3.2.RELEASE）连接 |
| 数据卷选型（踩坑复现） | ⚠️ 首次用 `./.data/redis` bind mount 时两从持续 `unhealthy`，日志 `Failed trying to load the MASTER synchronization DB from disk` + 无限重连；改命名卷后重建，两从保持 `healthy`、`master_link_status:up` |
| `REDIS_PASSWORD` 非空分支 | ⏸ 未实测：本轮 `.env` 中 `REDIS_PASSWORD` 为空，`requirepass` / `masterauth` / `sentinel auth-pass` 四处口令同步仅做了 `docker compose config` 层面的插值校验。首次带口令上线前须复跑本表前五行 |
| 8 小时稳定性 | ⏸ 未做（本机只做短时验证） |
| 压测 / 主从延迟观测 | ⏸ 未做 |

> 演练后拓扑一度处于 **failover 漂移状态**（主 = 原 replica-1，`172.18.0.6`），这是演练的正常结果，不是故障。**2026-11-26 整栈冷启动后已自动回归初始布局**（主 = `redis`，`172.18.0.2`），见 §11.4：哨兵配置随容器重建重新生成，主节点身份回到 `redis` 服务，从节点 `master_host` 记录的是服务名 `redis` 而非 IP，故 IP 漂移不影响收敛。

### 11.4 2026-11-26 整栈冷启动 + 链路冒烟（A/B 两档，本机实测通过）

> 本拓扑自建立起只做过增量重启（`restart` / 单容器重建），**整栈 `down` 后再 `up` 从未验证**。本节补上该缺口，确认状态外移后「关掉再一键起来还是好的」。

**A 档 · 链路冒烟（不停服）**

| 探测路径 | 结果 | 判定 |
| --- | --- | --- |
| `GET /healthz` | 200，body `ok` | ✅ 直出正常 |
| `GET /api/profile` | 200 | ✅ 反代正常 |
| `GET /api/articles?page=1` | 200 | ✅ 分页正常 |
| `GET /api/projects` | 200 | ✅ |
| `GET /`、`/projects`、`/blog`、`/admin/login` | 200 | ✅ SPA 回退正常 |
| `GET /api/test/redis` | 200，`connected:true` / `set:test:ping` / `get:pong` | ✅ 经哨兵寻址读写正常 |
| `GET /api/articles/999999` | **HTTP 200 + 业务码 404**「文章不存在」 | ✅ 符合「HTTP 200 + JSON 业务码」规范 |
| `GET /api/admin/stats/overview`（无 token） | HTTP 200 + 业务码 401「未登录」 | ✅ 鉴权拦截生效 |
| `POST /api/ai/chat`（SSE） | `Content-Type: text/event-stream`、`Transfer-Encoding: chunked`、`X-Accel-Buffering: no`；首帧回 `sessionId` → 多帧 `content` 分片 → 末帧 `[DONE]` | ✅ 帧结构与真流式头齐全；因 `apiKeyConfigured=false` 走**降级话术分支**，非真实模型流式 |

> **口径勘误**：`/api/stats/overview` 并非公开接口 —— 公开统计只有 `POST /api/stats/pv`（`GET` 返回 405），`overview` 位于 `/api/admin/stats/overview` 且需 JWT。历史记录里把 `/api/stats/overview` 当作公开路径验收属于记错，以本节为准。

**B 档 · 整栈冷启动（`down` 保卷 → `up -d`）**

| 项 | 结果 |
| --- | --- |
| `docker compose down`（不带 `-v`） | 4.6s 完成，10 个容器全部移除；4 个命名卷（`redis-data` / `redis-replica-1-data` / `redis-replica-2-data` / `tc-sqlite`）与 bind mount `./.data/mysql` 全部保留 |
| `docker compose up -d` 基础链路 | 31s 就绪，启动顺序符合 `depends_on: service_healthy` 链：`mysql` + `redis` 主 healthy → `redis-replica-1/2` + `redis-sentinel-1/2` healthy → `backend` healthy → `frontend` |
| 主节点回归 | ✅ 回到 `redis` 服务（`172.18.0.2`），`role:master`、`connected_slaves:2` |
| 从节点重连 | ✅ 两从 `master_host: redis`（服务名，非硬编码 IP）、`master_link_status:up`、`master_last_io_seconds_ago:1` |
| 哨兵收敛 | ✅ 两哨兵 `get-master-addr-by-name mymaster` 均返回 `172.18.0.2:6379`，各识别到 2 个从节点 |
| 数据持久化 | ✅ Redis 探针键 `smoke:coldstart=probe-v1` 还在；MySQL `tech_community` 库 8 张表完好 |
| 链路复测 | ✅ 7 条路径（`/healthz`、`/api/profile`、`/api/articles`、`/api/projects`、`/`、`/blog`、`/api/test/redis`）全部 200 |
| 副本数口径 | ⚠️ 裸 `up -d` 只起 **8 个容器**（`backend` 1 副本）—— compose 未声明 `deploy.replicas`，副本数靠 `--scale` 显式指定（README「横向扩容」已写明）。要 10 容器须 `docker compose up -d --scale backend=3` |
| 扩容后验收 | ✅ `--scale backend=3` 补跑 14.5s，10 个容器全 `Up (healthy)`；经 Nginx 连打 `/api/test/redis` 6 次全 200（`connected:true`），说明三个副本各自都能经哨兵找到主 |
| 冷启动后 SSE | ✅ 帧数 5、首帧 `sessionId`、末帧含 `[DONE]`，与冷启动前一致 |
| 日志扫描（`--since 15m`） | ✅ ERROR 1 条 = 预期的「未配置 llm.api-key，走兜底话术」；WARN 9 条 = 预期的「CORS 白名单为空」「LLM 未启用」，无异常堆栈 |

> **结论**：状态外移（MySQL + Redis）与副本发现（Nginx `resolver` + 变量 `proxy_pass`）在整栈冷启动下均自愈，无硬编码 IP 残留。**主机级故障仍是全站不可用** —— 这属于第四步（编排切 Swarm / K8s）的范畴，单机 compose 内无法解决。

---

## 十二、容器编排（Docker Swarm）与水平扩展第四步

### 12.1 目标与边界

| 项 | 说明 |
| --- | --- |
| 目标 | 把生产编排从「单机 `docker compose`」切到 `docker stack deploy`，由 Swarm 接管副本数、健康驱动重启与滚动更新 |
| 代码零改动 | 后端 / 前端代码、Flyway 迁移、Nginx 配置均不改；只新增部署描述文件 `docker-stack.yml` |
| 单节点局限 | 当前 Swarm 为**单节点**（1 manager、0 worker）。已解决的是**进程级**容灾（容器崩溃自愈、副本补位、滚动发布不中断），**主机级故障仍是全站不可用**，跨主机需再加 worker 节点与共享存储 |
| 与第四步的关系 | 水平扩展四步：①MySQL ②后端多副本 ③Redis 哨兵 ④编排切 Swarm / K8s。本节完成 ④ 的 Swarm 分支；K8s 分支未做 |

### 12.2 `docker-stack.yml` 相对 `docker-compose.yml` 的差异

| 变更 | 做法 | 原因 |
| --- | --- | --- |
| 去掉 `build:` | 只保留 `image: tc-backend:${BACKEND_TAG:-0.1}` 等 tag 引用 | Swarm 节点不共享本地构建上下文，先 `docker build` 再引用镜像 |
| 去掉 `container_name` | 改为由 Swarm 生成 `tc_backend.1.xxx` | 副本必须无固定名，固定名会和 `replicas > 1` 冲突 |
| 去掉 `depends_on` | 删除，依赖启动顺序由 `restart_policy: any` + 健康检查 + 周期重试自然收敛 | stack 文件不支持 `depends_on` |
| 副本与自愈 | `backend: deploy.replicas: 3`、其余 1；`restart_policy: {condition: any, delay, max_attempts}` | 副本数与重启策略由编排层接管 |
| 资源与发布 | backend `resources.limits.memory: 768M`、`update_config.parallelism: 1, order: start-first`、`rollback_config`；MySQL `order: stop-first` + `placement: node.role == manager` | 有状态服务先停后起避免双写；无状态可先起后停保证发布不中断 |
| 端口 | frontend 用 long syntax `ports: [{target: 80, published: ${WEB_PORT:-8082}, mode: ingress}]`；backend 不再显式暴露 | 仅 frontend 需对外，backend 走 overlay 内部通信 |
| 网络 | `tc-net`: `driver: overlay`, `attachable: true` | 跨节点容器互通 |
| 数据卷 | 全部 `external: true`，复用 compose 已创建的命名卷 | 避免 Swarm 自动加项目前后缀导致数据「看起来丢了」 |
| 去掉 `profiles` | HTTPS 变体不在 stack 内提供 | `docker stack deploy` 不支持 compose profiles |

### 12.3 部署步骤（单节点）

```powershell
cd D:\项目\AI-Tech-Community

# 1. 初始化 Swarm（只需一次）
docker swarm init --advertise-addr 127.0.0.1

# 2. 构建镜像（stack 只引用 tag，不负责构建）
docker build -t tc-backend:0.1 -f backend/Dockerfile backend
docker build -t tc-frontend:0.1 -f frontend/Dockerfile frontend

# 3. 把 .env 注入当前 shell —— stack deploy 不支持 --env-file
Get-Content .env -Encoding UTF8 |
  Where-Object { $_ -match '^\s*[A-Za-z_][A-Za-z0-9_]*=' } |
  ForEach-Object { $i = $_.IndexOf('='); Set-Item -Path ("env:" + $_.Substring(0,$i).Trim()) -Value $_.Substring($i+1) }

# 4. 先校验解析结果（不部署）
docker stack config -c docker-stack.yml

# 5. 部署
docker stack deploy -c docker-stack.yml tc

# 6. 观察
docker stack services tc
docker ps --format "{{.Names}}|{{.Status}}"
```

> PowerShell 下 `docker stack deploy` 的实时输出偶发被 CLIXML 吞掉，出现「命令返回 0 但 `stack services` 看不到服务」的假象。稳妥做法是重定向到日志文件：`docker stack deploy -d -c docker-stack.yml tc > deploy.log 2>&1`，再查 `docker stack services tc`。

### 12.4 数据卷迁移与 `lower_case_table_names` 踩坑（重要）

把 MySQL 数据从 compose 的 bind mount `./.data/mysql`（Windows NTFS）迁到 Linux 命名卷时，**不能直接 `cp -a` 后启动**：

| 阶段 | 现象 |
| --- | --- |
| 直接复制后启动 | 容器反复 `task: non-zero exit (1)`；`docker service ps` 只显示 `task: non-zero exit (1)`，日志里只有 `--skip-host-cache` 的 deprecated 警告，看不到真实原因 |
| 用 `Start-Process` 重定向 stdout/stderr 抓日志 | 抓到根因：`[MY-011087] Different lower_case_table_names settings for server ('0') and data dictionary ('2')` → `Data Dictionary initialization failed` → `Aborting` |
| 原因 | MySQL 8.0 的数据字典把 `lower_case_table_names` 固化在初始化时。Windows/NTFS 上初始化的实例该值为 **2**（文件名不敏感），Linux 卷上默认 **0**（大小写敏感），服务端启动参数与数据字典不一致即拒绝启动，且该参数**不可运行时修改** |
| 错误解法 | 在 stack 里加 `--lower-case-table-names=2` 强行对齐 —— 能启动，但把 Windows 语义带进 Linux 部署，后续若真迁 Linux 原生实例仍要重做 |
| 正确解法（本项目采用） | 让新卷以 **Linux 原生**方式初始化（空卷启动一次 MySQL，`lower_case_table_names` 自然为 0），再用 `mysqldump` 逻辑导入数据。数据量小（19 KB SQL / 原目录 201 MB），几分钟完成 |

数据迁移实测：

| 项 | 结果 |
| --- | --- |
| 空卷初始化 | `mysql:8.0` 空卷启动 35s 就绪，`lower_case_table_names = 0` |
| 逻辑导入 | `mysqldump`（18,339 字节）导入成功，8 张表齐全：`admin` / `ai_chat_log` / `article` / `flyway_schema_history` / `message` / `profile` / `project` / `sys_config` |
| 数据完整性 | `article` 3 行、`project` 3 行、`admin` 1 行、`profile` 1 行、`flyway_schema_history` 1 行（`V1 / baseline / success=1`），与源库一致 |
| 数据卷 | `ai-tech-community_mysql-data`、`ai-tech-community_uploads-data` 均为 `local` driver 的 external 卷，属主 `999:999` |

### 12.5 2026-11-26 Swarm 实测记录（本机单节点通过）

| 项 | 结果 |
| --- | --- |
| `docker swarm init` | ✅ `LocalNodeState=active`、`ControlAvailable=true`、`Nodes=1` |
| `docker stack config -c docker-stack.yml` | ✅ exit 0，解析出 `replicas: 3`、`image: tc-backend:0.1`、`published: 8082`、`name: ai-tech-community_mysql-data` |
| `docker stack deploy` | ✅ exit 0，8 个服务创建：`tc_backend` / `tc_frontend` / `tc_mysql` / `tc_redis` / `tc_redis-replica-1` / `tc_redis-replica-2` / `tc_redis-sentinel-1` / `tc_redis-sentinel-2` |
| 副本收敛 | ✅ 90s 内全就绪：`tc_backend 3/3`（3 个独立任务且各自 `healthy`）、其余全部 `1/1`，合计 10 个容器全 `Up (healthy)` |
| 端口 | ✅ `tc_frontend` 发布到宿主 `:8082`（ingress） |
| 链路冒烟 | ✅ `/healthz`、`/api/profile`、`/api/articles?page=1`、`/api/projects`、`/`、`/projects`、`/blog`、`/admin/login` 全 200 |
| 业务码口径 | ✅ `/api/articles/999999` → HTTP 200 + 业务码 404；`/api/admin/stats/overview`（无 token）→ HTTP 200 + 业务码 401 |
| Redis 读写 | ✅ 连打 `/api/test/redis` 6 次全 200，`connected:true` / `set:test:ping` / `get:pong` |
| 哨兵寻址 | ✅ `sentinel get-master-addr-by-name mymaster` → `10.0.1.2:6379`（overlay 内 VIP）；副本 `role:slave`、`master_host: redis`、`master_link_status:up` |
| SSE | ✅ `text/event-stream` + `chunked` + `X-Accel-Buffering: no`，首帧 `sessionId` → 内容分片 → 末帧 `[DONE]`（`apiKeyConfigured=false` 走降级话术） |
| 日志扫描 | ✅ 3 个 backend 副本各约 300 行日志，无异常堆栈；WARN 为预期业务异常记录（`BusinessException code=404`「文章不存在」来自冒烟用例本身） |
| 服务发现方式 | ✅ frontend 内 `nslookup backend` → `10.0.1.13`（**VIP**），`nslookup redis-sentinel-1` → `10.0.1.9`（VIP）；backend 任务实际 IP 为 `10.0.1.21/22/23` |

> **与 compose 的关键差异**：compose 下 `backend` 的 DNS 返回**各副本容器 IP 列表**，Nginx `resolver` + 变量 `proxy_pass` 自行轮询；Swarm 下同名服务解析为**单一 VIP**，由 IPVS 在内核态做四层负载均衡再 DNAT 到具体任务。因此 Nginx 侧配置**无需改动**，也不再承担副本轮询职责；`upstream keepalive` 依旧无法与变量 `proxy_pass` 并用。

### 12.6 已知遗留（第四步完成后的最新口径）

| 项 | 现状 | 影响 | 处理方向 |
| --- | --- | --- | --- |
| `uploads` 为 bind mount | `./uploads` 挂到 backend（读写）与 frontend（只读），Swarm 单节点可用 | 一旦加 worker 节点，各节点看到的是**本机目录**，上传文件不共享 | 与「不用云 OSS、用服务器本地磁盘」的存储偏好冲突，需先拍板：单节点维持现状，或上 NFS/CephFS 等共享文件系统 |
| 单节点 Swarm | 仅 1 manager | 主机宕机 = 全站不可用；进程级容灾已解决 | 加 worker 节点 + 共享存储；或走 K8s 分支 |
| Flyway 多副本并发迁移 | 3 副本同时启动，靠数据库锁与「先单实例起一次」的人工约定规避 | 首次空库多副本冷启动存在并发迁移竞争风险（本次导入数据后 `V1` 已存在、无新迁移，未触发） | 后续迁移拆成独立 job / init container，或 `spring.flyway.enabled=false` 由发布流水线单独执行 |
| `REDIS_PASSWORD` 非空分支 | 仍未复测（`.env` 中该值为空，只做插值校验） | 带口令上线可能因 `requirepass` / `masterauth` / `sentinel auth-pass` / backend 四处不同步而失败 | 上线前按 §11.3 前五行复跑 |
| Redis 异步复制 | 未开 `min-replicas-to-write` / `WAIT` | 故障转移可能丢最后几百毫秒写入（会话上下文、限流计数等可重建数据） | 业务可接受则维持；要强一致需评估每次写延迟 |
| 故障转移窗口 | 秒级不可写，客户端无重试兜底 | 切换瞬间个别写请求失败 | 后端补 Lettuce 重试与超时策略 |
| `GET /api/test/redis` | 测试端点既有缺陷未修 | 仅影响自测 | 后续收敛为只读探针或加环境开关 |
| 长稳与压测 | 8 小时长稳、主从延迟压测、跨主机部署均未做 | 生产容量与稳定性指标未知 | 上线前补 |
| HTTPS 变体 | stack 内未提供 `frontend-https` | Swarm 生产入口目前仅 HTTP:8082 | 需要时用 `mode: ingress` 另加 443 端口 + secret 挂载证书 |

### 12.7 常用命令与回退

```powershell
docker stack services tc                        # 副本是否收敛
docker service ps tc_mysql --no-trunc           # 单服务任务历史（排查失败原因）
docker service logs tc_backend --tail 200       # 服务级日志（可能阻塞，用 docker logs <容器> 更稳）
docker service scale tc_backend=5               # 临时扩容
docker service update --force tc_backend        # 强制滚动重建

# 回退到 compose 拓扑
docker stack rm tc
docker compose up -d --scale backend=3
```

> `docker stack ps tc --format "{{.Service}} ..."` 会报 `can't evaluate field Service in type *task.taskContext`，改用 `docker service ps tc_<service>` 逐服务查询。

*（内容由AI生成，仅供参考）*
