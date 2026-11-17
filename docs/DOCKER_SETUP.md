# Docker Desktop 安装与启动指南（手动操作）

> **为什么不用 sandbox 自动装**：Trae 沙箱禁止 .exe 直接启动 + 禁止写 `C:\Users\...AppData\Local\Docker`，所以这几步必须由你跳出沙箱手动操作。装好后所有命令都在容器里，跟你本机的环境变量 / PATH / 注册表都无关。
>
> **预估时间**：下载 5-10 分钟 + 安装 3 分钟 + 重启 2 分钟 + 拉镜像 2 分钟 ≈ 15 分钟搞定。

> **数据库变更**：本项目已从 MySQL 切换到 **SQLite** 单文件库（`backend/data/tech_community.db`）。SQLite 零运维，无需容器，因此下面的 `docker compose` 仅保留 Redis。

> ⚠️ **本文仅覆盖 Docker Desktop 安装与 Redis 单服务阶段**。Task-E018 之后 `docker-compose.yml` 已扩为 `redis + backend + frontend` 三服务，Task-E019 又增加了 `https` profile（`frontend-https`）与 Redis 认证 —— **全栈部署、端口表、环境变量（含 `REDIS_PASSWORD` / `CORS_ALLOWED_ORIGINS` / `HTTPS_PORT`）、HTTPS 启用方式一律以 [DEPLOYMENT.md](./DEPLOYMENT.md) 为准**。本文中 `docker exec -it tc-redis redis-cli ping` 一类命令，若 `.env` 已设 `REDIS_PASSWORD`，需改为 `redis-cli --no-auth-warning -a <pwd> ping`。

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
- `docker-compose.yml`：**仅 Redis** 一个服务（MySQL 已切到 SQLite，零容器）
- `backend/src/main/resources/db/migration/V1__baseline.sql`：后端首次启动由 Flyway 自动建库并执行（旧库走 baseline，不重跑）

### 启动
```powershell
cd D:\项目\AI-Tech-Community
docker compose up -d
```

首次会拉 redis 镜像（约 40 MB），需要 1-2 分钟。

### 验证

```powershell
# 容器状态
docker compose ps
# 应该看到 tc-redis 容器 Status = Up (healthy)

# 端口监听
Get-NetTCPConnection -LocalPort 6379 -State Listen | Format-Table -AutoSize
# 应该看到 6379 LISTEN

# Redis 连通
docker exec -it tc-redis redis-cli ping
# 应该输出 PONG

# SQLite 文件库（不需要容器）
Get-Item D:\项目\AI-Tech-Community\backend\data\tech_community.db
# 后端首次启动后会自动生成
```

---

## 4. 启动后端 Spring Boot（自动建 SQLite 库）

```powershell
cd D:\项目\AI-Tech-Community\backend
mvn spring-boot:run
```

看到 `Started TechCommunityApplication in X seconds` 就 OK。

> **首次启动会自动**：在 `backend/data/` 目录创建 `tech_community.db` 文件，并由 Flyway 执行 `db/migration/V1__baseline.sql` 建表灌种子，无需手工建库。

### 验证 3 个测试接口

```powershell
# 基础连通
curl http://localhost:8080/api/test/hello
# {"code":200,"message":"ok","data":"hello, tech-community",...}

# 数据库连通（应返回 connected=true, catalog=main）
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
# 看容器日志
docker compose logs -f redis

# 停止
docker compose stop

# 彻底删除 Redis（含数据）
docker compose down -v

# 重启
docker compose restart

# 重置 SQLite（删除库文件即可）
Remove-Item D:\项目\AI-Tech-Community\backend\data\tech_community.db
# 下次启动后端会自动重建 + 灌种子
```

### 数据持久化
- SQLite 库文件 → `D:\项目\AI-Tech-Community\backend\data\tech_community.db`（git 已忽略）
- Redis 数据 → `D:\项目\AI-Tech-Community\.data\redis`

**SQLite 直接拷贝文件就完成备份 / 迁移**。

---

## 6. 卸载 / 清理

### 想回到"不装 Docker"
1. 停服务：`docker compose down`
2. 设置 → 应用 → Docker Desktop → 卸载
3. 删除数据：`Remove-Item -Recurse D:\项目\AI-Tech-Community\.data`
4. 删除 SQLite 库：`Remove-Item -Recurse D:\项目\AI-Tech-Community\backend\data`

### 想清掉之前装的原生 MySQL（避免端口冲突）
```powershell
# 停原生服务
Stop-Service MySQL84 -ErrorAction SilentlyContinue
sc.exe delete MySQL84
Remove-Item -Recurse 'C:\Program Files\MySQL' -Force
```
