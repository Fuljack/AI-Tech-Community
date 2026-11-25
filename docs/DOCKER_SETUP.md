---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_53b7446de83111f1a20652540072b1e8
    ReservedCode1: ZyUXvsvwKrJlfqRSi8DqMQwYRt2Z97v0HCN0TKgtQ2wwtucSQ0pyKH2Uuzy5+uGn+iT6xfoK4cME18insgz3oFvXnkNN3ad3EyJL4bHYymadeAd9JfZRCK+VBSCDu1aE8nzO5oCqueur+Jl9yNEtPXCeSHUI3S5hYG1RsYD2nklhhphDqXLsdGjmP84=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_53b7446de83111f1a20652540072b1e8
    ReservedCode2: ZyUXvsvwKrJlfqRSi8DqMQwYRt2Z97v0HCN0TKgtQ2wwtucSQ0pyKH2Uuzy5+uGn+iT6xfoK4cME18insgz3oFvXnkNN3ad3EyJL4bHYymadeAd9JfZRCK+VBSCDu1aE8nzO5oCqueur+Jl9yNEtPXCeSHUI3S5hYG1RsYD2nklhhphDqXLsdGjmP84=
---

# Docker Desktop 安装与启动指南（手动操作）

> **为什么不用 sandbox 自动装**：Trae 沙箱禁止 .exe 直接启动 + 禁止写 `C:\Users\...AppData\Local\Docker`，所以这几步必须由你跳出沙箱手动操作。装好后所有命令都在容器里，跟你本机的环境变量 / PATH / 注册表都无关。
>
> **预估时间**：下载 5-10 分钟 + 安装 3 分钟 + 重启 2 分钟 + 拉镜像 2 分钟 ≈ 15 分钟搞定。

> **数据库变更**：持久层已于 2026-11-24 由 SQLite 迁回 **MySQL 8.0**（容器内运行，InnoDB / utf8mb4）。因此本地开发也需要 MySQL —— 最省事的方式就是本文这套 Docker：`docker compose up -d mysql redis` 起好基础设施，后端本机跑，连 `127.0.0.1:3307`。
> 数据文件落在 `./.data/mysql`（git 已忽略），**备份走 `mysqldump` 逻辑导出，不再拷单个文件**。

> **本地只要 Redis 主节点**：`docker compose up -d mysql redis` 即可（服务名就叫 `redis`，从节点与哨兵只在全栈 `up` 时才拉起）。若 `.env` 设了 `REDIS_SENTINEL_NODES`，本机跑的后端会去找哨兵——本地开发请把它留空，走直连。

> ⚠️ **本文仅覆盖 Docker Desktop 安装与本地依赖（MySQL + Redis）阶段**。`docker-compose.yml` 现为八组服务：`mysql` + `redis`（主）+ `redis-replica-1/2` + `redis-sentinel-1/2` + `backend`（可 N 副本）+ `frontend`（另有 `https` profile 的 `frontend-https`）—— **全栈部署、端口表、环境变量（含 `MYSQL_*` / `REDIS_PASSWORD` / `CORS_ALLOWED_ORIGINS` / `HTTPS_PORT`）、HTTPS 启用方式一律以 [DEPLOYMENT.md](./DEPLOYMENT.md) 为准**。本文中 `docker exec -it tc-redis redis-cli ping` 一类命令，若 `.env` 已设 `REDIS_PASSWORD`，需改为 `redis-cli --no-auth-warning -a <pwd> ping`。

---

## 1. 安装 Docker Desktop（跳出沙箱，右键管理员 PowerShell）

安装包我已经下好了：`D:\项目\installers\DockerDesktopInstaller.exe`（约 86 MB）

如果想重新下载最新稳定版也行：
```
https://desktop.docker.com/win/stable/Docker%20Desktop%20Installer.exe
```

### 静默安装（默认路径 C:\Program Files\Docker\Docker）
```powershell
Start-Process -Wait -FilePath "D:\项目\installers\DockerDesktopInstaller.exe" -ArgumentList "install","--quiet","--accept-license"
```

如果想装到 `D:\Docker`（节省 C 盘空间）：
```powershell
Start-Process -Wait -FilePath "D:\项目\installers\DockerDesktopInstaller.exe" -ArgumentList "install","--quiet","--accept-license","--install-location=D:\Docker"
```

> 退出码 0 即成功。装完必须重启。

### 重启电脑
```powershell
Restart-Computer -Force
```

---

## 2. 首次启动 Docker Desktop

1. **开始菜单** → 搜 "Docker Desktop" → 打开
2. 等右下角托盘**小鲸鱼图标变绿**（首次会做 WSL2 初始化，需要 1-2 分钟）
3. 第一次启动会弹窗问是否登录 Docker Hub → 直接点 **Skip**（不登录也能用）

### 验证 Docker 可用（任意 PowerShell）
```powershell
docker version
docker run --rm hello-world
```

看到 `Hello from Docker!` 就说明 Docker 装好了。

---

## 3. 启动项目基础设施（已经写好 docker-compose.yml）

我已经在项目根目录写好了：
- `docker-compose.yml`：`mysql`（8.0，映射 `127.0.0.1:3307`）+ `redis`（映射 `127.0.0.1:6380`）两个基础服务；全栈时再加 `redis-replica-1/2` / `redis-sentinel-1/2` / `backend` / `frontend`
- `backend/src/main/resources/db/migration/V1__baseline.sql`：MySQL 8.0 建表 + 种子数据，由 Flyway 在空库首次启动时自动执行（已有数据的库走 baseline，不重跑）

### 启动
```powershell
cd D:\项目\AI-Tech-Community
docker compose up -d
```

首次会拉 `mysql:8.0`（约 600 MB）与 `redis:7-alpine`（约 40 MB），需要 2-5 分钟。首次启动 mysql 会初始化数据目录（20~40 秒），健康检查的 `start_period` 给了 40 秒。

### 验证

```powershell
# 容器状态
docker compose ps
# 应该看到 tc-mysql 与 tc-redis-master 两个容器 Status = Up (healthy)
# 全栈 up 时另有 tc-redis-replica-1/2、tc-redis-sentinel-1/2

# 端口监听（注意宿主机侧是 6380，不是 6379 —— 6379 常被本机 Windows 版 redis-server 占着）
Get-NetTCPConnection -LocalPort 6380 -State Listen | Format-Table -AutoSize
# 应该看到 6380 LISTEN

# Redis 连通
docker exec -it tc-redis-master redis-cli ping
# 应该输出 PONG

# MySQL 容器连通（root 口令来自 .env）
docker exec tc-mysql mysqladmin ping -uroot -p"$env:MYSQL_ROOT_PASSWORD" --silent
# 应输出 mysqld is alive

# 数据目录（宿主机侧）
Get-ChildItem D:\项目\AI-Tech-Community\.data\mysql | Select-Object -First 5
# 由 mysql 容器首次启动时初始化生成
```

---

## 4. 启动后端 Spring Boot（连 MySQL，Flyway 自动建表）

本机跑后端时，连接信息靠环境变量注入，**不要写死进 `application.yml`**：

```powershell
cd D:\项目\AI-Tech-Community\backend

# 与 docker-compose 的映射端口 / 库名 / 账号保持一致（宿主侧是 3307，容器内才是 3306）
$env:MYSQL_HOST     = "127.0.0.1"
$env:MYSQL_PORT     = "3307"                       # 容器映射出来的端口，注意不是 3306
$env:MYSQL_DATABASE = "tech_community"
$env:MYSQL_USER     = "tech_community"
$env:MYSQL_PASSWORD = "<.env 里填的 MYSQL_PASSWORD>"

mvn spring-boot:run
```

看到 `Started TechCommunityApplication in X seconds` 就 OK。

> **首次启动会自动**：Flyway 在 `tech_community` 库内建 `flyway_schema_history`，再执行 `db/migration/V1__baseline.sql` 建 7 张表并灌入 profile / project / article / admin 种子数据，无需手工建库建表。
> 日志里应出现 `Migrating schema "tech_community" to version "1 - baseline"` 与 `Successfully applied 1 migration`。
> 连不上库时先查三件事：mysql 容器是否 healthy、`MYSQL_PORT` 是否用了宿主映射端口、`MYSQL_PASSWORD` 是否与首次初始化时一致。

### 验证 3 个测试接口

```powershell
# 基础连通
curl http://localhost:8080/api/test/hello
# {"code":200,"message":"ok","data":"hello, tech-community",...}

# 数据库连通（应返回 connected=true，catalog 为库名 tech_community）
curl http://localhost:8080/api/test/db
# {"code":200,...,"data":{"connected":true,"catalog":"main",...}}

# Redis 连通
curl http://localhost:8080/api/test/redis
# {"code":200,...,"data":{"set":"test:ping","get":"pong"}}
```

### Swagger UI（看所有接口）
浏览器打开：http://localhost:8080/swagger-ui.html

> 2026-11-17 起容器默认以 `SPRING_PROFILES_ACTIVE=prod` 启动，Swagger 与 OpenAPI 已关闭；且 nginx 对 `/swagger-ui`、`/v3/api-docs` 硬编码 404，**光切 dev profile 也看不到**，需连 nginx 两段 `location` 一起放开。本地开发直接裸跑后端（不经 nginx）最省事，详见 `DEPLOYMENT.md` §四。

---

## 5. 日常使用

```powershell
# 看容器日志（Redis 主 / 从 / 哨兵分开看）
docker compose logs -f redis
docker compose logs -f redis-replica-1 redis-replica-2
docker compose logs -f redis-sentinel-1 redis-sentinel-2

# 停止
docker compose stop

# 彻底删除（含 MySQL 数据目录与 Redis 三个命名卷）
docker compose down -v

# 重启
docker compose restart

# 彻底重置 MySQL（**会删库**，先 mysqldump 备份）
docker compose down -v
docker compose up -d mysql
# backend 下次启动会自动重新走 V1 建表 + 灌种子
```

### 后端多副本（可选，2026-11-26 起支持）

```powershell
# 先单实例起一遍让 Flyway 独占完成迁移，再扩容（多副本同时首启会争抢 DDL）
docker compose up -d
docker compose up -d --scale backend=3
docker compose ps                    # 容器名为 ai-tech-community-backend-1/-2/-3
docker compose up -d --scale backend=1   # 回退单实例，无需改任何配置
```

> backend 不发布宿主机端口（`expose: 8080`），Nginx 按 Docker 内置 DNS 动态发现副本，`/api` 流量自动分摊。
> 容量约束：副本数 × `DB_POOL_MAX_SIZE` < MySQL `max_connections`（默认 151）。细节见 `DEPLOYMENT.md` §6.1。

### Redis 主从哨兵（2026-11-26 起）

```powershell
# 当前主是谁（排查 Redis 问题的第一条命令）
docker exec tc-redis-sentinel-1 redis-cli -p 26379 sentinel get-master-addr-by-name mymaster

# 复制状态
docker exec tc-redis-master redis-cli info replication

# 整组重建（failover 后角色漂移，想回初始布局时用这条，不要只重启单个节点）
docker compose up -d --force-recreate redis redis-replica-1 redis-replica-2 redis-sentinel-1 redis-sentinel-2
```

> 1 主 2 从 + 2 哨兵，`quorum=2`。主挂了 5 秒判下线并自动提升新主，后端经 Lettuce 订阅 `+switch-master` 自动跟随，无需重启。
> 从节点健康检查看 `role:slave` **且** `master_link_status:up`，不是仅 `ping`。完整说明见 `DEPLOYMENT.md` §6.2。

### 数据持久化
- MySQL 数据 → `D:\项目\AI-Tech-Community\.data\mysql`（git 已忽略，bind mount 到容器 `/var/lib/mysql`）
- Redis 数据 → **docker 命名卷** `ai-tech-community_redis-data` / `_redis-replica-1-data` / `_redis-replica-2-data`（不再是 `.data\redis`）。
  不用 bind mount 是因为 Docker Desktop(Windows) 上副本全量同步读不回主节点刚写的 RDB，会卡在 `Failed trying to load the MASTER synchronization DB from disk`。
  查看：`docker volume ls | Select-String redis`

**MySQL 备份用逻辑导出**（`./.data/mysql` 里的 InnoDB 文件不要离线拷到别的机器）：

```powershell
docker compose exec mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --default-character-set=utf8mb4 tech_community' > backup.sql
```

---

## 6. 卸载 / 清理

### 想回到"不装 Docker"
1. 停服务：`docker compose down`
2. 设置 → 应用 → Docker Desktop → 卸载
3. 删除数据：`Remove-Item -Recurse D:\项目\AI-Tech-Community\.data`
4. 删除数据库数据目录：`Remove-Item -Recurse D:\项目\AI-Tech-Community\.data`（**会丢数据**，先 `mysqldump`）

### 关于本机原有的原生 MySQL（如 MySQL84）

容器 MySQL 默认映射到 **宿主 3307**（`.env` 的 `MYSQL_HOST_PORT`），因此**不会**和本机 3306 上的原生 MySQL 抢端口，**不需要卸载**。

- 若确实想清掉原生服务，属于系统级操作，请自行确认后再执行（本文不再默认建议卸载）
- 若想让后端连本机原生 MySQL（不用 Docker），把 `MYSQL_PORT` 改成 `3306`、`MYSQL_USER` / `MYSQL_PASSWORD` 改成本机实例的账号口令，并自备库：`CREATE DATABASE tech_community CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;`
*（内容由AI生成，仅供参考）*
