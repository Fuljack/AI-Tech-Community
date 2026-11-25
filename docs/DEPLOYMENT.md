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

> 目标：一条 `docker compose up -d --build` 拉起 **frontend(Nginx) + backend(Spring Boot) + redis + mysql** 四个容器，MySQL 8.0 空库由 Flyway 首次启动自动执行 `V1__baseline.sql` 建表并写种子，数据落在宿主机 `./.data/mysql`，LLM Key 只在运行时注入。
> 持久层已于 2026-11-24 由 SQLite 迁到 MySQL（水平扩展第一步），backend 因此不再持有任何数据库文件，可横向复制多实例。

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
                    ┌──────────────────────────┐
                    │ backend 副本 ×N (JRE 17)  │  :8080（无状态，可 --scale 多副本）
                    │  backend-1/-2/-3 …        │  Nginx 按 DNS 轮询分摊 /api 流量
                    │  MySQL  → mysql:3306      │  会话 / 限流状态全在 Redis，副本可随意增减
                    │  Redis  → redis:6379      │
                    └──────────────────────────┘
                          │              │
            ┌─────────────┘              └──────────────┐
            ▼                                           ▼
┌───────────────────────────┐            ┌──────────────────────────┐
│ tc-mysql (mysql:8.0)       │            │ tc-redis (redis:7-alpine) │
│  data: ./.data/mysql       │            │  volume: ./.data/redis    │
│  （仅绑 127.0.0.1:3307）    │            │  AOF 持久化（仅绑 127.0.0.1:6379）│
└───────────────────────────┘            └──────────────────────────┘
```

端口分配：

| 服务 | 容器端口 | 宿主机端口 | 说明 |
| --- | --- | --- | --- |
| frontend | 80 | `${WEB_PORT:-8082}` | 唯一对外入口 |
| backend | 8080 | **不发布**（`expose: 8080`） | 多副本下没有固定宿主机端口——N 个副本都想绑 8080 必然冲突；只在 `tc-net` 内可达，外部统一经 Nginx 反代 |
| redis | 6379 | `127.0.0.1:6379` | 只绑回环；本地开发时后端也能直连 |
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
docker compose ps          # 四个服务应依次 healthy：mysql / redis → backend → frontend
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
| `REDIS_PASSWORD` | 空 | Redis 认证口令。非空时 compose 以 `--requirepass` 启动 Redis，后端同名变量注入 Lettuce；**上线必填**，`openssl rand -base64 32` 生成 |
| `CORS_ALLOWED_ORIGINS` | 空 | 跨域白名单（逗号分隔、精确来源）。同源部署下浏览器不触发跨域，**容器部署留空即不开放跨域**（compose 以空值透传，覆盖 `application.yml` 的本地默认值）；本地 `npm run dev` 直连 8080 时用 `application.yml` 默认的 5173 / 8082 四来源。**留空或含 `*` 一律不开放跨域**（不会回落通配） |
| `HTTPS_PORT` | `443` | HTTPS 版前端（`--profile https`）在宿主机映射的 443 端口 |
| `SPRING_PROFILES_ACTIVE` | `prod` | Spring 生效 profile。`prod` 关闭 springdoc（`/v3/api-docs`、`/swagger-ui` 不再输出任何内容）；本地要看接口文档用 `SPRING_PROFILES_ACTIVE=dev` |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=70 …` | JVM 参数 |

容器内另有几组由 compose 固定注入的关键变量（对应 `application.yml` 的占位符，**不在 `.env` 里**）：
- `MYSQL_HOST=mysql`、`MYSQL_PORT=3306` —— 容器内走服务名，不能写 `127.0.0.1`
- `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD` —— 从 `.env` 透传，mysql 与 backend 两侧同值
- `REDIS_HOST=redis`、`REDIS_PORT=6379`

> 迁到 MySQL 后容器内**不再有** `SQLITE_PATH`，`/app/data` 目录与 `tc-sqlite` 卷都已移除；backend 镜像内不含任何数据库文件。

---

## 五、数据持久化

- **MySQL**：bind mount `./.data/mysql` → 容器 `/var/lib/mysql`（InnoDB 数据文件 + binlog）。容器删除重建不丢数据。
  - 字符集与排序规则由 compose 的 `--character-set-server=utf8mb4 --collation-server=utf8mb4_0900_ai_ci` 固定，时区 `--default-time-zone=+08:00`
  - 数据目录属主为容器内 mysql 用户（uid 999），**不要把宿主机文件直接拷进去**；迁移数据请走逻辑导入（见 §5.1）
- **Redis**：bind mount `./.data/redis`，`appendonly yes`。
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
docker compose down -v      # -v 同时删掉 ./.data/mysql 数据目录与 Redis 数据
```
```

---

## 六、健康检查与启动顺序

| 服务 | 健康检查 | 参数 |
| --- | --- | --- |
| mysql | `mysqladmin ping -h 127.0.0.1 -u root -p"$$MYSQL_ROOT_PASSWORD" --silent` | 10s 间隔 / 5s 超时 / 12 次，`start_period 40s`（首次初始化数据目录较慢） |
| redis | `redis-cli ping` | 10s 间隔 / 5s 超时 / 10 次重试 |
| backend | `curl -fsS http://127.0.0.1:8080/api/profile` | 15s / 5s / 5 次，`start_period 60s`（Spring 冷启动慢，避免被误判失败） |
| frontend | `wget -q -O /dev/null http://127.0.0.1/healthz` | 15s / 3s / 5 次 |

启动依赖链：`mysql(healthy) + redis(healthy) → backend(healthy) → frontend`。mysql 未 healthy 时 backend 不启动，避免 Flyway 连不上库直接崩、进重启循环；前端也不会在后端冷启动时把 502 吐给用户。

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

只想起本地开发用的 Redis（后端用 IDE / `java -jar` 跑时）：`docker compose up -d redis`。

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

`.env` 中设置 `REDIS_PASSWORD`（`openssl rand -base64 32`）后重启：

```powershell
docker compose up -d --force-recreate redis backend
```

- compose 用 `sh -c` 分支判断：口令非空 → `redis-server --appendonly yes --requirepass <pwd>`；为空 → 保持无密码（**仅限本地开发**）。
- healthcheck 同步适配（`redis-cli --no-auth-warning -a <pwd> ping`），不会因认证失败被误判不健康。
- 端口仍只绑 `127.0.0.1:6379`，即使口令泄露也不会从公网直连。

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
- [ ] `docker compose ps` 三/四个容器均 healthy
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
*（内容由AI生成，仅供参考）*
