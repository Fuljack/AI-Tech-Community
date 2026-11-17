# 部署说明（Task-E018）

> 目标：一条 `docker compose up -d --build` 拉起 **frontend(Nginx) + backend(Spring Boot) + redis** 三个容器，SQLite 单文件库随后端自动建表并持久化，LLM Key 只在运行时注入。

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
                    │ tc-backend (JRE 17)       │  :8080
                    │  SQLite → /app/data/*.db  │◄── volume tc-sqlite
                    │  Redis  → redis:6379      │
                    └──────────────────────────┘
                               │
                               ▼
                    ┌──────────────────────────┐
                    │ tc-redis (redis:7-alpine) │  AOF 持久化
                    │  volume: ./.data/redis    │  （仅绑 127.0.0.1:6379）
                    └──────────────────────────┘
```

端口分配：

| 服务 | 容器端口 | 宿主机端口 | 说明 |
| --- | --- | --- | --- |
| frontend | 80 | `${WEB_PORT:-8082}` | 唯一对外入口 |
| backend | 8080 | `127.0.0.1:8080` | 只绑回环，避免绕过 Nginx 直打 |
| redis | 6379 | `127.0.0.1:6379` | 只绑回环；本地开发时后端也能直连 |

---

## 二、前置条件

1. **Docker Desktop 已安装且引擎就绪**：`docker info` 能返回 `ServerVersion`。
   - Windows 上 Docker Desktop 依赖 **WSL2**。若 `wsl -l -v` 报「未安装用于 Linux 的 Windows 子系统」，需先执行 `wsl --update`（或 `wsl --install`）并重启一次，否则 `dockerDesktopLinuxEngine` 管道不存在，`docker compose build` 会直接报 `failed to connect to the docker API`。
2. 首次构建需拉取 `maven:3.9-eclipse-temurin-17`、`eclipse-temurin:17-jre-jammy`、`node:22-alpine`、`nginx:1.27-alpine`、`redis:7-alpine`，约 1.5 GB，需可访问 Docker Hub。

---

## 三、首次部署

```powershell
cd D:\项目\AI-Tech-Community

# 1) 准备密钥（.env 已在 .gitignore，永不入库）
Copy-Item .env.example .env
# 编辑 .env：至少填 JWT_SECRET；LLM_API_KEY 可留空（AI 会自动走兜底话术）

# 2) 构建 + 启动（首次 5~10 分钟，Maven / npm 依赖层会被缓存）
docker compose up -d --build

# 3) 看启动顺序与健康状态
docker compose ps          # 三个服务应依次 healthy
docker compose logs -f backend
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
| `REDIS_PASSWORD` | 空 | Redis 认证口令。非空时 compose 以 `--requirepass` 启动 Redis，后端同名变量注入 Lettuce；**上线必填**，`openssl rand -base64 32` 生成 |
| `CORS_ALLOWED_ORIGINS` | 空 | 跨域白名单（逗号分隔、精确来源）。同源部署下浏览器不触发跨域，**容器部署留空即不开放跨域**（compose 以空值透传，覆盖 `application.yml` 的本地默认值）；本地 `npm run dev` 直连 8080 时用 `application.yml` 默认的 5173 / 8082 四来源。**留空或含 `*` 一律不开放跨域**（不会回落通配） |
| `HTTPS_PORT` | `443` | HTTPS 版前端（`--profile https`）在宿主机映射的 443 端口 |
| `SPRING_PROFILES_ACTIVE` | `prod` | Spring 生效 profile。`prod` 关闭 springdoc（`/v3/api-docs`、`/swagger-ui` 不再输出任何内容）；本地要看接口文档用 `SPRING_PROFILES_ACTIVE=dev` |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=70 …` | JVM 参数 |

容器内另有两条由 compose 固定注入的关键变量（对应 `application.yml` 的占位符）：

- `SQLITE_PATH=/app/data/tech_community.db`（覆盖本地开发默认的 `${user.dir}/../.data/sqlite/tech_community.db`）
- `REDIS_HOST=redis`、`REDIS_PORT=6379`

---

## 五、数据持久化

- **SQLite**：named volume `ai-tech-community_tc-sqlite` 挂在 `/app/data`。容器删除重建不丢数据。
- **Redis**：bind mount `./.data/redis`，`appendonly yes`。
- **图片（uploads）**：**不用云 OSS**，直接放服务器本地磁盘的项目根 `./uploads`，bind mount 进容器：
  - `tc-backend`：`./uploads:/app/uploads`（读写，配置项 `UPLOAD_DIR=/app/uploads`）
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

  > ⚠️ **直接替换 SQLite 主库文件时的坑（本次已踩到）**：除了拷 `.db`，必须一并删掉旧的 `tech_community.db-wal` / `-shm`，
  > 并把属主改回容器内运行用户，否则后端起不来、日志报 `org.sqlite.SQLiteException: [SQLITE_CANTOPEN] Unable to open the database file`：
  >
  > ```bash
  > docker compose stop backend
  > docker run --rm -v ai-tech-community_tc-sqlite:/data redis:7-alpine \
  >   sh -c 'rm -f /data/tech_community.db-wal /data/tech_community.db-shm && chown 10001:10001 /data/tech_community.db && chmod 644 /data/tech_community.db'
  > docker compose up -d backend
  > ```


把**本地开发库**搬进容器（保留已录入的文章 / profile / 后台账号）：

```powershell
# 注意：先停后端，避免 WAL 未合并
Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue |
  Select-Object -Expand OwningProcess -Unique | ForEach-Object { Stop-Process -Id $_ -Force }

docker compose up -d redis
docker compose create backend            # 建容器但不启动
# 把本地库复制进卷
docker cp ".data/sqlite/tech_community.db" tc-backend:/app/data/tech_community.db
docker compose up -d backend
```

数据库迁移由 **Flyway** 接管（2026-11-17 起）：空库首次启动执行 `db/migration/V1__baseline.sql` 建表 + 写入 profile / project / article / admin 种子数据；已有业务表的旧库按 `baseline-on-migrate` + `baseline-version=1` 打基线，**不会重跑 V1、不重启清数据**。执行记录见库内 `flyway_schema_history` 表，`spring.sql.init.mode` 已为 `never`（旧的 `db/init.sql` 已删除）。

彻底重置（**会删库**）：

```powershell
docker compose down -v      # -v 同时删掉 tc-sqlite 卷与 Redis 数据
```

---

## 六、健康检查与启动顺序

| 服务 | 健康检查 | 参数 |
| --- | --- | --- |
| redis | `redis-cli ping` | 10s 间隔 / 5s 超时 / 10 次重试 |
| backend | `curl -fsS http://127.0.0.1:8080/api/profile` | 15s / 5s / 5 次，`start_period 60s`（Spring 冷启动慢，避免被误判失败） |
| frontend | `wget -q -O /dev/null http://127.0.0.1/healthz` | 15s / 3s / 5 次 |

启动依赖链：`redis(healthy) → backend(healthy) → frontend`。这样前端不会在后端还冷启动时把 502 吐给用户。

> 后端探针选 `/api/profile` 而不是 actuator：项目未引入 `spring-boot-starter-actuator`，而 `/api/profile` 是公开只读接口，能真实反映「DB 已连通 + SQL 可执行」。

---

## 七、Nginx 关键点

1. **SSE（`/api/ai/chat`）**：`proxy_buffering off` + `proxy_cache off` + `chunked_transfer_encoding on` + `X-Accel-Buffering: no` + `proxy_read_timeout 300s`。任一项缺失，流式就会「攒够一坨再吐」或直接超时断开。
2. **`/index.html` 禁缓存**：入口 HTML 带 `no-store`，避免发版后用户仍加载旧 index、引用已被删掉的 hash 资源导致白屏。`/assets/` 则相反，文件名带 content hash，给 30 天 `immutable`。
3. **SPA 回退**：`try_files $uri $uri/ /index.html`，保证直接刷新 `/projects/1`、`/blog/xxx` 这类前端路由不 404。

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
| 后端启动报 `SQLITE_BUSY` / 只读 | `/app/data` 权限或卷未挂 | 容器内以 `appuser(10001)` 运行，`Dockerfile` 已 `chown /app`；若改为 bind mount，需保证宿主目录可写 |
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

## 十一、本机验证记录（2026-11-08）

| 项 | 结果 |
| --- | --- |
| `docker compose config` 语法与 `.env` 插值 | ✅ 通过（exit 0），三服务与健康检查、依赖条件解析正常 |
| 后端产物构建 `mvn clean package -DskipTests` | ✅ BUILD SUCCESS（18.0s，`target/tech-community-backend.jar` 79.7 MB，与 Dockerfile 中拷贝路径一致） |
| **容器等价启动**（显式注入 `SQLITE_PATH` / `REDIS_HOST` / `TZ` / `JAVA_OPTS`，等价 Dockerfile ENTRYPOINT） | ✅ 空库自动建表 + 种子写入；`GET /api/profile` 200、`GET /api/articles?page=1` 200；`/api/profile` 可作为 healthcheck 端点 |
| 前端产物 | ✅ `frontend/dist`（index.html + assets）已就绪，与 Nginx `root` 对应 |
| 镜像构建 / 容器全链路 | ✅ 通过（2026-11-12 复跑）：`docker compose build` backend / frontend 均 Built；`up -d` 后 `tc-frontend` / `tc-backend` / `tc-redis` 三服务 healthy；经 Nginx 反代 `/api/profile`、`/api/projects`、`/api/articles`、`/api/stats/overview`、`/healthz` 全 200，SPA 回退与非命中路由 200；`/api/ai/chat` SSE 为 `chunked` + `X-Accel-Buffering: no` + 多帧分片 + `[DONE]`；Redis 探针键与 SQLite 库文件在 `restart` 后均保留 |
| `nginx -t` 校验 | ✅ 通过：`docker exec tc-frontend nginx -t` → `syntax is ok` / `test is successful`；HTTPS 实例 `tc-frontend-https` 同 |
| HTTPS 端到端（`--profile https`） | ✅ 通过：`tc-frontend-https` healthy，宿主 `443→443` + `8083→80`；8083 对 `/` 返回 `301 → https://127.0.0.1/`、对 `/healthz` 直出 200；443 首页 200 且 `Strict-Transport-Security: max-age=31536000; includeSubDomains` 与 `nosniff` / `SAMEORIGIN` / `strict-origin-when-cross-origin` / `Permissions-Policy` 齐全；`/api/profile` 反代 200（1156 B）；TLSv1.2 与 TLSv1.3 握手均成功 |
| CORS 白名单生效性 | ✅ 通过：`CORS_ALLOWED_ORIGINS` 为空时，带 `Origin: https://evil.example.com` 的预检返回 403 且响应无 `Access-Control-Allow-Origin` |
| 静态资源缓存头 | ✅ 通过：首页 `Cache-Control: no-cache, no-store, must-revalidate`（单次）、`/assets/*` 为 `public, max-age=2592000, immutable`，HTTP / HTTPS 两侧一致 |

> HTTPS 实例的 HTTP 入口使用独立变量 `HTTPS_WEB_PORT`（默认 `8083`），不复用 `WEB_PORT`，因此 `docker compose --profile https up -d` 可与默认前端（8082）并存，便于逐路径对照验收。
