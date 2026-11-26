---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_513743eae83111f1961f525400f8a581
    ReservedCode1: Zz9AntpeWf2VxLaXFHnavNl2j9xRAXo5ZnS1V3w/WokAOjDj0XzEx1S8GfNMEfLwwwG3Eg2kSwn+2qDI7cO1Jii4+7Pe6fgXJ7V9miAvprTO+h7dZ4zlURYd4jiFP4463pSVsMweZEejyEEh/Zw4g6SA6XdCp9eyMS8ayxXRrb4q793HBNIp9NvRgJA=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_513743eae83111f1961f525400f8a581
    ReservedCode2: Zz9AntpeWf2VxLaXFHnavNl2j9xRAXo5ZnS1V3w/WokAOjDj0XzEx1S8GfNMEfLwwwG3Eg2kSwn+2qDI7cO1Jii4+7Pe6fgXJ7V9miAvprTO+h7dZ4zlURYd4jiFP4463pSVsMweZEejyEEh/Zw4g6SA6XdCp9eyMS8ayxXRrb4q793HBNIp9NvRgJA=
---





# Current Status

> 项目当前进度快照。任何开发任务开始前请先读取本文档，明确"现在应该做什么"。

---

## 当前版本

v0.3.0

## 当前阶段

P2 开发已完成并通过验收（M6 AI 个人助手全链路 + Task-D019 信息架构收敛）；**已进入发布阶段（P3）** —— Task-E018 容器化产物 + Task-E019 上线安全加固（CORS / HTTPS+HSTS / Redis 认证）已落地，待 Docker 引擎就绪补跑容器全链路验收。**2026-11-17 结构工程化改造（P0 四项）已完成**：springdoc 顶级键修正 + 生产 profile 隔离、GitHub Actions CI 上线、前端 Vitest 最小测试（24 用例）、后端包名迁移 `com.example.techcommunity` → `com.fuljack.community`。**P1 结构可讲性改造已完成（4 项全部落地，2026-11-18）**：数据库迁移由 Flyway 接管（`db/migration/V1__baseline.sql` + 老库 baseline 兼容）、OpenAPI 契约导出（`docs/openapi/openapi.json` + `frontend/src/types/generated.ts` + CI 漂移检测）、后端按业务域垂直切包（8 个业务域 + `common`/`infra`）、前端按业务域垂直切（`app` / `features` 6 域 / `shared` / `admin`）。前后端结构叙事现已一致。**P1 端到端验收已通过（2026-11-18，12 项全通过 / 0 失败 / 0 无法验证）**：后端 `mvn -B verify` 34 用例 0 失败；OpenAPI 契约与生成类型 md5 零漂移，`npm run gen:types` 重生成后字节不变；Flyway 全新建库迁移成功、老库 baseline 兼容分支不重跑 V1；真实 SQL 路径 4 个公开读接口与 5 个鉴权管理接口全部 `code=200`，留言写入读回正常；启动日志中 SQL 绑定异常 / 类型别名 / 语法错误命中均为 0；前端 `npm run test` 24 用例全绿、`npm run build` 通过，预览下 `/` `/projects` `/blog/*` `/admin/login` `/resume` `/search` 全 200。 **2026-11-24 水平扩展第一步（Task-E021）已完成代码与文档改造**：持久层由 SQLite 迁回 **MySQL 8.0**（InnoDB / utf8mb4 / utf8mb4_0900_ai_ci），Flyway 以 `V1__baseline.sql` 承接版本化建表，`mysql` 服务纳入 compose（健康检查 + `./.data/mysql` 数据卷 + `depends_on: service_healthy`），backend 去文件化、连接信息全部走 `MYSQL_*` 环境变量，MyBatis-Plus 方言改 `DbType.MYSQL` —— 后端自此无状态，可横向复制多实例。验证：`mvn -B clean verify` 34 用例全绿、`docker compose config` 两种 profile 均 exit 0；容器内真实读写待 Docker 引擎可用后补跑。 **2026-11-26 水平扩展第二步容器侧改造（Task-E022）已完成配置与文档**：backend 去掉固定容器名、`ports` 改 `expose`、Nginx 由静态 `upstream` 改为 `resolver 127.0.0.11` + 变量 `proxy_pass`，`docker compose up -d --scale backend=N` 自此可用且流量真正分摊；`nginx -t` 两份配置实测通过、`docker compose config` 两种 profile 均 exit 0，多副本运行期验收（分摊 / SSE / 跨副本限流）待引擎恢复后补跑。 **2026-11-26 水平扩展第三步（Task-E023）已完成并实测通过**：Redis 由单节点升级为 **Sentinel 主从（1 主 + 2 从 + 2 哨兵，quorum=2）**，后端切 Lettuce Sentinel 模式后自动跟随 `+switch-master`，故障转移无需重启；`sentinel failover` 实测 30 秒内完成主节点切换，两从自动改挂新主并 `master_link_status:up`，切换期间 `/api/test/redis` 经 Nginx 连续 3 次 200。链路中最后一处单点故障（Redis）至此消除；编排切 Swarm / K8s 未做，仍在单机 compose 上运行。

## 已完成

- [x] 项目初始化
- [x] 技术栈确定
- [x] Task-A001 初始化前端工程（Vue3 + Vite + TS + Tailwind + Pinia + Router）
- [x] Task-A002 初始化后端工程（Spring Boot 3 + MyBatis Plus + SQLite + Redis + JWT + springdoc）
- [x] Task-F001 结构与工程化改造（2026-11-17）：springdoc 顶级键修正 + `application-prod.yml` 关闭文档端点 + compose 默认 `prod` profile + nginx 双段 404 兜底；新增 `.github/workflows/ci.yml`；前端 Vitest（`utils/sse.ts` 纯函数抽取 + 24 用例全绿）；包名迁移 `com.fuljack.community`（101 个 Java 文件 / 287 处引用，`mvn -B clean verify` 33 用例全绿）。容器侧复验（2026-11-17 17:47）：镜像重建后三服务 healthy、后端启动日志 `The following 1 profile is active: "prod"`、`docker compose exec frontend nginx -t` syntax ok、首页 200 / `/api/profile` 200、经 nginx 的 `/v3/api-docs` 与 `/swagger-ui/index.html` 均 404 `Not Found`、直连 8080 返回业务 404 JSON
- [x] Task-A003 数据库初始化与种子数据：6 张表 + admin/profile/project/article 种子，`backend/src/main/resources/db/init.sql`（该文件已于 2026-11-17 转写为 Flyway `V1__baseline.sql` 并删除）
- [x] 切换数据库：MySQL → **SQLite 3**（零运维单文件库 `.data/sqlite/tech_community.db`）—— **已于 2026-11-24 迁回 MySQL 8.0，见 Task-E021**
- [x] Task-A004 后端启动期自动执行 init.sql：`spring.sql.init.mode=always` + `schema-locations=classpath:/db/init.sql`（Task-B006 引入）—— 2026-11-17 起由 Flyway 接管，2026-11-24 起 `mode=never`，`init.sql` 已删除
- [x] 首页开发（Task-B004）
- [x] 个人介绍页（Task-B005）
- [x] 项目展示页（Task-B006）
- [x] 博客模块（Task-B007）：列表 + 详情 + Markdown + TOC + 阅读进度条 + 浏览量 +1
- [x] 管理端登录（Task-B008）：JWT + BCrypt + 路由守卫 + axios 拦截器
- [x] Task-C012 后台编辑器（M11）：文章 / 项目 CRUD + 实时预览
- [x] Task-C009 简历页 + PDF 导出（M8）：`/resume` + html2pdf.js + 打印兜底
- [x] Task-C010 留言板（M9）：后端 Message 模块 + Redis 滑动窗口限流 + 前台留言板 + 管理端留言管理
- [x] Task-C011 访问统计（M10）：Redis PV/UV 计数 + 页面维度统计 + 管理端 Dashboard 可视化
- [x] Task-C013 搜索功能（M7）：`SearchBar` 组件（300ms 防抖）+ `HighlightText` 关键字高亮 + `SearchView` 结果分组（项目 / 文章）+ 站内入口（首页 / 项目页 / 博客页）
- [x] 全站导航栏（`SiteNav` + `SiteLayout`）：所有前台页面统一顶部导航，任意页面一键回首页；404 页也纳入
- [x] Task-C014 主题切换（M12）：`darkMode: 'class'` + `stores/theme.ts`（light / dark / system 三档）+ `ThemeToggle.vue` 切换按钮 + 全站 `dark:` 变体适配
- [x] 首页 Hero 动画（Day 10）：`@vueuse/motion` 进场动画 + 滚动视差
- [x] SEO 动态 title/description（Day 10）：路由 `afterEach` 按元信息改写 `document.title` / `<meta description>` + 详情页数据驱动覆盖
- [x] P2 设计定稿（2026-11-04）：范围收缩为**仅 AI 个人助手（M6）**，且改为**访问者可用（无需登录）**；取消 Task-D016（AI 摘要 / 自动标签）及 `/api/admin/ai/summary`、`/api/admin/ai/tags`；相关文档同步（PROJECT_DESIGN § 三 / § 六 / § 九、FUNCTION_REQUIREMENTS § 三.3 / F06 / Task-D015·D016·D017 / § 六、API_DOCUMENT § 四 / § 八 / § 九、DEVELOPMENT_PLAN Day 12、TECH_STACK § 四、本文档）
- [x] Task-D015 · LLM 接入（P2）：`LLMClient` 走 OpenAI 兼容协议流式（`/v1/chat/completions`，`stream:true`）；连接 5s / 首 token 20s / 整体 60s 超时；401·429·5xx·超时统一抛 `LLMException` 且不透传上游原文；key 仅走环境变量 `LLM_API_KEY`，未配置时 `isAvailable()=false` 上层静默降级；日志 key 打码 `sk-***`；单元测试覆盖缺 key / 正常流式 / 401 三例
- [x] Task-D017-1 · RagService（P2）：关键词提取（去控制字符与中英标点、去停用词、长度 ≥2、最多 8 个）+ 三类路由（个人 → profile 整篇 / 项目 → project top5 / 技术 → article top3，命中即合并）+ 打分（标题 ×3 · 副标题摘要标签 ×2 · 正文 ×1，同分按 `create_time DESC`）+ 预算裁剪（800 / 1000 / 700，总 ≤2500 字）+ 零命中 `EMPTY` 不调 LLM + 语料白名单（仅 profile / project / article）
- [x] Task-D017-2 · AiChatController（P2）：`POST /api/ai/chat` 公开无鉴权（`/api/ai/**` 不在 `AuthInterceptor` 范围）；SSE 帧序 `sessionId → content → references → [DONE]` + 15s 心跳；三级限流 L1 5s（`42902`）/ L2 单 IP 日 30 次 / L3 全站日 500 次（`42903`），失败一律 HTTP 200 + 业务码；`sessionId` 正则校验与重生成、Redis 上下文 `LTRIM -6 -1` + TTL 1800s；缺 key / LLM 异常 / 首 token 超 20s 流式兜底 + `[DONE]`；断连即中断上游读取；Redis 不可用降级放行
- [x] Task-D017-3 · 前端 `/ai` 页面（P2）：路由级 `AIChatView` + `SiteNav` 入口；`stores/chat.ts`（sessionId / messages / streaming / abortController + sessionStorage 节流落盘）；`api/ai.ts` 手写 SSE 解析（`\n\n` 切帧、剥 `data:`、忽略注释帧、按 Content-Type 分流业务码）；打字机渲染 + 引用卡片 + 停止生成 / 新对话 + 三种状态气泡 + `aria-live`；Markdown 走 `MarkdownViewer({html:false})`，链接白名单 + `rel="noopener noreferrer"`
- [x] Task-D017-4 · 联调与验收（P2）：42903 两类额度前端气泡与「当天不可重试」、停 Redis 降级（单轮问答可用 / 限流放行 / 页面无报错）、无痕新 profile 无 token 全链路（请求头无 `Authorization`、SSE 正常流式、首帧 `sessionId` 生效）、XSS 与渲染安全、性能优化（AIChatView 路由级懒加载 + MarkdownViewer / html2pdf code-splitting）全部留证
- [x] Task-D019 信息架构收敛（2026-11-07）：取消全站顶栏 `SiteNav`，`/about` 并入首页 Section 01 `#about`（AboutView 删除，路由改 `redirect`），首页恢复 6 段单页叙事；主题切换与「返回首页」降级为左右上角浮动入口（`print:hidden`）
- [x] Task-E018 容器化产物（2026-11-08）：后端 `backend/Dockerfile`（Maven 多阶段构建 → JRE 17 运行，非 root `appuser`，`/app/data` 存 SQLite，healthcheck 打 `/api/profile`）、前端 `frontend/Dockerfile` + `frontend/nginx.conf`（SPA 回退 / `/assets` 30d immutable / `index.html` no-store / `/api` 反代 / **SSE 段关闭缓冲**）、`docker-compose.yml` 三服务（redis + backend + frontend）含健康检查与 `service_healthy` 启动顺序、`.env.example` 密钥模板、双向 `.dockerignore`；`application.yml` 新增 `SQLITE_PATH` / `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` 占位符（默认值不变，本地开发无感）
- [x] Task-E019 上线安全加固（2026-11-11）：补齐三项上线硬缺口 —— ① **CORS 白名单化**（移除 `allowedOriginPatterns("*")`，改 `app.cors.allowed-origins` / `CORS_ALLOWED_ORIGINS` 精确来源，含通配符条目丢弃并 WARN，白名单为空即不注册 CORS 映射）；② **HTTPS + HSTS**（新增 `frontend/nginx-https.conf` + compose `https` profile：80 全量 301 → 443 TLSv1.2/1.3 + HSTS 1 年 + `nosniff`/`X-Frame-Options`/`Referrer-Policy`/`Permissions-Policy`）；③ **Redis 认证**（`REDIS_PASSWORD` 非空时 compose 以 `--requirepass` 启动、healthcheck 带 `--no-auth-warning` 适配）。默认 HTTP 部署行为零变化；`mvn package` / `npm run build` / `docker compose config`（默认与 `--profile https`）全部通过
- [x] Task-E021 持久层迁 MySQL（2026-11-24，水平扩展第一步）：`mysql-connector-j` + `flyway-mysql` 依赖、`application.yml` 数据源/Flyway 段改写、`V1__baseline.sql` 重写为 MySQL 非幂等 DDL（7 表 + 12 索引 + 种子）、`DbType.MYSQL`、compose 新增 `mysql` 服务（`mysql:8.0` + 健康检查 + `./.data/mysql` + 启动顺序）、`backend/Dockerfile` 去 `SQLITE_PATH`、`OpenApiContractTest` 改 H2（`MODE=MySQL`）、新增 SQLite→MySQL 数据迁移路径说明（`db/migration/README.md` §9）
- [x] Task-E022 后端多副本运行（2026-11-26，水平扩展第二步·容器侧）：compose 去 backend `container_name`、`ports: 127.0.0.1:8080` → `expose: "8080"`；`frontend/nginx.conf` 与 `nginx-https.conf` 删 `upstream backend_upstream`，改 `resolver 127.0.0.11 valid=10s ipv6=off` + `set $backend_pool backend:8080` + 变量 `proxy_pass`（字面量域名只解析一次会让扩容失效）；`.env.example` 的 `DB_POOL_MAX_SIZE` 注释改为多副本容量公式。验证：`nginx -t` 两份配置 successful、`docker compose config` 两 profile exit 0；多副本运行期实测待引擎
- [x] Task-E023 Redis 升级为 Sentinel 主从高可用（2026-11-26，水平扩展第三步）：单节点 `redis` → `redis`（主）+ `redis-replica-1/2` + `redis-sentinel-1/2` 五服务，`quorum=2`；数据卷由 `./.data/redis` bind mount 改三个命名卷（Windows bind mount 下副本全量同步稳定失败）；sentinel 显式 `resolve-hostnames yes`；`application.yml` 新增可选 `spring.data.redis.sentinel.master/nodes`（留空即回退单机直连、本地开发零影响）；`.env.example` 补 `REDIS_SENTINEL_MASTER` / `REDIS_SENTINEL_NODES`。验证：八组服务全部 healthy、主从 `connected_slaves:2` 且 `lag=0`、`sentinel failover` 30 秒内完成、后端零重启自动跟随

## 当前任务

**Task-E023 · Redis 升级为 Sentinel 主从高可用（2026-11-26，水平扩展第三步；代码、配置、容器实测与文档同步均已完成）**

- **背景**：第一步把持久层外移到 MySQL、第二步让 backend 可以复制 N 副本之后，链路里还剩**一处单点：Redis**。它承载的东西比“缓存”重得多 —— AI 会话上下文 `ai:chat:ctx:*`、三级限流键（L1 单用户 5s / L2 单 IP 日配额 / L3 全站日预算）、PV/UV 计数。Redis 一挂，N 个 backend 副本会**同时**失去会话与限流能力：多轮对话串不起来，限流直接放行（这是安全问题，不只是体验问题）。所以第三步不是继续堆副本，而是把共享中间件本身做成高可用。
- **方案选型（为什么 Sentinel 而不是 Cluster）**：本项目 Redis 里的键全是短生命周期小对象（会话上下文、计数器、限流键），单机内存足够，**没有分片需求**；Cluster 至少要 6 节点并带来槽位/跨槽多键的治理成本，收益不成比例。选 **Sentinel 主从：1 主 + 2 从 + 2 哨兵（quorum=2）** —— 单节点宕机能在秒级自动恢复，且哨兵本身也用两个实例避免“治单点的东西自己变成单点”。
- **改动清单**：
  - `docker-compose.yml`：原单个 `redis` 服务拆为五个 ——
    - `redis`（`container_name: tc-redis-master`）：主节点，`--appendonly yes`，`requirepass` 走条件分支（口令空则不加），宿主机映射 `127.0.0.1:${REDIS_HOST_PORT:-6380}:6379`；
    - `redis-replica-1` / `redis-replica-2`：`--replicaof redis 6379` + `--masterauth`，healthcheck 要求 **`role:slave` 且 `master_link_status:up`**（只 ping 通不能证明同步正常）；
    - `redis-sentinel-1` / `redis-sentinel-2`：启动时生成 `/tmp/sentinel.conf`，`sentinel monitor mymaster redis 6379 2`、`down-after-milliseconds 5000`、`failover-timeout 60000`、`parallel-syncs 1`、口令非空时补 `sentinel auth-pass`；**显式 `sentinel resolve-hostnames yes`**；不发布宿主机端口；
    - 数据卷：`./.data/redis` bind mount → 三个命名卷 `redis-data` / `redis-replica-1-data` / `redis-replica-2-data`。
  - `backend/src/main/resources/application.yml`：`spring.data.redis` 下新增可选 `sentinel.master` / `sentinel.nodes`（`${REDIS_SENTINEL_MASTER:}` / `${REDIS_SENTINEL_NODES:}`，**刻意不给默认值**）—— `nodes` 非空即走 Sentinel 拓扑发现，留空则完全回退原来的 `host`/`port` 单机直连，本地 IDE 开发行为零变化。
  - `.env.example`：新增 `REDIS_SENTINEL_MASTER=mymaster`、`REDIS_SENTINEL_NODES=redis-sentinel-1:26379,redis-sentinel-2:26379`（注释说明留空 = 单机模式）、`REDIS_HOST_PORT=6380`（原 6379 常被本机 Windows 版 redis-server 占用）。
  - **零 Java 代码改动**：`ArticleServiceImpl` / `MessageServiceImpl` / `StatsServiceImpl` / `RedisUtil` / `TestController` 都只注入 `StringRedisTemplate`，Lettuce 的 Sentinel 支持由 Spring Boot 自动配置接管，切换拓扑不需要改业务代码 —— 这正是当初统一走 `RedisUtil` 的收益。
- **四个非显然的坑（都已在本轮踩到并修掉）**：
  1. **主节点服务名仍叫 `redis`**：不改成 `redis-master`，否则 `REDIS_HOST=redis` 与本地 `docker compose up -d mysql redis` 的开发路径都要跟着改。容器名可以叫 `tc-redis-master`，服务名不行。
  2. **Windows 上 Redis 数据不能再用 bind mount**：副本首次全量同步时主节点会把 RDB 落盘再让副本加载，Docker Desktop(Windows) 的 bind mount 上“同一进程刚写出的文件立刻读回”不成立，两从会稳定卡在 `Failed trying to load the MASTER synchronization DB from disk` 无限重连、healthcheck 永远 failing。换命名卷后一次通过。
  3. **`resolve-hostnames` 必须显式打开**：Redis 6.2+ 默认 `resolve-hostnames no`，`sentinel monitor mymaster redis 6379 2` 里写主机名会直接 FATAL 退出。
  4. **口令要四处同步**：主节点 `requirepass`、从节点 `requirepass` + `masterauth`、哨兵 `sentinel auth-pass`、客户端 `spring.data.redis.password`。少一处，故障转移后连上的新主就会 `NOAUTH`。
- **验证（本机 Docker Engine 29.7.2，全部为真实容器实测）**：

  | 项 | 结果 |
  | --- | --- |
  | `docker compose config`（默认 / `--profile https`） | exit 0，八组服务、哨兵 `monitor`/`auth-pass` 条件分支、三个数据卷、`depends_on` 链均正确解析 |
  | 启动链 | `mysql + redis 主 healthy → redis 从×2 + 哨兵×2 healthy → backend healthy → frontend`，`docker ps` 全部 10 个容器 `Up (healthy)` |
  | 主从复制 | 主 `connected_slaves:2`，两从 `state=online`、`lag=0`，三节点 `master_repl_offset` 一致（101683） |
  | 哨兵互相发现 | 两哨兵各看到对方 + 2 个从，`get-master-addr-by-name mymaster` 返回同一地址 |
  | 故障转移演练 | `sentinel failover mymaster` → OK，30 秒内完成：主从 `172.18.0.9` 切到 `172.18.0.6`，两从自动 `replicaof` 新主、`master_link_status:up` |
  | 后端自动跟随 | 切换后经 Nginx 打 `/api/test/redis` 连续 3 次 200（`connected:true`、`set/get` 正常），**backend 三个副本均未重启**；新主上可见 2 条 Lettuce 连接 |

- **已知遗留（如实记录）**：
  - 采用**异步复制**、未启用 `min-replicas-to-write` / `WAIT`：故障转移可能丢掉最后几百毫秒的写入。丢的是会话上下文与限流计数这类可重建数据，业务可接受；换成同步复制会拖慢每一次写，不划算。
  - 故障转移期间（判定下线 5s + 提升 + 客户端刷新拓扑）存在**秒级不可写窗口**，期间写入请求会报错。属于哨兵模式的固有语义，未做客户端重试兜底。
  - **`REDIS_PASSWORD` 非空分支未实测**：本轮 `.env` 里 `REDIS_PASSWORD` 为空，四处口令同步只过了 compose 插值校验，未做容器内真实认证验证。带口令上线前须复跑 DEPLOYMENT §11.3。
  - 8 小时长稳、主从延迟压测、跨主机部署均**未做**，本轮只做单机短时验证。
  - ~~**编排切 Swarm / K8s 未做**~~ —— **Swarm 分支已于 2026-11-26 落地（Task-E025）**：生产编排由单机 compose 切到 `docker stack deploy`，3 副本 `tc_backend` 与 8 个服务全部收敛，链路冒烟 / SSE / 哨兵寻址全通过，详见 [DEPLOYMENT.md](./DEPLOYMENT.md) §十二；K8s 分支仍未做。
  - **单节点 Swarm 的主机级单点仍在**：当前 1 manager / 0 worker。已解决的是**进程级**容灾（容器崩溃自愈、副本补位、滚动发布不中断），主机宕机仍全站不可用。
  - **`./uploads` 仍是 bind mount**：Swarm 单节点可用；一旦加 worker 节点，各节点看到的是本机目录、上传文件不共享。需共享存储（NFS / CephFS），与「不用云 OSS、用服务器本地磁盘」的偏好冲突，待拍板。
  - **Flyway 多副本并发迁移未加固**：3 副本同时启动靠数据库锁 + 「先单实例起一次」的人工约定规避；本次导入数据后 `V1` 已存在、无新迁移，未触发竞争。
- **文档同步**：`docs/DEPLOYMENT.md`（拓扑图改八组服务、端口表、§五数据持久化改命名卷、§六健康检查与启动顺序、新增 §6.2 Redis Sentinel 主从高可用、§九排障补 6 条、§10.2 Redis 认证重写为四处口令同步表、§11.3 实测记录）、`docs/DOCKER_SETUP.md`（容器名 `tc-redis-master`、宿主机端口 6380、新增 Redis 主从哨兵运维小节、数据持久化改命名卷）、`docs/TECH_STACK.md`（3.4 扩为「Redis 7 + Sentinel 主从」、架构图与安全基线）、`README.md`（技术栈、容器清单、启动顺序、横向扩容表补 Redis HA 行、常用命令）、`docs/PROBLEM_RESOLUTION.md`（本轮新增两条经验）、本文档。

**Task-E021 · 持久层由 SQLite 迁回 MySQL 8.0（2026-11-24 代码与文档完成；2026-11-26 引擎恢复后容器内实测已补）**

- **背景**：SQLite 单文件库把后端钉在「单实例 + 本地磁盘」上，无法横向扩容 —— 多副本会各写各的库、Flyway 版本表也会分叉。水平扩展第一步必须先把状态外移到独立数据库。这也让项目回到最初的技术选型口径（MySQL 8.0），SQLite 仅作为轻量本地库的历史阶段。
- **技术约定（本轮定版）**：MySQL 8.0 / InnoDB / `utf8mb4` + `utf8mb4_0900_ai_ci`；原以 `TEXT` 存 JSON 的字段（`project.gallery` / `article.tags` / `profile.skills` 等）**保持 `TEXT` + 应用层序列化不变**，不换 `JSON` 类型；时间字段统一 `DATETIME` 且**继续由应用层维护**（不引入 `ON UPDATE CURRENT_TIMESTAMP`，与实体侧 `String` 时间字段一致）；`mysql-connector-j` 版本交给 Spring Boot BOM，Flyway 额外引入 `flyway-mysql` 模块；`V1__baseline.sql` 改写为 MySQL **非幂等** DDL 并保留原种子数据，沿用原文件名与 `baseline-version=1` 配置（MySQL 为全新空库）。
- **改动清单**：
  - `backend/pom.xml`：新增 `flyway-mysql`（BOM 管版本）与 `h2`（test scope，仅契约测试用），新增 `mysql-connector-j` 运行依赖。
  - `backend/src/main/resources/application.yml`：`datasource` 换 `com.mysql.cj.jdbc.Driver` + `jdbc:mysql://${MYSQL_HOST:127.0.0.1}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:tech_community}`（`useUnicode` / `characterEncoding=utf8` / `useSSL=false` / `allowPublicKeyRetrieval=true` / `serverTimezone=Asia/Shanghai` / `rewriteBatchedStatements=true`），账号走 `MYSQL_USER` / `MYSQL_PASSWORD`；Hikari 池参数环境变量化（`DB_POOL_MAX_SIZE` / `DB_POOL_MIN_IDLE`）；`spring.sql.init.mode=never`；`flyway` 段 `enabled=true` / `locations=classpath:db/migration` / `baseline-on-migrate=true` / `baseline-version=1` / `validate-on-migrate=true` / `clean-disabled=true`。
  - `db/migration/V1__baseline.sql`：296 行 MySQL DDL，7 表 + 12 索引 + 原种子（`admin` 1 / `profile` 1 / `project` 3 / `article` 3，`sys_config` 不灌种子）；主键 `BIGINT NOT NULL AUTO_INCREMENT`、状态 `INT`、JSON 语义字段 `TEXT + DEFAULT ('[]') / DEFAULT ('{}')`、`slug` 收到 `VARCHAR(191)`（utf8mb4 下唯一键键长约束）、大文本用 `MEDIUMTEXT`、每表显式 `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci`。
  - `db/migration/V0__template.sql.template`：模板同步改为 MySQL 8.0 口径（含场景 A~E 示例），仍为 `.template` 后缀不参与迁移。
  - `infra/config/MybatisPlusConfig.java`：分页方言 `DbType.SQLITE` → `DbType.MYSQL`。
  - `backend/Dockerfile`：移除 `SQLITE_PATH` 与 `mkdir -p /app/data`，改为 `MYSQL_PORT` / `MYSQL_DATABASE` 默认值，注释声明业务数据全部在 MySQL 侧、容器内不落库文件。
  - `docker-compose.yml`：新增 `mysql` 服务（`mysql:8.0`、`--character-set-server=utf8mb4 --collation-server=utf8mb4_0900_ai_ci --default-time-zone=+08:00`、`./.data/mysql:/var/lib/mysql`、`mysqladmin ping` 健康检查 10s/5s/40s/12 次、仅绑 `127.0.0.1:${MYSQL_HOST_PORT:-3307}`）；backend 改 `depends_on: mysql(service_healthy) + redis(service_healthy)`，环境变量换 `MYSQL_HOST=mysql` / `MYSQL_PORT` / `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD` / `DB_POOL_*`，移除 `SQLITE_PATH` 与 `tc-sqlite` 卷；服务注释改为「Spring Boot（无状态，可横向复制多实例）」。
  - `.env.example`：新增 MySQL 段（`MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD` / `MYSQL_ROOT_PASSWORD` / `MYSQL_HOST_PORT` / `DB_POOL_MAX_SIZE` / `DB_POOL_MIN_IDLE`）。
  - `db/init.sql` 删除，`db/migration/` 成为唯一建表入口。
  - `contract/OpenApiContractTest.java`：不再落 `.db` 文件，改 `jdbc:h2:mem:openapi_contract;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1`，由 `@DynamicPropertySource` 覆盖 `spring.datasource.*`，进程退出即销毁 —— 契约测试依旧不依赖 MySQL / Redis / LLM。
  - 代码注释口径：`SysConfig.java`（时间字段 Java 侧 `yyyy-MM-dd HH:mm:ss` 承载）、`RagServiceImpl.java`（`LIKE` 粗筛不再绑定 SQLite）两处改写。
- **迁移路径（一次性，写入 `db/migration/README.md` §9）**：路径 A —— `sqlite3 .dump` 过滤掉 `CREATE TABLE` / `CREATE INDEX` / `flyway_schema_history`，或逐表 `sqlite3 -header -csv` 导出后 `LOAD DATA LOCAL INFILE`；路径 B —— 按 V1 种子格式手写 `INSERT`（显式写 `id` 保留原主键、时间用 `strftime('%Y-%m-%d %H:%M:%S', ...)` 规整）。导入后三条验收：逐表 `COUNT(*)` 比对、`ALTER TABLE <t> AUTO_INCREMENT = <max_id+1>`、打业务接口确认读写。已有数据的库启动时由 Flyway 打 `BASELINE` 跳过 V1。
- **验证**：
  - `mvn -B clean verify` → **BUILD SUCCESS**，`Tests run: 34, Failures: 0, Errors: 0`；Flyway 在 H2 MySQL 兼容模式下建出 `flyway_schema_history` 并成功执行 V1（证明脚本语法与顺序可在 MySQL 方言下跑通）。
  - `docker compose config` 默认 profile 与 `--profile https` 均 **exit 0**（含 `mysql` 服务解析、`${MYSQL_*}` 插值、`depends_on.condition`）。
- **未做（环境限制，如实记录）**：本机 Docker 引擎不可用，未做容器内 MySQL 真实读写实测；本机 `MySQL84` 服务**未启动、未连接**，所有「连库成功」类结论均未在真实 MySQL 实例上验证 —— 上述两条验证只覆盖 `docker compose config` 解析与 H2 兼容模式下的 DDL 可执行性。引擎就绪后需补：`docker compose up -d` → backend 日志 `Successfully applied 1 migration` → `/api/profile` 与 `/api/articles` 200。
- **文档同步**：`README.md`、`backend/README.md`、`docs/DATABASE_DESIGN.md`（整体改 MySQL 方言 + 差异说明）、`docs/TECH_STACK.md`、`docs/DEPLOYMENT.md`（新增 §5.1 SQLite→MySQL 迁移路径 + 排障 6 条）、`docs/DOCKER_SETUP.md`（整体重写）、`docs/PROJECT_DESIGN.md`、`docs/DEVELOPMENT_PLAN.md`、`docs/API_DOCUMENT.md`（`backendStack` → `["Spring Boot","MySQL","Redis"]`）、`docs/openapi/README.md`、`db/migration/README.md`、`.env.example`、本文档。


**Task-E019 · 上线安全加固（2026-11-11，已完成并验收）**

- **目标**：把上线前审查出的三项硬缺口补齐 —— CORS 通配 + 携带凭据、HTTPS/HSTS 零配置、Redis 无密码；同时不改变默认 `docker compose up -d` 的 HTTP 部署行为。
- **新增文件**：
  - `frontend/nginx-https.conf`：80 端口除 `/healthz`（容器探针直出 200）外全量 `301` → HTTPS；443 端口 `TLSv1.2 TLSv1.3` + 现代 ECDHE 套件 + `shared:SSL:10m` 会话缓存 + `ssl_session_tickets off`；`add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always`；SSE 免缓冲三件套 / `/api/` 反代 / `/assets/` 30d immutable / `index.html` no-store / SPA 回退与 HTTP 版保持一致。
  - `certs/`（运行时目录，`fullchain.pem` + `privkey.pem`，已在 `.gitignore` 排除）。
- **改动文件**：
  - `config/WebConfig.java`：删除 `allowedOriginPatterns("*")`，改为 `@Value("${app.cors.allowed-origins:}")` 注入逗号分隔白名单；含 `*` 或非 `http(s)://` 条目丢弃并打 WARN；白名单为空时**不注册任何 CORS 映射**（安全缺省）；保留 `allowCredentials(true)` + `maxAge(3600)` + 方法集 `GET/POST/PUT/DELETE/OPTIONS/PATCH`；新增 `parseOrigins()`（去尾斜杠 / 去重 / 只留绝对来源）。
  - `application.yml`：新增 `app.cors.allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://127.0.0.1:5173,http://localhost:8082,http://127.0.0.1:8082}`；`redis.password` 补注释「留空不下发 AUTH」。
  - `docker-compose.yml`：redis 启动命令改 `sh -c` 条件分支（口令非空 → `--requirepass`，为空 → 无密码），healthcheck 同步条件判断 + `--no-auth-warning`；新增 `profiles: ["https"]` 的 `frontend-https` 服务（复用前端镜像，`${HTTPS_PORT:-443}:443` + `${WEB_PORT:-8082}:80`，只读挂载 `./certs` 与 `nginx-https.conf`）；backend `environment` 补 `CORS_ALLOWED_ORIGINS: ${CORS_ALLOWED_ORIGINS:-}` 透传（此前只在 `.env.example` / `application.yml` 声明，**生产在 `.env` 里配了也进不了容器**，属第一版遗漏）。
  - `frontend/nginx.conf`：HTTP 版补齐 `nosniff` / `X-Frame-Options` / `Referrer-Policy` / `Permissions-Policy`（HTTP 下不发 HSTS）。
  - `.env.example`：新增 `HTTPS_PORT` / `CORS_ALLOWED_ORIGINS`；`REDIS_PASSWORD` 注释改为「生产必须设置，`openssl rand -base64 32`」；补证书命名约定与自签示例。
  - `.gitignore`：追加 `certs/`、`*.pem`（`git check-ignore` 已验证生效）。
- **验证**：
  - `mvn -f backend/pom.xml -DskipTests package` → BUILD SUCCESS（1m24s，exit 0）；`npm run build` → exit 0；`docker compose config`（默认 / `--profile https`）均 exit 0。
  - CORS 运行时实测：白名单来源回显 + `Access-Control-Allow-Credentials: true`；非白名单来源被拒（403）；白名单为空或误配 `*` 时**完全不发 CORS 头**；预检 `OPTIONS` 返回方法集 + `authorization` 头 + `Max-Age: 3600`。
  - Redis 实测：口令为空时无 `NOAUTH` 告警、读写正常；口令非空（临时 6380 带 `--requirepass` 实例）认证通过、告警 0 行。
- **未验证（受环境限制）**：本机 Docker Desktop Linux 引擎异常（`docker ps/images/info` 均 500），无法 `docker compose up` 实测；本机无 nginx，`nginx -t` 未执行；HTTPS 真实链路（301 / HSTS / TLS 握手）需证书环境验证。
- **附带发现（已修复）**：`/api/test/redis` 测试端点 `set(key, value, 30)` 被 Redis 客户端重载解析为 `SETRANGE`（写入 30 个 `\x00` 前缀、无 TTL）。已改为 `set(key, "pong", 30, TimeUnit.SECONDS)`，并补齐成功分支缺失的 `connected: true` 字段。容器实测：修复前 `STRLEN=34`、`GET` 返回 30 个 `\x00` + `pong`、`TTL=-1`；修复后 `STRLEN=4`、`GET=pong`、`TTL=30`，键按 TTL 自动过期。
- **状态**：✅ 三项已补齐并通过构建与协议层实测；容器级 HTTPS 链路仍未回归（Docker 引擎已于 2026-11-26 恢复，待 `--profile https` 窗口）。

**Task-E018 · Docker 部署（2026-11-08，产物完成，容器全链路待 Docker 引擎可用）**

- **目标**：一条 `docker compose up -d --build` 起全栈；LLM Key 只在运行时注入、不进镜像层；健康检查 + 启动顺序保证前端不会把 502 吐给访客。
- **新增文件**：
  - `backend/Dockerfile`：阶段 1 `maven:3.9-eclipse-temurin-17` 先 `dependency:go-offline` 再 `package`（依赖层缓存，改源码不再重下依赖）；阶段 2 `eclipse-temurin:17-jre-jammy`，装 `curl`（healthcheck 用）与 `tzdata`，非 root `appuser(10001)`，`/app/data` 留给 SQLite 卷，`ENTRYPOINT exec java $JAVA_OPTS -jar /app/app.jar`；`HEALTHCHECK` 打 `http://127.0.0.1:8080/api/profile`。
  - `frontend/Dockerfile`：阶段 1 `node:22-alpine` → `npm ci` → `npm run build`（含 `vue-tsc`，类型不过则镜像失败）；阶段 2 `nginx:1.27-alpine`，`HEALTHCHECK` 打 `/healthz`。
  - `frontend/nginx.conf`：`upstream backend_upstream`（keepalive 16；**2026-11-26 Task-E022 起已改为 `resolver` + 变量 `proxy_pass`**，见「最近更新」）；`location = /api/ai/chat` 单独段配 `proxy_buffering off` + `proxy_cache off` + `chunked_transfer_encoding on` + `X-Accel-Buffering: no` + `read_timeout 300s`；`location /api/` 常规反代（read 60s，`client_max_body_size 20m`）；`/assets/` 30d immutable；`location = /index.html` 强制 `no-store`；`try_files $uri $uri/ /index.html` 兜 SPA；`server_tokens off`。
  - `backend/.dockerignore`、`frontend/.dockerignore`：排除 `target/` `data/` `node_modules/` `dist/` `.env*`（`node_modules` 不排会导致上下文搬运几十万文件）。
  - `.env.example`：`WEB_PORT` / `JWT_SECRET` / `CONFIG_SECRET` / `LLM_*` / `REDIS_PASSWORD` / `JAVA_OPTS` 模板，注释标明「存过 key 后不要换 `CONFIG_SECRET`，否则旧密文解不开」。
  - `docs/DEPLOYMENT.md`：拓扑、端口表、首次部署、环境变量、数据持久化与本地库搬迁、健康检查与启动顺序、Nginx 关键点、运维命令、排障表、本机验证记录。
- **改动文件**：
  - `docker-compose.yml`：由「仅 redis」扩为三服务（`name: ai-tech-community`）。redis 保留 `redis:7-alpine` + AOF + `./.data/redis`，端口收窄为 `127.0.0.1:6379`；backend 注入 `SQLITE_PATH=/app/data/tech_community.db`、`REDIS_HOST=redis`、`JWT_SECRET`、`CONFIG_SECRET`、`LLM_*`（`${LLM_API_KEY:-}` 从 `.env` 插值），挂 named volume `tc-sqlite:/app/data`，端口 `127.0.0.1:8080`；frontend 端口 `${WEB_PORT:-8082}:80`。启动链 `redis(healthy) → backend(healthy) → frontend`。
  - `application.yml`：`datasource.url` 改 `jdbc:sqlite:${SQLITE_PATH:${user.dir}/../.data/sqlite/tech_community.db}?...`，`spring.data.redis` 的 `host/port/password` 改占位符（默认仍是 `localhost` / `6379` / 空），**本地开发行为不变**。
- **验证**：
  - `docker compose config` exit 0（compose 语法、`.env` 插值、`depends_on.condition` 解析正常）。
  - `mvn clean package -DskipTests` BUILD SUCCESS 18.0s，产物 `target/tech-community-backend.jar` 79.7 MB，与 Dockerfile 拷贝路径一致。
  - **容器等价启动**：以显式 `SQLITE_PATH`（全新空库）+ `REDIS_HOST=localhost` + `TZ` + 同一组 `JAVA_OPTS` 启动 jar → 空库自动建表并写入种子（`profile` 单行读到真实数据），`GET /api/profile` 200、`GET /api/articles?page=1&size=2` 200，证明「空库首次启动」与 healthcheck 端点均成立；验证后进程已停、8080 恢复空闲、测试库已清理。
  - `init.sql` 复核：8 张表全部 `CREATE TABLE IF NOT EXISTS`，10 条种子全为 `INSERT OR IGNORE` → `sql.init.mode=always` 在容器重启时幂等。
- **未完成（环境阻塞）**：镜像构建与容器全链路未跑 —— Docker Desktop 进程可拉起，但 `wsl -l -v` 报无已安装发行版，`dockerDesktopLinuxEngine` 管道不存在，`docker info` 失败。需 `wsl --update` 并重启后再执行 `docker compose up -d --build` 与 `nginx -t`。

**Task-D019 · 信息架构收敛（2026-11-07，已完成）**

- **背景**：Task-C013 引入的 `SiteNav` 全站顶栏与 `UI_DESIGN.md` 原本的「单页纵向滚动」叙事相冲突 —— 首页本身就是 6 段长页面，顶栏再提供「首页 / 关于 / 项目 / 博客 / 简历」5 个平级入口，等于用多页结构肢解了单页叙事。
- **改动（前端）**：
  - `HomeView.vue`：新增 **Section 01 · 关于我（`#about`）**，内容为 `profile.about` Markdown（`MarkdownViewer` 异步组件，滚动接近该段时由 `IntersectionObserver` 触发加载，首屏不付 290 KB chunk 代价）+ 右侧「关注方向」标签列（`profile.focus`）；原 skills / projects / articles / messages / contact 依次后移为 02~06，编号与底色交替保持原节奏。
  - `SiteLayout.vue`：移除 `<SiteNav>`，改为两枚 `position: fixed` 浮动入口 —— 左上「← 首页」（仅非首页显示）+ 右上 `ThemeToggle`（全站），均 `print:hidden`，不做 sticky 条、不占布局高度。
  - `router/index.ts`：删除 `AboutView` 路由，`/about` 改为 `redirect: { path: '/', hash: '#about' }`；`scrollBehavior` 支持 hash（`{ el: to.hash, behavior: 'smooth' }`）与浏览器前进后退位置恢复。
  - `AiChatPanel.vue`：`ref.type === 'profile'` 的引用卡跳转由 `/about` 改为 `/#about`；`AdminDashboardView.vue` 的 PV 路径标签补充 `/#about`。
  - 删除 `components/layout/SiteNav.vue`、`views/AboutView.vue`。
- **验证**：`npm run build`（vue-tsc + vite build）通过，`HomeView` 12.53 KB / gzip 4.84 KB，`MarkdownViewer` 仍是独立 290 KB chunk（未进首屏）；Chrome headless 实测首页 6 个 section 全部渲染、`<nav>` 不存在、`/#about` 段渲染的是库内真实 `profile.about`（含 `<h1>` / `<h2>` 锚点 / 有序列表）、`/projects` 有「返回首页」+ 主题切换、`/about` 重定向后成为首页且不出现返回按钮；截图复核无遮挡 / 无破版。
- 文档同步：`UI_DESIGN.md`（§ 全站框架重写为「单页叙事 + 浮动入口」表）、`PROJECT_DESIGN.md`（路由表 + AI 助手入口说明）、`FUNCTION_REQUIREMENTS.md`（F02 / Task-B005 / C014 / D017-3 口径）、本文档。

**Task-D018 · API Key 改为管理页注入（2026-11-07，已完成）** · API Key 改为管理页注入（2026-11-07，已完成）**：密钥不再依赖启动环境变量，改为在管理端 `/admin/settings` 页面录入。

- 后端：新增 `sys_config` 表（init.sql + 实际库已建）、`CryptoUtils`（AES-256-GCM，密文前缀 `enc:v1:`）、`SysConfig` / `SysConfigMapper`、`LlmConfigService`（读取优先级 **db > yml/环境变量**，保存后立即 reload 热生效，温度 0~2 与 key 格式校验，日志与接口一律只出现 `sk-***`）、`AdminLlmConfigController`（`GET/PUT /api/admin/llm/config`、`POST /api/admin/llm/test`，受 `AuthInterceptor` 保护）；`LLMClient` 增加 `endpointBase` / `currentEndpoint()`，支持 base-url 热更新，未启用告警文案改为引导管理页。
- 前端：新增 `api/setting.ts`（`fetchLlmConfig` / `saveLlmConfig` / `testLlmConnectivity`，`code !== 200` 转 reject）、`views/admin/AdminSettingsView.vue`（密钥仅密码框录入、留空不修改、可一键清空、脱敏回显、状态徽标显示「AI 通道可用 / 未就绪」、连通性自测结果条）、路由 `admin-settings`、`AdminLayout` 侧栏「系统设置」入口。
- 验证：`mvn clean package -DskipTests` EXIT=0；`npm run build` 产出 `AdminSettingsView-*.js`；后端重启成功（PID 7724，8080），启动日志确认 `SELECT ... FROM sys_config` 正常、未配置时按预期 WARN 走兜底话术；数据库 `sys_config` 表存在且 0 行。
- 待补：真实 Key 经管理页录入后的端到端对话验证（需用户在页面录入自己的 Key，勿在对话中明文粘贴）；`CURRENT_STATUS` 之后按原计划进入 `Task-E018 Docker 部署` / `Task-E019 上线安全加固`（已完成）/ `Task-E020 README + 面试稿`。

## 下一步

1. **~~Task-E018 + E019 收尾~~（已完成，2026-11-12）**—— 引擎恢复后全链路已实测通过：`docker compose build` backend / frontend 均 Built、三服务 healthy、`nginx -t` successful、`/api/*` 反代与 SPA 回退全 200、SSE `chunked` + `X-Accel-Buffering: no` + 多帧分片、Redis 键与 SQLite 文件 restart 后保留；HTTPS 侧 `tc-frontend-https` healthy，8083→301、443 首页 200 + HSTS + 四项安全头、`/api/profile` 反代 200、TLSv1.2/1.3 握手成功、SSE 在 443 下仍真流式；CORS 空白名单预检 403 无 ACAO。`docs/DEPLOYMENT.md` §十一 的 ⛔ 两行已改 ✅ 并补 3 行新记录。
   - 遗留待办：`REDIS_PASSWORD` 非空状态下「整栈」启动**仍未复测**（2026-11-26 复核：`.env` 中 `REDIS_PASSWORD` 为空，Redis 主从哨兵的口令链路只做了 compose 插值校验）；`/api/test/redis` 测试端点的既有缺陷仍未修（见「已知遗留」）。
2. **水平扩展第二步 · 后端无状态化收尾**（承接 Task-E021）—— ① 图片上传从容器本地卷移到共享卷：`./uploads` bind mount（2026-11-13 已落地，本就不在容器卷里，多副本天然共享）；② 会话与限流状态全落 Redis：**已完成**（`ai:chat:ctx:*` + L1/L2/L3 三级限流键）；③ `docker compose up -d --scale backend=N` + Nginx 副本发现：**已完成（Task-E022，2026-11-26，含 3 副本运行期实测：30 次请求按 9/11/10 分散、SSE 帧完整、跨副本限流 42902、uploads 共享卷互读）**；④ `ai_chat_log` 异步/归档：**本轮不做** —— 全仓 grep `chat_log`/`ChatLog`/`ai_chat_log` 在 ai 域零命中，当前代码没有该表写入点，写放大尚未出现，等真有热点再异步化。
3. **~~水平扩展第四步 · 编排切 Docker Swarm / K8s~~（Swarm 分支已完成，2026-11-26，Task-E025）**（承接 Task-E023，代码零改动、只动部署）—— **Swarm 已落地**：`docker-stack.yml` + 8 个服务、`tc_backend 3/3`、10 个容器全 `healthy`，链路冒烟 / SSE / 哨兵寻址 / Redis 读写全通过，详见 [DEPLOYMENT.md](./DEPLOYMENT.md) §十二与本文档「最近更新」Task-E025。
   - Swarm（✅ 已落地）：`docker stack deploy` 复用现有 `docker-compose.yml` 的镜像与环境变量口径（去掉 `build`/`container_name`/`depends_on`，镜像改 tag 引用，`deploy.replicas`/`restart_policy`/`update_config` 接管副本、自愈与滚动发布）；
   - K8s（⏸ 未做）：需补 Deployment / Service / ConfigMap / Secret / StatefulSet（MySQL、Redis 主从各占一个 StatefulSet + headless Service），工作量大、面试讲点也最足；
   - 剩余硬骨头：跨主机需加 worker 节点 + 共享存储，且「bind mount `./uploads` 无法跨节点」仍未解 —— 要么换共享存储（NFS / CephFS），要么把上传落到对象存储（与既有「不用云 OSS、用服务器本地磁盘」的偏好冲突，需先拍板）。
4. **Task-E020 · README + 面试稿**（约 2h）—— 项目亮点（P2 的 RAG + SSE + 三级限流 + 三种降级，P3 的容器化 + 上线安全基线）、架构图、接口清单、本地启动步骤、验收数据（性能对比 / 限流实测）；可复用 `docs/DEPLOYMENT.md` 的拓扑与端口表、§十 安全自检清单。
5. **~~P1 结构可讲性改造~~（已完成，2026-11-18，4/4）**—— ✅ 后端按业务域垂直切（`auth` / `profile` / `project` / `article` / `message` / `stats` / `admin` / `ai` + `common` / `infra`，`llm` 与 `RagService` 收进 ai 域，2026-11-18）；✅ 导出 `docs/openapi/` 契约并用 openapi-typescript 生成 `types/generated.ts`（2026-11-17，含 CI 漂移检测）；✅ 引入 Flyway 把 `init.sql` 转为 `V1__baseline.sql`（2026-11-17）；✅ 前端目录语义化 —— `app` / `features` 6 域 / `shared` / `admin`（2026-11-18，见「最近更新」）。前后端结构叙事一致。

**真实上游验证（已完成，2026-11-05，阿里云百炼 qwen-plus）**：

1. ✅ **完整链路**：`llm.base-url` 切换为 `https://dashscope.aliyuncs.com/compatible-mode/v1`、`model=qwen-plus`（key 仅环境变量 `LLM_API_KEY` 注入）；`/ai` 真实流式增量（单次 18~40 个 content 帧）、首 token 中位 **1.52s**、`references` 帧由真实检索产出 6 条、引用卡片点击跳转 `/projects/3` 落地页 title 正确。
2. ✅ **零命中真实路径**：「你养猫吗？」→ 0.036s 返回 `NO_HIT_REPLY`，`references` 0 条，**不调 LLM**（日志无上游请求）。
3. ✅ **多轮指代**：「你做过哪些项目？」→「第一个的难点是什么？」第二轮命中 `/projects/1`，Redis `ai:chat:ctx:*` 历史注入生效。
4. ⏳ **仍未做真实故障注入**：LLM 401 / 429 / 5xx / 首 token 超时（当前以桩与未配 key 链路覆盖日志分支）；`references` 标题含 HTML 的 XSS 用例；断网重连「重试」。


之后如仍有余量，回补 P1 遗留 R1~R5（管理端资料编辑 / 简历项目口径 / 图片上传 / 留言删除）。

> 详细设计见 [PROJECT_DESIGN.md](./PROJECT_DESIGN.md) § 六（6.0~6.11）、[FUNCTION_REQUIREMENTS.md](./FUNCTION_REQUIREMENTS.md) F06 / Task-D015 / D017、[API_DOCUMENT.md](./API_DOCUMENT.md) § 四。

## 进行中 / 阻塞

- ✅ **Docker 引擎已恢复（2026-11-12）**：`wsl --update` 后 `docker info` 正常，镜像构建、三服务启动、`nginx -t`、HTTPS 链路与 SSE 全部实测通过，阻塞已解除。
- ✅ **容器内 MySQL 实测已补跑（2026-11-26）**：八组服务 `docker compose up -d` 后 `tc-mysql` healthy，Flyway 在容器内真实 MySQL 8.0 上完成 V1 迁移，backend 读写正常，E021 的容器侧缺口已闭合。
- ✅ **Docker Swarm 编排已落地（2026-11-26）**：单节点 Swarm 上 `docker stack deploy` 8 个服务全部收敛，`tc_backend 3/3`、10 个容器全 `healthy`，链路冒烟 / SSE / 哨兵寻址全通过。**注意**：当前生产入口为 Swarm 栈（宿主 `:8082` ingress），本地起 compose 前需先 `docker stack rm tc`，两者不可同时占用同名卷与端口。
- ✅ **git push 已恢复（2026-11-26）**：代理恢复后 `origin/main` 已同步，无待推提交。
- ⚠️ **`REDIS_PASSWORD` 非空分支未实测（2026-11-26）**：本轮 `.env` 中 `REDIS_PASSWORD` 为空，Redis 主从哨兵的口令链路（`requirepass` + `masterauth` + `sentinel auth-pass` 四处同步）只做了 compose 插值校验，未做容器内真实认证验证。带口令上线前须补跑 [DEPLOYMENT.md](./DEPLOYMENT.md) §11.3 前五行。
- ⚠️ **git push 未完成（环境阻塞，非代码问题）**：本地 commit 已完成，但配置的代理 `127.0.0.1:10808` 当前不可达，`git push origin main` 失败。按约定**不擅自修改全局 git / 系统代理配置**，待网络恢复后手动 `git push origin main` 即可。

## 已知遗留（暂缓实现）

以下项**本轮明确不补**，已在对应文档和代码中标注，后续排期处理。均不阻塞已完成功能的验收。

| # | 遗留项 | 影响 | 标注位置 |
| --- | --- | --- | --- |
| R1 | **管理端无法编辑个人信息** —— `PUT /api/admin/profile` 只有设计稿，后端未实现、前端无编辑页 | 简历里的教育背景 / 工作经历只能直接改数据库 | FUNCTION_REQUIREMENTS.md（Task-C009 遗留表）/ API_DOCUMENT.md § 1.2 / `ProfileService.java` TODO |
| R2 | **简历只展示「首页推荐」项目** —— `fetchProjects({ highlight: 1 })` | 某项目取消推荐后会从简历中消失 | FUNCTION_REQUIREMENTS.md（Task-C009 遗留表）/ `ResumeView.vue` TODO |
| R3 | ~~**后台上传图片接口未实现**~~ —— **已完整闭环（2026-11-13）**：后端 `POST /api/admin/upload/image`、`GET /api/admin/upload/list`、`DELETE /api/admin/upload/file` + 头像保存 `PUT /api/admin/profile/avatar`；前端媒体库选图组件 `MediaLibraryDialog.vue` / `ImageField.vue` / `GalleryField.vue` 已接入个人资料头像、项目封面、项目 Gallery、文章封面四个入口 | 无遗留 | API_DOCUMENT.md § 7 / DEPLOYMENT.md § 4.3 / `AdminUploadController.java` |
| R4 | **git 仓库已建，但需养成及时提交的习惯** —— 仓库已存在（`origin` = GitHub `Fuljack/AI-Tech-Community`，分支 `main`），2026-10-30 复查确认此前「无 git 仓库」的记录有误 | 无阻塞影响；仅提醒每次功能完成后立即 commit，避免只靠文档人工追踪 | DEVELOPMENT_PLAN.md（Day 7 产出）/ `docs/` 历史记录 |
| R5 | **管理端无法删除留言** —— `DELETE /api/admin/messages/{id}` 未实现 | 垃圾留言只能「隐藏」不能物理删除 | FUNCTION_REQUIREMENTS.md（Task-C010 遗留表）/ API_DOCUMENT.md § 5.3 |
| R6 | **`./uploads` bind mount 无法跨节点** —— 单节点 Swarm 与 compose 均可用，加 worker 后上传文件不共享 | 跨主机部署前必须先解决 | DEPLOYMENT.md §12.6 / `docker-stack.yml` 中 backend volume 注释 |
| R7 | **Flyway 多副本并发迁移未加固** —— 3 副本同时启动靠数据库锁 + 「先单实例起一次」人工约定 | 首次空库多副本冷启动存在并发迁移竞争风险 | DEPLOYMENT.md §12.6 / `application.yml` flyway 段 |
| R8 | **`GET /api/test/redis` 测试端点既有缺陷未修** —— 仅用于自测探活 | 仅影响自测，无生产影响 | `TestController.java` / DEPLOYMENT.md §12.6 |

## 最近更新

> **口径说明（2026-11-24）**：本节按时间倒序记录历史决策，涉及 SQLite / `init.sql` / `SQLITE_PATH` / `tc-sqlite` 卷的描述**按当时事实保留**；当前持久层已由 Task-E021 迁至 MySQL 8.0，最新口径以本文档「当前阶段」与「当前任务」为准。下面是本轮记录。

- ✅ **Task-E025 水平扩展第四步 · 编排切 Docker Swarm（2026-11-26，本机单节点实测通过）**：前三步把 MySQL / 后端副本 / Redis 主从哨兵的单点逐个消除后，**编排层本身仍是单机 compose 单点** —— 容器挂了靠 `restart: unless-stopped` 兜、扩容靠手工 `--scale`、发布要停服。本轮把生产编排切到 `docker stack deploy`，由 Swarm 接管副本数、健康驱动自愈与滚动更新；**代码零改动，只新增 `docker-stack.yml`**。
  - **新增文件 `docker-stack.yml`**（8 服务）：相对 `docker-compose.yml` 的差异 —— 去掉 `build`（改 `image: tc-*:${*_TAG:-0.1}` 引用）、去掉 `container_name`（改 Swarm 生成 `tc_backend.1.xxx`）、去掉 `depends_on`（顺序交给 `restart_policy` + 健康检查收敛）、去掉 `restart`（改 `deploy.restart_policy`）、去掉 `profiles`（stack 不支持）；`backend` 加 `deploy.replicas: 3` + `resources.limits.memory: 768M` + `update_config{parallelism:1, order:start-first}` + `rollback_config`；`mysql` 加 `order: stop-first` + `placement: node.role == manager`（有状态服务先停后起，避免双写）；`frontend` 用 long syntax `ports{mode: ingress}`；网络改 `overlay` + `attachable`；**所有数据卷改 `external: true` 复用 compose 已建的命名卷**（避免 Swarm 自动加项目前后缀导致数据「看起来丢了」）。
  - **踩到的关键坑 · MySQL `lower_case_table_names` 不可迁移**：把数据从 bind mount `./.data/mysql`（Windows NTFS）`cp -a` 到 Linux 命名卷后，`tc_mysql` 任务反复 `non-zero exit (1)`，且 `docker service ps` / 默认日志只显示一句 `--skip-host-cache` 的 deprecated 警告，看不到原因。用 `Start-Process` 重定向 stdout/stderr 才抓到真身：`[MY-011087] Different lower_case_table_names settings for server ('0') and data dictionary ('2')` → `Data Dictionary initialization failed` → `Aborting`。根因是 MySQL 8.0 在**初始化时**把该值固化进数据字典：NTFS 上初始化的实例为 `2`（文件名不敏感），Linux 卷默认 `0`，且该参数**不可运行时改**。**取舍**：不在 stack 里加 `--lower-case-table-names=2` 硬凑（能把 Windows 语义带进 Linux 部署，后续真迁 Linux 原生实例仍要重做），而是让新卷以 Linux 原生方式初始化（空卷启动一次 `mysql:8.0`，`lctn=0`），再用 `mysqldump` 逻辑导入（18,339 字节 SQL）。导入后 8 张表齐全、`flyway_schema_history` 保留 `V1/baseline/success=1`、`article` 3 行 / `project` 3 行 / `admin` 1 / `profile` 1，与源库一致。
  - **实测（本机 Docker Desktop 4.87.0 / Engine 29.7.2，真实容器）**：

    | 项 | 结果 |
    | --- | --- |
    | `docker swarm init` | `LocalNodeState=active`、`ControlAvailable=true`、`Nodes=1` |
    | `docker stack config` | exit 0，`replicas: 3`、`image: tc-backend:0.1`、`published: 8082`、external 卷名解析正确 |
    | `docker stack deploy -d` | exit 0，8 服务创建 |
    | 副本收敛 | `tc_backend 3/3`（3 个独立任务各自 healthy）、其余全 `1/1`；**10 个容器全 `Up (healthy)`** |
    | 链路冒烟 | `/healthz`、`/api/profile`、`/api/articles?page=1`、`/api/projects`、`/`、`/projects`、`/blog`、`/admin/login` 全 200 |
    | 业务码 | `/api/articles/999999` → HTTP 200 + 业务码 404；`/api/admin/stats/overview` 无 token → HTTP 200 + 业务码 401 |
    | Redis 读写 | 连打 `/api/test/redis` 6 次全 200（`connected:true` / `set` / `get` 正常） |
    | 哨兵寻址 | `get-master-addr-by-name mymaster` → `10.0.1.2:6379`；副本 `master_host: redis`、`master_link_status:up` |
    | SSE | `text/event-stream` + `chunked` + `X-Accel-Buffering: no`，首帧 `sessionId` → 内容分片 → 末帧 `[DONE]`（`apiKeyConfigured=false` 走降级话术） |
    | 日志扫描 | 3 副本各约 300 行，无异常堆栈；WARN 为冒烟用例自身触发的 `BusinessException code=404` |

  - **服务发现语义变了（易被误解的一点）**：compose 下 `backend` 的 DNS 返回**各副本容器 IP 列表**，Nginx `resolver` + 变量 `proxy_pass` 自己轮询；Swarm 下同名服务解析为**单一 VIP**（实测 `10.0.1.13`，而任务 IP 为 `10.0.1.21/22/23`），由 IPVS 在内核态做四层负载均衡再 DNAT 到具体任务。因此 `frontend/nginx.conf` **无需改动**，也不再承担副本轮询职责；`upstream keepalive` 依旧无法与变量 `proxy_pass` 并用。
  - **已知遗留**：①单节点 Swarm 只解决进程级容灾，**主机宕机仍全站不可用**（需加 worker + 共享存储）；②`./uploads` 仍是 bind mount，跨节点不共享（与「不用云 OSS、用服务器本地磁盘」偏好冲突，待拍板）；③Flyway 多副本并发迁移未加固；④K8s 分支未做；⑤`REDIS_PASSWORD` 非空分支、8 小时长稳、主从延迟压测仍未做。
  - **文档同步**：`docs/DEPLOYMENT.md` 新增 §十二（12.1 目标与边界 / 12.2 与 compose 的差异表 / 12.3 部署步骤 / 12.4 数据卷迁移与 `lower_case_table_names` 踩坑 / 12.5 实测记录 / 12.6 遗留清单 / 12.7 常用命令与回退）、本文档（已知遗留、下一步、进行中、遗留表 R6~R8、最近更新）。**未推送到远端**（代理 10808 不可达时的既定处理方式：不擅自改全局代理配置）。
- ✅ **Task-E024 整栈冷启动 + 链路冒烟验收（2026-11-26）**：前三步完成后补做一次「关掉再一键起来」的验收 —— 此前只做过增量重启，整栈 `down` 后 `up` 从未验证，而**冷启动才是「状态是否真的已经外移」的唯一硬证据**。
  - **A 档链路冒烟**：`/healthz`、`/api/profile`、`/api/articles`、`/api/projects`、`/`、`/projects`、`/blog`、`/admin/login`、`/api/test/redis` 全 200；`/api/articles/999999` 返回 HTTP 200 + 业务码 404、`/api/admin/stats/overview` 无 token 返回业务码 401，均符合「HTTP 200 + JSON 业务码」规范；SSE 响应头 `text/event-stream` + `chunked` + `X-Accel-Buffering: no`，首帧回 `sessionId`、末帧 `[DONE]`（因未配 `apiKey` 走降级话术，非真实模型流）。
  - **B 档整栈冷启动**：`docker compose down`（不带 `-v`，4.6s）→ 4 个命名卷 + `./.data/mysql` 全部保留 → `up -d` 31s 按 `service_healthy` 链就绪 → 主节点**自动回归 `redis`（172.18.0.2）**、两从 `master_host: redis` 且 `link up`、两哨兵一致指向 `172.18.0.2`；探针键与 8 张 MySQL 表完好；`--scale backend=3` 补跑 14.5s 后 10 容器全 healthy，经 Nginx 连打 `/api/test/redis` 6 次全 `connected:true`。
  - **日志**：`--since 15m` 内 ERROR 1 条（未配 `llm.api-key` 走兜底话术，预期）、WARN 9 条（CORS 白名单为空 / LLM 未启用，预期），无异常堆栈。
  - **口径纠正**：`/api/stats/overview` 并非公开接口（公开统计只有 `POST /api/stats/pv`，`overview` 在 `/api/admin/stats/overview` 且需 JWT），历史验收记录中把它当公开路径属记错。
  - 明细见 [DEPLOYMENT.md](./DEPLOYMENT.md) §11.4。

- ✅ **Task-E023 Redis 升级为 Sentinel 主从（2026-11-26，配置、容器实测与文档同步全部完成）**：水平扩展第三步 —— 前两步消除了「后端进程」与「会话状态存储位置」的单点，但 Redis 本身仍是**一个进程**，它一挂，登录态、限流计数、下载/对话上下文全丢，后端副本再多也没用。本轮把它从单节点改为 **1 主 + 2 从 + 2 哨兵（quorum=2）**，链路中最后一处单点故障就此消除。
  - **为什么选 Sentinel 而不是 Cluster**：本项目的 Redis 数据量很小（会话 / 会话上下文 / 三级限流键 / PV 计数），瓶颈不在容量与吞吐，而在**可用性**；Cluster 要按 key 分 16384 个槽、不支持跨槽多 key 事务、客户端要处理 MOVED/ASK 重定向，运维与排障成本远高于收益。Sentinel 只做「监控 + 自动提升主」，客户端连的还是单个主地址，业务代码零侵入。
  - **Java 代码一行没改**：项目里 10 处 Redis 使用点全部是注入 `StringRedisTemplate`，没有自定义 `RedisConnectionFactory` 或 `RedisConfig`；只要 `application.yml` 给出 `spring.data.redis.sentinel.master/nodes`，Spring Boot 自动配置就把 Lettuce 切成哨兵模式，并订阅 `+switch-master` 自行刷新拓扑。这是「不动业务代码就拿到 HA」的前提，也是 Actuator/自动配置设计的好处。
  - **两种模式一个变量切换**：`REDIS_SENTINEL_NODES` 留空 → 直连 `REDIS_HOST:REDIS_PORT` 单机走（IDE 里直接跑后端就是这种）；非空 → 哨兵模式。刻意**不给默认值**，避免本地开发被迫启动五容器；也不维护两份 compose。
  - **四个坑（已写进 [PROBLEM_RESOLUTION.md](./PROBLEM_RESOLUTION.md) 与 DEPLOYMENT §6.2）**：① 主节点沿用旧的 `./.data/redis` bind mount 时，从节点全量同步稳定失败（`Failed trying to load the MASTER synchronization DB from disk`）—— Docker Desktop(Windows) 的 bind mount 跨了 WSL2 与 Windows 两侧，主节点刚写出的 RDB 立刻读回语义不成立，改三个命名卷后消失；② 哨兵配置里写服务名报 `FATAL CONFIG FILE ERROR`，需显式 `sentinel resolve-hostnames yes`；③ 口令必须在四个位置同步（主 `requirepass`、从 `requirepass + masterauth`、哨兵 `sentinel auth-pass`），漏一处就出现「主能连、从同步不了」或「哨兵能监控、切不过去」；④ 哨兵**不发布宿主机端口**，运维要 `docker exec` 进去敲 `sentinel get-master-addr-by-name`。
  - **实测（十容器全 healthy）**：`docker compose config` 两种 profile exit 0；主 `connected_slaves:2`、两从 `state=online` `lag=0`、三节点 `master_repl_offset` 一致；两哨兵 `get-master-addr-by-name` 返回同一地址且互认同伴；`sentinel failover mymaster` 返回 OK 后 **30 秒内**主从 `172.18.0.9` 切到 `172.18.0.6`，两从自动 `replicaof` 新主并 `master_link_status:up`；切换后经 Nginx 打 `/api/test/redis` 连续 3 次 200，**后端全程零重启**，新主上可见 2 条 Lettuce 6.3.2 连接。
  - **仍不保证零丢失**：主从是异步复制，主在提升前最后几百毫秒的写入会丢；要收这个缺口得开 `min-replicas-to-write 1` + `min-replicas-max-lag 10` 或对写操作显式 `WAIT`，代价是主从抖动时直接写失败。当前定位是「会话/限流这类可重建数据」，故不做，已在 DEPLOYMENT §6.2「已知遗留」标注。
  - **文档同步范围（11 份）**：DEPLOYMENT（拓扑图改八组服务、端口表拆分、§五三个命名卷、§六健康检查链、新增 §6.2、§九排障 +6 行、§10.2 口令表、§11.3 实测记录）、CURRENT_STATUS（本节）、PROBLEM_RESOLUTION（两条经验）、PROJECT_DESIGN、DATABASE_DESIGN（新增 §6.1 部署形态）、DEVELOPMENT_PLAN、FUNCTION_REQUIREMENTS、API_DOCUMENT（可用性说明）、TECH_STACK、DOCKER_SETUP、README。
- ✅ **Task-E022 后端多副本运行（2026-11-26，配置、文档与运行期实测均已完成）**：水平扩展第二步的容器侧改造 —— 后端在 Task-E021 之后已无状态（DB 走 MySQL、会话与三级限流全在 Redis、图片走宿主机 `./uploads`），本轮让 `--scale` 真正可用、且流量真正分摊。
  - **三处必改，缺一不可**：① `docker-compose.yml` 去掉 backend 的 `container_name: tc-backend` —— 带固定容器名时 compose 直接拒绝扩容（`can't scale a service with container_name`）；② `ports: 127.0.0.1:8080` → `expose: "8080"` —— 多副本抢同一宿主机端口必然 `port is already allocated`，只剩 1 个副本能起；③ `frontend/nginx.conf` / `frontend/nginx-https.conf` 删掉 `upstream backend_upstream { server backend:8080; keepalive 16; }`，改为 `resolver 127.0.0.11 valid=10s ipv6=off` + `set $backend_pool backend:8080` + 两处 `proxy_pass http://$backend_pool`。
  - **为什么第三处最关键**：`proxy_pass` 里写字面量域名时，nginx 只在启动那一刻解析一次、只记住一个副本 IP，扩容后 3 个副本里只有 1 个吃流量，另 2 个 healthy 但空转 —— 这是「扩容了但没生效」最典型的隐形故障。改成变量后每次请求按 Docker 内置 DNS（`127.0.0.11`）重新解析，`valid=10s` 控制缓存。
  - **代价（明确记录，不藏）**：变量形式**无法复用** `upstream` 块的 `keepalive` 连接池与 `proxy_next_upstream` 重试；某副本刚挂时 DNS 缓存期内（≤10 秒）会有一小批 502。要零 502 需主动健康检查（`max_fails` 或第三方模块），本轮不做。普通 `/api/*` 每条请求新开连接的 RTT 成本在同机/同交换机场景可忽略。
  - **容量约束**：副本数 × `DB_POOL_MAX_SIZE` < MySQL `max_connections`（默认 151，留 10 给运维）→ 默认池 20 时最多 7 副本；每副本独立 JVM（`-XX:MaxRAMPercentage=70`），N 份堆要算进宿主机内存预算。
  - **验证（已实测）**：`docker compose config` 默认 profile 与 `--profile https` 均 EXIT=0（含 `name: ai-tech-community`）；`frontend/nginx.conf` 与 `nginx-https.conf` 用 nginx 1.27.4 二进制做 `nginx -p <temp> -c <conf> -t`，均返回 `syntax is ok` / `test is successful`（HTTPS 版以 openssl 自签证书替身校验；缺 `logs/`、`temp/client_body_temp` 等运行目录会报 CreateFile 失败，补齐后通过）。
  - **运行期实测（2026-11-26 补跑，引擎恢复后）**：`--scale backend=3` 三副本 `ai-tech-community-backend-1/-2/-3` 全部 healthy，`ps` 中 backend 端口为 `8080/tcp`（未发布宿主机）；经 nginx 连打 30 次 `GET /api/profile` 全 200，按临时 `$upstream_addr` 日志统计 backend-1 = 9、backend-2 = 11、backend-3 = 10，扩容真实生效；`POST /api/ai/chat` 返回 `text/event-stream` + `X-Accel-Buffering: no`，`sessionId → content → [DONE]` 帧序完整（未配 key 时走 `FALLBACK_REPLY`）；同一 `X-Forwarded-For` 打 backend-1 得 200、紧接着打 backend-2/3 均 `{"code":42902}`，证明限流状态跨副本共享；backend-1 写入 `/app/uploads` 后 backend-2/3 可读、nginx 直读 200（探针已删）。临时 access_log 调试改动已随 `--force-recreate --no-deps frontend` 还原。
  - **④ `ai_chat_log` 异步/归档本轮不涉及**：全仓 grep `chat_log` / `ChatLog` / `ai_chat_log` 在 ai 域均无命中，当前代码不存在该表写入点，写放大问题尚未出现 —— 不在没有热点时提前加复杂度，等真实写入点落地再一起做异步化。
  - **文档同步**：`docs/DEPLOYMENT.md`（架构图改副本、端口表 backend 改「不发布（expose）」、§5 图片挂载改「每个副本」、新增 §6.1 多副本运行与取舍/容量/验收清单/已知遗留、§7 补「副本发现」第 4 条）、`.env.example`（`DB_POOL_MAX_SIZE` 注释改为多副本容量公式）、本文档。

- ✅ **Task-E021 持久层由 SQLite 迁回 MySQL 8.0（2026-11-24，水平扩展第一步）**：把「单文件库 + 单实例」这个横向扩展的硬阻塞先拆掉 —— 后端自此不持有任何数据文件，可以复制成多副本。
  - **依赖与配置**：`pom.xml` 新增 `flyway-mysql`（Flyway 10 的 MySQL 支持不在 `flyway-core` 内，缺模块会报 `No database found to handle jdbc:mysql://...`）与 `h2`（test scope）；`application.yml` 数据源改 `jdbc:mysql://${MYSQL_HOST:127.0.0.1}:${MYSQL_PORT:3306}/${MYSQL_DATABASE:tech_community}`，账号走 `MYSQL_USER` / `MYSQL_PASSWORD`，Hikari 池参数环境变量化，`spring.sql.init.mode=never`，Flyway `baseline-on-migrate=true` + `baseline-version=1` + `clean-disabled=true`。
  - **脚本**：`V1__baseline.sql` 重写为 296 行 MySQL **非幂等** DDL（7 表 + 12 索引 + 原种子），`ENGINE=InnoDB` / `utf8mb4_0900_ai_ci` / `BIGINT AUTO_INCREMENT` / `DATETIME`（不写 `ON UPDATE CURRENT_TIMESTAMP`）/ JSON 字段仍 `TEXT + DEFAULT ('[]')`；`db/init.sql` 删除，`db/migration/` 成为唯一建表入口；`V0__template.sql.template` 同步为 MySQL 口径。
  - **compose**：新增 `mysql:8.0` 服务（`utf8mb4` 服务端字符集 + `--default-time-zone=+08:00`、`./.data/mysql` 数据卷、`mysqladmin ping` 健康检查 `start_period 40s`、端口仅绑 `127.0.0.1:3307`），backend 改 `depends_on: mysql(service_healthy)`，`SQLITE_PATH` 与 `tc-sqlite` 卷全部移除，连接信息走 `MYSQL_*` 环境变量；`.env.example` 补 MySQL 段。
  - **方言与测试**：`MybatisPlusConfig` → `DbType.MYSQL`；`OpenApiContractTest` 从「落 `.db` 文件」改为 H2 内存库（`MODE=MySQL`）+ `@DynamicPropertySource` 覆盖数据源，契约测试仍不依赖 MySQL / Redis / LLM。
  - **数据迁移路径**：`db/migration/README.md` 新增 §9「既有 SQLite 库的数据迁入 MySQL（一次性）」—— 路径 A `sqlite3 .dump` / CSV + `LOAD DATA LOCAL INFILE`，路径 B 按 V1 种子格式手写 `INSERT`（显式 `id`、时间 `strftime` 规整），导入后 `COUNT(*)` 比对 + `AUTO_INCREMENT` 抬到 `MAX(id)+1` + 接口读写复核；已有数据的库启动时由 Flyway 打 `BASELINE` 跳过 V1。
  - **验证**：`mvn -B clean verify` BUILD SUCCESS、`Tests run: 34, Failures: 0, Errors: 0`（Flyway 在 H2 MySQL 兼容模式下建出 `flyway_schema_history` 并跑通 V1）；`docker compose config` 默认与 `--profile https` 均 exit 0。
  - **未验证（如实标注）**：Docker 引擎不可用，未做容器内 MySQL 真实读写；本机 `MySQL84` 服务未启动、未连接，不存在任何真实 MySQL 实例上的实测结论。引擎恢复后需补 `docker compose up -d` → backend 日志 `Successfully applied 1 migration` → 业务接口 200。
  - **文档同步**：`README.md`、`backend/README.md`、`docs/DATABASE_DESIGN.md`、`docs/TECH_STACK.md`、`docs/DEPLOYMENT.md`、`docs/DOCKER_SETUP.md`、`docs/PROJECT_DESIGN.md`、`docs/DEVELOPMENT_PLAN.md`、`docs/API_DOCUMENT.md`、`docs/openapi/README.md`、`db/migration/README.md`、`.env.example`、本文档。


- ✅ **P1-⑧ 前端目录语义化（2026-11-18）**：前端从 `api/ components/ composables/ stores/ utils/ views/ router/` 技术层平铺改为语义四层，与后端 P1-⑤ 形成一致的结构叙事。
  - **结构**：`app/`（main、App、style.css、router、layouts/SiteLayout、views/NotFoundView）+ `shared/`（api 6 组纯请求封装、utils request/mock/seo、stores site/theme、components 7 个多域复用件、types）+ `features/{home, article, project, ai, resume, search}`（域内 views + 专属 components + api + composables + store + 单测）+ `admin/`（9 视图 + 3 组件 + admin/setting/upload 三组 api + store + AdminLayout）+ `types/`（index.ts + generated.ts 原位）。旧的 7 个顶层技术层目录全部消失，66 个文件迁移。
  - **依赖方向**：`app → features → shared`、`admin → shared`，单向无环。`features` 各域之间 0 引用、`shared` 0 引用上层、`admin` 0 引用 features（已扫描验证）。
  - **四处与原计划的偏差（都是为了守住「域间零引用」这条线）**：① `MarkdownViewer`（被 ai/article/home/project/admin 五处使用）、`ArticleCard` / `ProjectCard` / `SectionHeader`（各 2~4 处）下沉 `shared/components`，不塞进 article 域；② 未单列 `features/message` 与 `features/profile` —— `MessageBoard` 被 home/article 复用、`api/profile` 被 shared/store、home、resume、admin 复用，单列即产生跨域依赖，故归 `shared`；③ `site` / `theme` store 放 `shared/stores` 而非 `app/stores`，否则 `shared/utils/seo` 与 `features/resume` 会反向引用 app 形成目录级循环；④ `SiteLayout` 放 `app/layouts`，它内嵌 `AiFab`（ai 域）并读 site store，放 shared 会造成 shared→features 倒置。
  - **验证**：`npm run test` 24 用例全绿（Test Files 2 passed）；`npm run build`（`vue-tsc -b` + vite）exit 0，产物 51 文件，chunk 体积告警与改造前一致；`@/` 引用解析失败 0、相对路径残留 0、旧顶层路径引用 0。
  - **等价性硬证据**：把新旧 68 个源文件里所有引用路径字面量抹掉后做内容哈希比对，新旧集合**完全一致（0 差异）** —— 说明 256 行改动全部是引用路径，逻辑零变更。`src/types/generated.ts` 与 `docs/openapi/openapi.json` 未被触碰。
  - **配置面**：仅 `index.html` 入口 `/src/main.ts` → `/src/app/main.ts`；`package.json` 的 `gen:types` 输出路径保持不变（CI 漂移检测依赖）。

- ✅ **P1-⑤ 后端按业务域垂直切包（2026-11-18）**：从「按技术层平铺」改为「域内纵向分层」，改一个需求只动一个目录，面试时能讲清边界划分依据。
  - **结构**：`com.fuljack.community` 下保留 `TechCommunityApplication` + `common`（Result / BusinessException / GlobalExceptionHandler）+ `infra`（config 4、TestController、utils 4），业务拆为 `auth`（9）/ `profile`（9）/ `project`（11）/ `article`（11）/ `message`（10）/ `stats`（8）/ `admin`（7）/ `ai`（19）共 8 个域；每域内部再分 `controller / service / service/impl / mapper / entity / dto / vo`，只建实际存在的层。`llm` 6 个类与 `RagService(+Impl)` 收进 `ai` 域。
  - **两处归属判断**：`AuthInterceptor` → `auth.interceptor`（只做管理端 JWT 鉴权，且反向调用 `AdminService`，放 infra 会让 infra 依赖业务域）；`TestController` → `infra.controller`（仅 `/api/test/hello|db|redis` 连通性自检，无业务数据语义）。
  - **三处硬编码同步**：① `@MapperScan` 从 `"com.fuljack.community.mapper"` 改为逐域列举 6 个 `*.mapper` 包 —— 不扫父包，否则同为无注解 interface 的各域 Service 会被一并注册成 Mapper；② `mybatis-plus.type-aliases-package` 从单个 `...entity` 改为折叠标量逐行列举 6 个 `*.entity` 包 —— 该字段类型是 String，写 YAML 数组会在绑定阶段失败，MyBatis 按 `,; \t\n` 切分；③ springdoc 无包路径过滤（仅 info + `OpenApiCustomizer`），无需改动。
  - **验收**：`mvn -B verify` exit 0、`Tests run: 34, Failures: 0, Errors: 0`（LLMClientD015Test 8 + RagServiceImplTest 25 + OpenApiContractTest 1）；**契约 `docs/openapi/openapi.json` md5 仍为 `01094041E5625D1CAEAEE2185A6A10F2`、`frontend/src/types/generated.ts` md5 仍为 `610CF3A4771989B2039FF10419BD66FE`** —— 字节未变即证明零 API 行为变更，这是本次重构最强的回归断言；旧技术层包引用全仓扫描命中 0。
  - **改动统计**：新增 98 个 .java、删除 95 个（94 个技术层类 + 1 个 package-info）、修改 5 个 .java（启动类、common 三个类、test/package-info）+ `application.yml`。`common` 三个类的 diff 仅 import 排序与行尾换行，零语义变更。
  - **过程中修掉的坑**：① 批量迁移脚本按「简单名是否出现在正文」重建 import，误删 `LLMClient` 的 `Reason` import → 改为从 git HEAD 全量重建；② HEAD 版本早于 P1-⑥，重建 `SwaggerConfig` import 时丢了 `Tag / Comparator / Locale / OpenApiCustomizer` → 已补全；③ `RagServiceImplTest.readSource()` 硬编码 `src/main/java/.../service/impl/RagServiceImpl.java` 路径 → 改为 `.../ai/service/impl/...`。
  - **残留风险**：`type-aliases-package` 的别名注册只在 MyBatis 初始化时生效，现有测试未覆盖真实 SQL 执行路径（RAG 测试为 mock、契约测试只导出 OpenAPI），当前工程无 Mapper XML，影响面低；后续接入集成测试时建议补一条真实查询用例。`admin` / `stats` 域无 `entity` / `mapper`（上传与统计无独立实体表），与其他域层数不对称属预期。

- ✅ **P1-⑥ OpenAPI 契约导出 + 前端类型生成（2026-11-17）**：把「接口文档靠人写」升级为「契约由代码生成、类型由契约生成、漂移由 CI 拦」，前后端接口口径从此只有一个来源。
  - **契约生成**：新增 `backend/src/test/java/com/fuljack/community/contract/OpenApiContractTest.java`，`mvn test` 阶段以 `@SpringBootTest` + `@AutoConfigureMockMvc` 请求 `/v3/api-docs` 并落盘 `docs/openapi/openapi.json`（58 KB，OpenAPI 3.0.1，26 path / 54 schema / 14 tag）。`@DynamicPropertySource` 做环境隔离：SQLite 指向 `target/openapi-contract.db` 每次重建、`app.upload.dir` 落 target、`llm.enabled=false`、不激活任何 profile（生产 profile 仍关文档端点，nginx 404 策略不变）。
  - **确定性**：`springdoc.writer-with-order-by-keys: true` + `SwaggerConfig` 新增 `OpenApiCustomizer`（tags 固定自然序、`operationId` 由「HTTP 方法 + 路径」派生），消除键序与自动 ID 的随机性；连跑两次 + `mvn verify` 内一次，md5 均为 `01094041E5625D1CAEAEE2185A6A10F2`，无 diff 噪音。
  - **前端类型**：`openapi-typescript` 生成 `frontend/src/types/generated.ts`（1799 行），`package.json` 增 `gen:types` 脚本；peer 冲突（该包要求 `typescript@^5`，项目 `~6.0.2`）用 `frontend/.npmrc` 的 `legacy-peer-deps=true` 过渡，已在 `TECH_STACK.md` 记录待升级项。手写类型不回退，`vue-tsc` / `npm run build` 通过。
  - **CI 漂移检测**：`ci.yml` 两个 job 各自校验仓库内产物，不跨 job 传 artifact —— backend `mvn -B verify` 后校验 `docs/openapi/openapi.json`，frontend `npm ci` 后重新生成并校验 `src/types/generated.ts`；不一致即红并打印重新生成命令。
  - **实测**：`mvn -B verify` 34 用例全绿 BUILD SUCCESS；`npm run gen:types` / `npm run test`（24 用例）/ `npm run build`（3.52s）全通过；漂移演练——临时给 `AdminStatsController.overview()` 加 `@RequestParam days`，契约与类型 md5 双变、两检测脚本均 exit 1 并打出新增 `"name" : "days"`，恢复签名后 md5 还原；另在基线仓库模拟干净→漂移→恢复三路径，退出码符合预期。
  - **注意**：契约/类型随 `mvn test` 与 `npm run gen:types` 刷新，`mvn -DskipTests package` 不会刷新契约（CI 用 `verify` 不受影响）；新增接口或改签名后必须重跑两条命令并与代码同一次提交，否则本地与 CI 都会判漂移。
  - **配套说明**：`docs/openapi/README.md` 记录生成链路，`API_DOCUMENT.md` 顶部、`TECH_STACK.md` §3.6 / §3.8 已同步口径。

- ✅ **P1-⑦ Flyway 接管数据库迁移（2026-11-17）**：把启动期「每次跑 init.sql」改为版本化迁移，表结构演进从此有可追溯的执行记录。
  - **基线**：`db/init.sql`（257 行、全幂等写法）整段转写为 `backend/src/main/resources/db/migration/V1__baseline.sql`（7 表 + 12 索引 + 种子数据，改非幂等写法）；旧 `init.sql` 删除，不留第二套建表入口。
  - **依赖**：pom 仅新增 `flyway-core`（Boot 3.3.5 BOM 管理，10.10.0）。实测 `flyway-database-sqlite` / `flyway-sqlite` 在 Maven Central 均不存在，Flyway 10 的 SQLite 支持内建在 core，结论已写进 pom 注释。
  - **配置**：`spring.sql.init.mode` 改 `never`；新增 `spring.flyway`（`locations=classpath:db/migration`、`baseline-on-migrate=true`、`baseline-version=1`、`validate-on-migrate=true`、`clean-disabled=true`）。
  - **收敛手写迁移**：删除 `config/SchemaMigration.java`（`ALTER TABLE ADD COLUMN` 逻辑已被基线覆盖，保留会形成无审计记录的并行改表路径）。
  - **三场景实测**：① 空库 → `Successfully applied 1 migration, now at version v1`，9 表（7 业务 + `sqlite_sequence` + `flyway_schema_history`）+ 12 索引 + 种子齐全；② 已有库副本（98304 B，与真实库一致）→ `Creating Schema History table ... with baseline` 后 `No migration necessary`，V1 未执行，各表行数 / `pragma table_info` 全字段 / 12 索引定义与启动前完全一致，仅新增 history 表（`type=BASELINE`）；③ 同一库重复启动 → 幂等、history 仍 1 条、无报错。
  - **构建**：`mvn -B clean verify` BUILD SUCCESS，Tests run 66 / Failures 0 / Errors 0。
  - **未做 / 注意**：本地真实库 `.data/sqlite/tech_community.db` 未动过（验证全在副本上），下次正常启动会新增 `flyway_schema_history` 并写 BASELINE，建议启动前备份 `.db` + `-wal` + `-shm`；已构建的旧镜像需重建才带新 jar；`baseline-version` 与 `V1` 是隐式耦合，改动会导致老库重复建表失败。

- ✅ **管理页「控制全部图片」前端链路打通 + 原有破图修复（2026-11-13）**：在已跑通的本地磁盘存储之上补齐前端，并把历史破图问题一并清掉。
  - **前端 api 层**：新增 `frontend/src/api/upload.ts`，封装 `uploadImage` / `fetchUploadFiles` / `deleteUploadFile`（含 `UploadFileItem` / `UploadListQuery` 类型与 `ensureOk` 统一错误处理）；`api/profile.ts` 新增 `updateProfileAvatar`。
  - **媒体库选图组件**：`components/admin/MediaLibraryDialog.vue`（Teleport 弹窗，浏览 `/uploads` 已有文件含运维手工拷入、关键词搜索、分页 24/页、多选、当场上传、删除——被引用时原样展示 409 中文原因、空状态给出「可当场上传 / 或把图片拷进 uploads 目录」的明确指引）；包装出 `ImageField.vue`（单图）与 `GalleryField.vue`（多图：增删、上移/下移调序、自动去重、手填 URL 追加）。
  - **四个入口接入**：新增管理端 `/admin/profile` 页面（`AdminProfileView.vue`，圆形头像预览 + 选图 + 保存，侧栏「个人资料」入口）+ 后端 `PUT /api/admin/profile/avatar`（`AdminProfileController` / `ProfileAvatarDTO` / `ProfileService.updateAvatar`，入参支持 `/uploads/...`、http(s) 外链、空串清空）；`AdminProjectEditorView.vue` 封面 → `ImageField`、Gallery → `GalleryField`（`FormState.gallery` 由字符串改为 `string[]`）；`AdminArticleEditorView.vue` 封面 → `ImageField`。手填 URL 输入框全部保留，兼容外链图。
  - **前台渲染修复**：新增 `components/common/AppImage.vue` 统一图片组件（src 归一化 + 空值占位 + `@error` 兜底 + 「可在管理后台上传」提示）；`ArticleCard.vue` 补 16:9 封面区、`ArticleDetailView.vue` 补封面位、`ProjectDetailView.vue` 深色纯色块改真实 `project.cover` 与 Gallery 兜底、`Hero.vue` / `ProjectCard.vue` 统一走 `AppImage`、`MarkdownViewer.vue` 用捕获阶段 `@error.capture` 给正文图替换为占位块（v-html 无法套组件）。前台不再出现静默破图。
  - **10 条坏种子数据清理**：`init.sql` 与运行库（named volume `ai-tech-community_tc-sqlite`）中 `profile.avatar` 1 条、`project.cover` 3 条、`project.gallery` 3 条、`article.cover` 3 条，全部置为 `''` / `[]`，不再引用不存在的 `/assets/*.png`；接口回归 `GET /api/profile` → `"avatar":""`、`GET /api/projects` 三个 cover 全空、`GET /api/articles` 三个 cover 全空、`GET /api/projects/1` → `"gallery":[]`。
  - **构建与部署验证**：`npx vue-tsc --noEmit` 无报错、`npm run build` 成功；`docker compose build backend` + `build frontend` 重建镜像后 `docker compose up -d` 三容器 healthy；`http://127.0.0.1:8082/` 首页 200、`/uploads/2024/06/hero-manual.png` 直出 200。
  - **文档勘误**：`DEVELOPMENT_PLAN.md` 中 `ArticleCard.vue` 原标注「封面 + 标题 + 摘要 + 标签」与事实不符（当时并未渲染封面），已按实际改正；`ProjectDetail.vue` 文件名勘误为 `ProjectDetailView.vue`；新增「Day 15：图片本地存储 + 管理页媒体库」小节。
  - **真实浏览器验证（2026-11-13，Chromium + 管理端 admin）**：`/admin/profile` 经媒体库弹窗选中 `hero-manual.png` 保存后落库 `/uploads/2024/06/hero-manual.png`；`/admin/projects/2/edit` 封面 + Gallery 两张（上移/下移/移除均生效）保存成功；`/admin/articles/1`、`/admin/articles/2` 封面分别落库为 `/uploads/2026/11/9cefe48b….png`、`/uploads/2026/11/3a7a3522….png`。三个弹窗均确认「空状态引导文案」与「手填 URL 输入框」存在。前台首页（头像 + 3 项目卡片 + 3 文章卡片共 7 张）、`/blog`、3 个文章详情、`/projects`、3 个项目详情全部 `img.complete=true`、`naturalWidth=343`，无破图；注入 `console.error` / `window.onerror` / `unhandledrejection` 采集钩子后 SPA 连续跳转，零报错零警告。
  - **HTTP 证据**：上述 7 个 `/uploads/...` 路径经 `http://127.0.0.1:8082` 直出全部 `HTTP 200 image/png 13057 bytes`；`GET /api/admin/upload/list?recursive=true` 返回 `total=19`（含运维手工拷入文件）；`DELETE /api/admin/upload/file?path=/uploads/2024/06/hero-manual.png` 被引用时返回 `code=409`「该图片仍被引用，无法删除…」。
  - **运维注意**：直接替换 SQLite 主库文件时必须一并删除 `-wal` / `-shm` 并把属主改回容器内 `appuser`（uid `10001`），否则后端报 `SQLITE_CANTOPEN` 起不来（本次已踩到并修正）。

- ✅ **图片本地磁盘存储基础设施与后端接口上线（2026-11-13）**：不引入任何云 OSS，图片落在服务器本地项目根 `./uploads`。
  - **存储与挂载**：`docker-compose.yml` 给 `tc-backend` 加 `./uploads:/app/uploads`（读写）、`tc-frontend` / `tc-frontend-https` 加 `./uploads:/usr/share/nginx/uploads:ro`（只读）；后端配置 `app.upload.dir = ${UPLOAD_DIR:/app/uploads}`，容器内 `UPLOAD_DIR=/app/uploads`。容器重建图片不丢。
  - **URL 形态**：统一 `/uploads/yyyy/MM/{uuid32}.{ext}`，数据库只存该相对路径（不存绝对路径、不存带域名 URL）。
  - **接口**：`POST /api/admin/upload/image`（单图，白名单 jpg/jpeg/png/webp/gif + 魔数校验，禁 svg，≤5MB）、`GET /api/admin/upload/list`（扫盘取列表，含手工拷入文件，支持 `dir` / `recursive` / `keyword` / 分页）、`DELETE /api/admin/upload/file`（删除前检查 avatar / cover / gallery 引用，命中即 409）。
  - **安全**：所有接收路径的入口把最终绝对路径 `normalize` 后校验仍在 `UPLOAD_DIR` 内，并显式拒绝 `..` / `.` 片段、盘符与 scheme（防目录穿越）。
  - **Nginx**：`nginx.conf` 与 `nginx-https.conf` 均新增 `location /uploads/`（`alias` + 30 天缓存 + `nosniff` + `try_files $uri =404`），按本项目已知坑重复声明了 server 级安全头（`X-Frame-Options` / `Referrer-Policy` / `Permissions-Policy`，HTTPS 侧另含 HSTS）。
  - **本地 dev**：`vite.config.ts` 新增 `/uploads` 代理到 `127.0.0.1:8080`（后端另有静态映射兜底），`npm run dev` 下图片可正常加载。
  - **链路验证**：真实图片 `hero.png`（13057 B）上传 → 返回 `/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png` → 宿主机 `D:\项目\AI-Tech-Community\uploads\2026\11\...png` 落盘、MD5 与源文件一致 → `http://localhost:8082` 直出 `HTTP 200 / image/png / 13057 B`、下载字节 MD5 与源文件一致、响应头缓存与安全头齐全 → 局域网 IP 访问同样 200。`tc-backend` / `tc-frontend` 均 healthy。
  - **未做（保持单一职责）**：现有 10 条坏种子数据（`/assets/hero.png` 等）本轮不动；管理端页面上的上传/选图 UI 属独立前端任务。

- ✅ **容器验收补跑 + 两处运维缺陷修复（2026-11-12）**：
  - **HTTPS 链路回归完成**：`tc-frontend-https` healthy；8083 `/` → `301 → https://127.0.0.1/`、`/healthz` 直出 200；443 首页 200 且 HSTS + `nosniff` / `SAMEORIGIN` / `strict-origin-when-cross-origin` / `Permissions-Policy` 齐全；`/api/profile` 反代 200；TLSv1.2 与 TLSv1.3 握手均成功；`/api/ai/chat` 在 443 下仍 `chunked` + `X-Accel-Buffering: no` + 5 帧分片 + `[DONE]`。
  - **修复 `Cache-Control` 重复头**：`expires` 与 `add_header Cache-Control` 叠加导致响应里出现两个同名头（`no-cache,no-cache, no-store, must-revalidate`）。`nginx.conf` / `nginx-https.conf` 各改两处，只保留一种写法，重建镜像后 HTTP / HTTPS 两侧均为单次值。
  - **修复 HTTPS 实例与默认前端端口冲突**：`frontend-https` 原复用 `WEB_PORT`（8082）导致 `Bind for 0.0.0.0:8082 failed`，容器进重启循环并被伪装成 `host not found in upstream "backend:8080"`。改为独立变量 `HTTPS_WEB_PORT`（默认 `8083`），`.env.example` 同步补项，现四容器可并存且全部 healthy。
  - 文档：`PROBLEM_RESOLUTION.md` 新增 2 条记录（Cache-Control 重复头 / HTTPS 实例端口争用），E020 的「最终结果」由「待引擎补跑」更新为实测数据；`DEPLOYMENT.md` §十一 由 ⛔ 转 ✅。

- ✅ **Task-E019 上线安全加固（2026-11-11）**：
  - 补齐三项上线硬缺口：**CORS 白名单化**（`WebConfig` 去掉 `allowedOriginPatterns("*")`，改环境变量注入精确来源，含通配符条目丢弃 + WARN，为空即不注册 CORS）、**HTTPS + HSTS**（新 `frontend/nginx-https.conf` + compose `https` profile，80 全量 301 / 443 TLSv1.2·1.3 + HSTS 1 年 + 四个安全响应头）、**Redis 认证**（口令非空才 `--requirepass`，healthcheck 同步适配）。
  - 三个非显然的取舍：① **安全缺省而非可用优先** —— 白名单空/配错时宁可不发 CORS 头（同源部署不受影响），避免"配置失误 → 重新放大攻击面"；② **HTTPS 走 profile 而非默认替换** —— `nginx.conf` 保持默认 HTTP，证书缺失时不会让 `docker compose up` 直接起不来；③ **Redis 分支用 `sh -c` 而非两个 compose 文件** —— 空口令保持本地开发零配置，生产只改 `.env` 一个变量即启用认证。
  - 验证：`mvn -DskipTests package` SUCCESS（1m24s）、`npm run build` exit 0、`docker compose config`（默认 / `--profile https`）exit 0；CORS 实测（白名单回显 ACAC=true / 外部源 403 / 白名单为空不发头 / 预检方法集与 Max-Age 正确）；Redis 口令空与非空两种启动均实测通过。
  - 环境：本机 Docker 引擎 2026-11-26 已恢复（Docker Desktop 4.87.0 / Engine 29.7.2，根因是 HKLM 环境变量 `ProgramData` 等缺失导致 `com.docker.backend.exe` 启动即崩，重启后仍可能复发）；多副本栈已实测（Task-E022），HTTPS 真实链路（`--profile https` + 443）**仍未回归**，待下次窗口补跑。

- ✅ **Task-E018 容器化产物落地（2026-11-08）**：
  - 交付 `backend/Dockerfile`（Maven → JRE 17 两阶段）、`frontend/Dockerfile`（node22 → nginx 两阶段）、`frontend/nginx.conf`、`docker-compose.yml`（redis/backend/frontend 三服务）、`.env.example`、双向 `.dockerignore`、`docs/DEPLOYMENT.md`；`application.yml` 为 SQLite 与 Redis 补上环境变量占位符（默认值不变）。
  - 三个非显然的取舍：① **后端探针用 `/api/profile` 而非 actuator** —— 项目未引 actuator，`/api/profile` 能真实验证「DB 已连 + SQL 可跑」；② **Nginx 单独开 `location = /api/ai/chat`** —— SSE 必须 `proxy_buffering off` + `X-Accel-Buffering: no`，否则流式被攒包；③ **`/index.html` 强制 no-store、`/assets/` 30d immutable** —— 发版后若 index 被缓存，会引用已删除的 hash 资源直接白屏。
  - 验证：`docker compose config` exit 0；`mvn clean package -DskipTests` SUCCESS（jar 79.7 MB）；**容器等价启动**（显式 `SQLITE_PATH` 全新空库 + `REDIS_HOST` + 同组 `JAVA_OPTS`）→ 自动建表 + 种子写入、`/api/profile` 与 `/api/articles` 均 200；`init.sql` 幂等性复核通过。
  - 环境阻塞：Docker Desktop 引擎因 WSL 无发行版未能就绪（`dockerDesktopLinuxEngine` 管道缺失），镜像构建与 `nginx -t` 留待 `wsl --update` 后补跑。

- ✅ **真实上游（阿里云百炼 qwen-plus）配置适配与端到端验证（2026-11-05）**：
  - **配置适配**：`application.yml` 的 `llm.base-url` 默认值改为 `https://dashscope.aliyuncs.com/compatible-mode/v1`（OpenAI 兼容模式）、`llm.model` 改为 `qwen-plus`、`first-token-timeout` 20s → 30s；`temperature 0.5 / connect-timeout 5s / timeout 60s / max-retries 1 / retry-backoff 500ms / enabled=true` 经真实调用确认对百炼可用。key 仍只从 `LLM_API_KEY` 注入，配置文件、源码、测试、文档、日志中均无明文（`grep` 校验 0 命中，日志只出现 `sk-***`）。
  - **`stream_options.include_usage`**：直连百炼实测——`true` 时末帧返回 `usage`（`prompt/completion/total_tokens`），`false` 时不返回 usage 帧，**两种设置回答内容完全一致**，故保持 `true` 仅影响用量日志，解析失败不影响回答。
  - **真实链路矩阵**（全部留证）：真实流式增量（首 token 中位 **1.52s**，单次 18~40 帧）✓、`references` 真实产出 6 条且 `url` 与库内路径一致 ✓、引用卡片点击跳 `/projects/3` 落地页 title 正确 ✓、零命中「你养猫吗」0.036s 回固定话术且不调 LLM ✓、多轮指代「第一个的难点是什么」命中 `/projects/1` ✓、Prompt 注入不泄露模板（`必须遵守/已知资料/system` 零命中）✓、断连即停日志确认 688ms 内中断上游读取 ✓、42902 限流仍生效 ✓、CDP 打字机采样 36 次内容变化无整段闪现 ✓。
  - **接入真实上游后修复的 3 个问题**：① qwen-plus 会自造站内 ID → Prompt 第 3 条改为「只能原样复制资料里 `站内路径` 字段」，`RagServiceImpl` 三类 `build*Text` 补 `站内路径`；② 「你是谁」类问题因整篇 profile 注入被放行到 LLM → 新增 `PROFILE_FACT_TRIGGERS` + `onlyProfileHit()` 收紧零命中判定；③ 追问「第一个的难点」单独检索零命中 → `retrieveSafely(session)` 用 `lastUserQuestion` 补检一次。
  - **改动后回归复核**：`mvn test` 33 项全绿（`LLMClientD015Test` 8 + `RagServiceImplTest` 25）、`mvn -DskipTests package` RC=0（jar 79.69 MB）；重新打包后再跑一次真实链路「你做过哪些项目？」→ 200 `text/event-stream;charset=UTF-8`、首 content **1.705s**、28 个 content 帧、`references` 帧 4.601s 到达、`[DONE]` 正常。
  - **收尾**：验证进程已停，临时环境变量与日志已清理，含临时凭据引用的中间脚本已擦除并删除，后端按无 key 的原始方式重启（日志 `WARN LLM 未启用…key=<empty>`，请求回兜底话术）；`git status` 仅 9 个已改文件、无新增含 key 文件，工作区扫描与 `git diff` 明文 key 命中 0；文档同步 `PROJECT_DESIGN.md` §6.4 / §6.10 / 新增 §6.12。
  - **仍未覆盖**：401 / 429 / 5xx / 首 token 超时的真实故障注入、`references` 标题含 HTML 的 XSS 用例、断网重连「重试」。

- ✅ **P2 AI 个人助手全链路完成 + Task-D017-4 联调验收与性能优化（2026-11-05）**：
  - **限流实测（42903 两类额度）**：Redis 计数键 `ai:chat:quota:{ip}:{yyyyMMdd}` 打到 30、`ai:chat:budget:{yyyyMMdd}` 打到 500 后，前端气泡分别显示「今天的提问次数用完了，明天再来试试」与「AI 助手今日额度已用完」，**不出现「重试」按钮、不启动 5s 倒计时**（`retryable = code !== 42903`、`canRetry()` 对 42903 返回 false），同日再发仍被拦下，即「当天不可重试」。截图 `d0174-01~03`、数据 `d0174-quota-report.json`。
  - **停 Redis 降级**：停掉 `Redis` 服务后 `/ai` 正常加载、连问两问（间隔 2.05s < L1 5s 窗口）均放行的确为降级路径，两问均拿到流式回答（兜底话术），输入框可用、无错误气泡、`consoleErrors / exceptions / httpFailures` 全空；验证后已把 Redis 服务恢复运行、后端重启并按原始方式（无 `LLM_API_KEY`）启动，测试期间写入的限流键已清理。截图 `d0174-04/05`、数据 `d0174-redis-down-report.json`。
  - **无 token 全链路（无痕新 profile）**：全新 `user-data-dir` 无任何 localStorage / cookie / token，访问 `/ai` 正常渲染「问问我的 AI 助手」；`POST /api/ai/chat` 请求头仅 `accept / content-type / referer / sec-ch-ua* / user-agent`，**无 `Authorization`、无 Cookie**；响应 `200 + text/event-stream;charset=UTF-8`，首帧即 `data:{"sessionId":"6c124256-…"}`，随后增量 `content` 分 3 帧增长（12 → 22 → 最终 22 字），`streamGrew=true`；刷新后 `sessionStorage.ai_chat_state_v1` 中的 `sessionId` 与首帧一致。截图 `d0174-06`、数据 `d0174-anon-report.json` / `d0174-anon-stream-frames.json` / `d0174-anon-ui-report.json`。
  - **性能优化（code-splitting）**：
    - `AIChatView` 本就由路由 `component: () => import(...)` 异步加载；本轮把 `MarkdownViewer`（约 290 KB）与 `html2pdf`（约 673 KB）从**静态依赖**改为**动态 `import()`**，并配套 `defineAsyncComponent`（未加载完成时走页面既有 loading / 空态占位），Markdown 渲染延后到内容出现时，PDF 导出延后到点击「导出 PDF」时（`await import('html2pdf.js')`）。
    - 构建产物对比：`index.html` 的 `modulepreload` 只剩 5 个共享 chunk（runtime / runtime-core / pinia / request / profile），**不再预载 `MarkdownViewer` 与 `html2pdf`**。路由静态链路体积（原始字节）`AIChatView` 488.88 → 207.60 KB（-281.28）、`ArticleDetailView` 487.82 → 206.44（-281.38）、`ProjectDetailView` 477.57 → 196.19（-281.38）、`AboutView` 392.19 → 194.76（-197.43）；其余路由仅 +1.7 KB 级别波动（共享模块位置变化）。
    - 运行时实测（`vite preview` + CDP）：`/ai` DCL 77ms / load 89ms / FCP 196ms；`AIChatView` chunk 76ms 起请求（7.3 KB gzip），`MarkdownViewer` chunk 185ms 才由**空闲预取**（`requestIdleCallback`，兜底 `setTimeout 800ms`）发起，两者均不进入首屏关键路径；`/resume` 首屏无 `html2pdf`（`html2pdfAtLoad=false`），点击「导出 PDF」后才加载该 chunk（190.2 KB gzip）。控制台 0 error、0 异常；`/about` `/blog/:slug` `/projects/:id` Markdown 正文渲染正常，7 条前台路由回归全部通过。
  - **文档同步**：本文档、`FUNCTION_REQUIREMENTS.md`（Task-D015 / D017-1~4 打勾）、`DEVELOPMENT_PLAN.md`（Day 11 / 12-14 标记完成）同步更新。
  - **状态**：✅ P2 全部完成。遗留待补项见「下一步 → 真机验收待补（需要 `LLM_API_KEY`）」。
- 📐 P2 设计变更（仅文档，未动代码，2026-11-04）：
  - **背景**：原 P2 规划了三件事 —— AI 个人助手、AI 文章摘要、AI 自动标签。复核后发现后两件对访客价值低：摘要只在详情页当一个装饰块，自动标签又容易把标签体系写乱，还要额外吞掉 P2 近一半排期。于是 P2 收缩为**只做 AI 个人助手，但把它做成访问者可直接用（无需登录）的公开能力** —— 访客打开 `/ai` 就能问「他做过哪些 AI 项目」，不用注册、不用登录，这才是真正的差异化。
  - **范围变化**：
    - ✅ 保留并强化：`Task-D015`（LLM 接入）+ `Task-D017`（RAG + SSE 个人助手）。
    - ❌ 取消：`Task-D016`（AI 文章摘要 + 自动标签），连带 `AiService.summarize/tag`、`POST /api/admin/ai/summary`、`POST /api/admin/ai/tags`、文章发布 / 编辑时自动调用、管理端手动触发按钮**全部不实现**。`ai_summary` / `tags` 字段保留，改由作者在后台手填。
    - 🔓 权限变化：`POST /api/ai/chat` 由「管理端接口」变为**公开接口**，`/api/ai/**` 不在 `AuthInterceptor`（只拦 `/api/admin/**`）范围内，无需 `Authorization`。
  - **访问者可用带来的四个新设计点**（原设计都没考虑，因为默认只有作者自己会点）：
    1. **无账号会话**：`crypto.randomUUID()` 生成 `sessionId` 存 `sessionStorage`（关标签页即失效），服务端首帧回传纠正后的 id；多轮上下文放 Redis `ai:chat:ctx:{sessionId}` LIST，只留最近 3 轮、TTL 1800s。**不落库 `ai_chat_log`**（匿名访客对话不持久化，降低隐私与清理负担）。
    2. **三级限流 + 成本上限**：L1 `ai:chat:lock:{ip}` 5 秒 1 次（`42902`）→ L2 单 IP 日 30 次（`42903`）→ L3 全站日 500 次（`42903`）；单次上下文 ≤ 2500 字输入、≤ 300 token 输出，折算单次约 ¥0.005~0.01，全站日成本 ≈ ¥3、月 ≈ ¥90。Redis 不可用时降级放行（限额失效优于功能全挂）。
    3. **降级不白屏**：未配置 `LLM_API_KEY` / LLM 401·429·5xx / 首 token 超 20s / 检索零命中 —— 一律**不返回错误码**，改为在 SSE 内输出兜底话术 + `[DONE]`，不把上游错误原文透给访客。
    4. **安全**：Prompt 注入靠 `<<< >>>` 结构隔离 + System 硬规则；输出 XSS 靠纯文本增量 + `markdown-it({html:false})` + 引用标题转义；API Key 只走环境变量、日志打码；语料白名单 `profile` / `project(status=1)` / `article(status=1)`，`message` / `admin` / `ai_chat_log` 永不进 Prompt。
  - **文档改动**：
    - `PROJECT_DESIGN.md`：§一 面向场景、§二 页面规划（`AI.vue` → `AIChatView.vue`，标注公开可访问）、§三 P2 表（三行 → 一行 + 范围调整说明）、§四.3/4.4/4.5（`useChatStore` 会话态、路由守卫声明 `/ai` 不判登录、`api/ai.ts` 含 sessionId 管理）、§五.3 AI 模块（三接口 → 一接口）、§九 安全设计表（+5 行 AI 相关）；**§六 整节重写**为「AI 个人助手设计（P2，核心差异化 · 访问者可用）」，含 6.0 能力边界 / 6.1 全链路 / 6.2 页面结构与交互 / 6.3 RAG 检索路由与上下文预算 / 6.4 Prompt 设计 / 6.5 无账号会话 / 6.6 SSE 协议 / 6.7 限流与成本 / 6.8 降级容错 / 6.9 安全 / 6.10 验收标准 / 6.11 子任务拆解。
    - `FUNCTION_REQUIREMENTS.md`：§二 M6 说明加「公开能力，访客无需登录」；§三.3 P2 任务改为 `Task-015` + `Task-017` 并写明取消 `Task-016` 的理由；**F06 整节重写**（页面组成 / 数据流程 / 接口与 SSE 示例 / 错误码 / 会话管理 / 安全要求 / 验收标准 / 依赖）；§五 `Task-D015` 细化（环境变量、超时、`isAvailable()`、日志打码）、`Task-D016` 标 ~~删除线~~ + ❌ 已取消、`Task-D017` 拆为 D017-1~D017-4；§六 依赖图改为 `D015 → D017`，D016 移出链路。
    - `API_DOCUMENT.md`：认证方式行改为「仅 `/api/admin/**` 需 token」；§四 AI 模块重写（4.0 公共约定、4.1 请求头/字段约束/SSE 帧序列/references 子结构/心跳/错误码/限流表/curl 示例/前端消费注意、4.2·4.3 标 ❌ 已取消）；§八 错误码细化 `42902` 并新增 `42903`；§九 清单删掉两个管理端 AI 接口、AI 行标「公开（无需登录）/ SSE」。
  - **未动**：所有 P0 / P1 已完成记录、遗留 R1~R5、代码目录。本次是纯设计文档变更，`mvn package` / `npm run build` 均无需重跑。
  - **状态**：✅ 四份文档已同步，P2 可直接按 `Task-D015` 开工。
- ✅ SEO 动态 title/description（Day 10 最后一项）：
  - **方案**：新增 `src/utils/seo.ts` —— `applyDocumentTitle(pageTitle, description?)`（站点名取自 `useSiteStore`，未加载时先 `load()` 再补全，失败兜底「袁正宇」；调用后拼接 ` - 袁正宇` 写入 `document.title`，并 `upsertMetaDescription` 创建 / 更新 `<meta name="description">`）+ `cleanTextForMeta(md, maxLen=160)`（清洗 Markdown 为纯文本摘要，压缩空行、按 160 字截断）。
  - **路由元信息**：`router/index.ts` 全部前台 / 管理端路由补 `meta: { title, description }`（`declare module 'vue-router'` 增强 `RouteMeta` 类型）；复用既有 `afterEach` 钩子，先 `applyDocumentTitle(to.meta.title, to.meta.description)` 再执行访问统计上报。
  - **详情页数据驱动覆盖**：项目详情 / 文章详情异步取数后，在组件内用 `project.title` + `subtitle/description`、`article.title` + `summary/aiSummary/content` 再次调用 `applyDocumentTitle` 覆盖通用标题；加载失败 / 不存在时降级为「项目不存在 / 文章不存在」+ 对应描述。
  - **index.html**：静态兜底保留 `<title>袁正宇 · 个人主页</title>`，新增 `<meta name="description">` 与 `og:title` / `og:description` / `og:type`。
  - **自动测试**：`npm run build`（vue-tsc + vite build）通过（485 modules）；CDP 实测 13 条路由（首页 / about / projects / projects/1 / blog / blog/rag-llm-in-practice / resume / search / 404 / projects/9999 / blog/nonexist-slug / admin/login / admin/dashboard）title 与 description 全部正确 —— 详情页被数据覆盖（`AI 个人主页助手 - 袁正宇`、`用 RAG 让 LLM 回答更靠谱 - 袁正宇`），404 与详情页 404 均有专用文案，0 JS 异常、0 控制台 error；SPA 站内点击导航跳转 5 条路由 title/description 同步更新；7 个前台路由回归正常（Hero 动画未受影响）。
  - **状态**：✅ 功能完成并验收通过。**Day 10 两项全部完成**。
- ✅ 首页 Hero 动画（Day 10）：
  - **方案**：`@vueuse/motion`（`MotionPlugin` 已在 `main.ts` 全局注册）实现 **6 处 stagger 进场动画** + **三层滚动视差**。
  - **进场动画**（`Hero.vue` 模板）：头像（左滑入 `x:-48 → 0` + 缩放 `scale:0.9 → 1`）、「Hi, I'm」（上浮 `y:-14 → 0`）、姓名 H1（`y:28 → 0`）、头衔 / 简介 / 锚点按钮组依次上浮，`enter` 用 `delay` 做 stagger（150 / 250 / 400 / 550 / 700ms），transition 统一 `easeOut`。
  - **滚动视差**（script）：改用 `@vueuse/core` 的 `useWindowScroll`（v14 中 `useScroll` 需传参，`useReducedMotion` 已移除）；三层系数——渐变层 `k=0.5`、点阵纹理层 `k=0.3`、内容层 `k=0.18`；内容层额外随滚动渐隐 `opacity: 1 - min(y/560, 0.75)`；`prefers-reduced-motion: reduce` 时禁用视差位移（保留入场动画）。
  - **踩坑记录**：`@vueuse/motion` v3 的 `useSpring` 为 controls 风格（无 `value` 属性）、`@vueuse/core` v14 无 `useReducedMotion` 导出、`useScroll` 需要参数 —— 三处 TS 报错均改为 `useWindowScroll` + 原生 `matchMedia` 规避。
  - **自动测试**：`npm run build`（vue-tsc + vite build）通过；CDP 驱动 Chromium headless 实测——9 个动画目标全部进入完成态（`opacity:1`、transform 归位 `scale(1) translateZ(0)`），滚动 800px 后三层位移精确匹配（`400px / 240px / 144px`）、内容层 opacity `0.25`；7 个前台路由（`/projects` `/projects/1` `/blog` `/blog/rag-llm-in-practice` `/resume` `/search?q=Vue` `/about`）回归 0 JS 异常、0 控制台 error。
  - **状态**：✅ 功能完成并验收通过。剩余 Day 10 SEO 任务见「下一步」。
- ✅ Task-C014 主题切换（M12）：
  - **问题**：项目原本只有亮色一套配色 —— 全部 28 个 `.vue` 文件共约 700 处颜色 utility 写死为 `bg-white` / `text-slate-900` / `bg-slate-50` 等固定值，没有暗色方案，也不跟随操作系统偏好。
  - **解决方案**（分 4 批做，先基础设施后逐层适配）：
    - **批次 1 · 基础设施**：`tailwind.config.js` 加 `darkMode: 'class'`；新增 `stores/theme.ts` —— 三档偏好（`light` / `dark` / `system`），`system` 通过 `matchMedia('(prefers-color-scheme: dark)')` 跟随操作系统并监听变化；偏好持久化到 `localStorage`（key = `theme_preference`）；`index.html` 加**内联同步脚本**，在 Vue 加载前就把 `.dark` 挂到 `<html>` 上（否则暗色用户会看到一帧亮色白闪）；`main.ts` 挂载后调 `initTheme()` 让 store 状态与 DOM 类名对齐；`style.css` 补 `html.dark` 基础底色 + `color-scheme`；新增 `components/business/ThemeToggle.vue`（太阳/月亮图标 + `aria-pressed` + `aria-label`）。
    - **批次 2 · 布局与导航**：`SiteNav`（导航项高亮 / 抽屉 / 搜索入口 / 切换按钮）、`SiteLayout`（页脚 + 外层底色）。
    - **批次 3 · 前台页面**：首页 / 关于 / 项目列表 / 项目详情 / 博客列表 / 文章详情 / 搜索 / 404 / 简历，以及 `Hero` / `SkillCloud` / `ProjectCard` / `ArticleCard` / `SectionHeader` / `SearchBar` / `HighlightText` / `ArticleTOC` / `MessageBoard` 等业务组件。
    - **批次 4 · 管理端**：`AdminLayout`（侧边栏 + 顶栏 + 切换按钮）、`AdminLoginView`、`AdminDashboardView`、`AdminArticleListView`、`AdminArticleEditorView`、`AdminMessageListView`、`AdminProjectListView`、`AdminProjectEditorView`。
  - **暗色三档配色基准**（对齐 `UI_DESIGN.md` 的「白 / 浅灰 / 深色」三档背景）：页面底 `slate-900`、交替区 `slate-950`、卡片 `slate-800`；主文 `slate-100`、次文 `slate-300` / `slate-400`、弱文 `slate-500`；边框 `slate-700` / `slate-800`。**emerald 强调色在暗色下降饱和提亮**（`emerald-600` → `emerald-400`，`emerald-50` 底 → `emerald-500/15`），保持单一强调色不喧宾夺主。
  - **v-html 内容的暗色**：`MarkdownViewer` 的正文是 `v-html` 注入的，Tailwind 的 `dark:` 变体作用不到 —— 改用 `:global(html.dark) .markdown-body :deep(...)` 覆盖代码块 / 引用 / 表格 / 链接等 10 处硬编码 hex。
  - **PDF 导出保持白纸**：简历页导出 PDF 与浏览器打印时**必须**是亮色（简历是「白纸」，不该是黑底）。做法是 `stores/theme.ts` 的 `withoutDark(fn)` —— 临时摘掉 `<html>` 上的 `.dark` 类名，执行完再恢复。Tailwind 的 dark 变体是 `.dark .dark\:xxx` 形式，摘掉类名即整棵子树回落到亮色，比逐元素写 `print:` 覆盖可靠得多。`window.print()` 另用 `beforeprint` / `afterprint` 事件兜底。
  - **踩坑记录**：
    - **管理端 22 个表单控件缺背景色** —— `AdminArticleEditorView` / `AdminMessageListView` / `AdminProjectEditorView` / `AdminProjectListView` 里的 `input` / `textarea` 只写了 `border` 没写 `bg`，暗色下落到浏览器 UA 默认的 `rgb(59,59,59)` 灰底（不是 Tailwind 的 slate-800），且文字仍是默认黑 —— 暗色下几乎不可读。已统一补 `bg-white dark:bg-slate-800 text-slate-900 dark:text-slate-100 placeholder:text-slate-400 dark:placeholder:text-slate-500`。**教训：加暗色变体时不能只盯着「有 `bg-white` 的地方」，还要扫「压根没写颜色的控件」**。
    - **后端 jar 被锁导致 `mvn package` 失败** —— 旧后端进程仍在运行，Windows 下无法重命名被占用的 jar，`repackage` 报 `Unable to rename ... .jar.original`。先停进程再删旧 jar 重新打包即可。**注意：`mvn package` 会覆盖运行中的 jar，务必先停后端**。
  - **联调**：`npm run build`（vue-tsc 类型检查 + vite build）通过；核对源码用到的 **58 个** `dark:` 工具类全部正确生成进构建产物 CSS（`/` 会被转义成 `\/`，校验时要用转义后的写法比对，否则全是假阴性）。
  - **浏览器实测**（Chromium，亮/暗两套各跑一遍）：
    - 切换生效 —— 点导航栏月亮图标 → `<html class="dark">` 挂上、body 底色 `rgb(15,23,42)`、图标变太阳、按钮 `aria-label` 变「切换到亮色模式」；再点一次回亮色，body 恢复 `rgb(255,255,255)`。
    - 持久化 —— 切到暗色后刷新页面，`<html class="dark">` 仍在、localStorage `theme_preference=dark` 保留、导航栏底色仍是 `rgba(15,23,42,0.95)`；切到亮色刷新同样保持。
    - `system` 模式 —— 存 `theme_preference=system` 后刷新，实际主题跟随系统（本机系统为亮色 → 解析为亮色），与 `matchMedia` 结果一致。
    - 逐页配色 —— 前台 6 个页面（`/` `/about` `/projects` `/blog` `/resume` `/search`）+ 详情页（`/projects/1` `/blog/1`）在暗色下：body/主区底色 `rgb(15,23,42)`、卡片 `rgb(30,41,59)`、卡片边框同色系、标题 `rgb(241,245,249)`；亮色下：body `rgb(255,255,255)`、卡片 `rgb(255,255,255)`、边框 `rgb(226,232,240)`、标题 `rgb(15,23,42)`。
    - 管理端 —— `/admin/dashboard` 侧边栏 `rgb(2,6,23)`、卡片 `rgb(30,41,59)`；`/admin/projects` `/admin/articles/new` `/admin/messages` 的输入框底色 `rgb(30,41,59)`、文字 `rgb(241,245,249)`、边框 `rgb(71,85,105)`，修复前的 UA 灰底已消除。
    - 控制台无 error（仅 `front-matter` 依赖的 Vite 外部化 warning，与本功能无关）。
  - **已知限制**：移动端抽屉（`md:hidden`）的暗色样式已按同一套规范写好，但测试环境视口固定 1272px 宽，未能实际触发抽屉态验证 —— 需手动用窄视口 / 真机确认。
  - **状态**：✅ 功能完成并验收通过。P1 阶段 6/6 全部完成。
- ✅ 全站导航栏（SiteNav + SiteLayout）：
  - **问题**：此前**所有前台页面都是各自独立的视图**，`App.vue` 里只有一个裸 `<RouterView />`，**没有任何全局导航组件**。后果是：`/search`、`/about` 等页面进入后**无法回到首页** —— 只有首页 Hero 里有锚点按钮，项目详情 / 文章详情各有一个「← 返回列表」，但**列表页本身没有回首页的入口**，用户只能靠浏览器后退键或手改 URL 回家。这是信息架构层面的缺陷，不是单个页面的 bug。
  - **根因**：`UI_DESIGN.md` 定义的页面结构是「单页纵向滚动 + Section 交替」，**默认站点只有首页一个长页面**，其余页面（`/about` `/projects` `/blog` `/resume` `/search`）是后来陆续加的，加的时候没有补全局导航 —— 每加一个页面就多一处「进得去出不来」的死角。
  - **解决方案**：
    - 新增 `components/layout/SiteNav.vue` —— 全站导航栏。左侧 Logo（`A` 头像块 + 姓名）**始终是回首页的入口**；右侧桌面端导航「首页 / 关于 / 项目 / 博客 / 简历」+ 搜索按钮，当前路由高亮（`aria-current="page"` + emerald-50 底色）；移动端折叠为汉堡按钮 + 抽屉，路由变化自动收起。
    - 新增 `components/layout/SiteLayout.vue` —— 前台统一布局壳：`SiteNav` + `<RouterView />` + 统一页脚。管理端路由（`/admin/**`）通过 `showSiteChrome` 判断跳过，不影响 `AdminLayout`。
    - `router/index.ts` 改为**嵌套路由**：`/` 下挂全部前台页面（`home` / `about` / `projects` / `project-detail` / `blog` / `article-detail` / `resume` / `search` / `not-found`），父级 `component` 指向 `SiteLayout.vue`。**404 页也移进前台布局** —— 出错时同样能导航回首页。
    - 新增 `stores/site.ts`（`useSiteStore`）—— 缓存站点名，避免每个页面各拉一次 `/api/profile`。
    - 收敛重复页脚：`HomeView.vue` / `AboutView.vue` / `ResumeView.vue` 原本各自带一份 footer，统一删掉，页脚只保留在 `SiteLayout` 一处。
    - `NotFoundView.vue` 顺手修正配色 —— 原来用的是 `primary-500`（蓝），与站点 emerald 主题不符，改为 `emerald-500`；`primary` 色板在 `tailwind.config.js` 里定义但全站未使用。
  - **打印兼容**：简历页有 PDF 导出，`SiteNav` 与页脚都加 `print:hidden`，实测 `@media print` 规则里 `.print\:hidden { display: none; }` 生效，导出 PDF 不含导航栏。`ResumeView` 原本的 `print:hidden` 页脚删除后，打印效果不受影响。
  - **踩坑记录**：布局组件里最初写的是 `<slot />`，嵌套路由**完全不渲染子页面**（页面全空白，只剩导航栏）—— 嵌套路由的渲染出口必须是 `<RouterView />`，`<slot />` 只对手动传参的组件有效。详见 `PROBLEM_RESOLUTION.md`。
  - **浏览器实测**：9 个前台路由（`/` `/about` `/projects` `/projects/1` `/blog` `/blog/:slug` `/resume` `/search?q=Vue` `/no-such-page`）全部有导航栏 + logo 回首页入口 + 正确的高亮项，无横向滚动条（`scrollWidth == clientWidth`）；点 logo 从 `/search` 成功跳回 `/` 且首页内容完整渲染（Hero + 6 个 Section + h1「袁正宇」）；404 页也带导航；管理端 `/admin/dashboard` **不出现**前台导航、侧边栏 4 个菜单项完整、控制台无报错。
  - **移动端**：临时去掉 `md:hidden` 验证抽屉逻辑 —— 点汉堡按钮抽屉展开含 6 个入口、`aria-expanded` 变为 `true`、图标切换为 X；点抽屉里的「关于」跳转成功且抽屉自动收起、`aria-expanded` 回到 `false`。随后已恢复 `md:hidden`。
  - **状态**：✅ 完成。导航栏成为后续所有前台页面的默认基础设施，新增页面只需放进 `SiteLayout` 的 children 即自动获得导航。
- ✅ Task-C013 搜索功能（M7）：
  - **后端**：**零改动** —— `ProjectQuery.keyword` / `ArticleQuery.keyword` 早已支持 LIKE 模糊匹配（`ProjectServiceImpl.pageProjects` 匹配 title/subtitle/description，`ArticleServiceImpl` 匹配 title/summary/content/tags），本次仅实测确认可用。
  - **前端**：
    - 新增 `components/business/SearchBar.vue` —— 受控搜索框，`useDebounceFn` 300ms 防抖，`@search` 在防抖结束后触发；带清空按钮（清空时立即触发 `@search('')`，不走防抖）。
    - 新增 `components/business/HighlightText.vue` —— 关键字高亮，先对原文做 HTML 转义再把命中片段包进 `<mark>`，**只允许 `<mark>` 一个标签进 DOM**，杜绝 XSS。
    - 新增 `composables/useSearchData.ts` —— 并行拉 `/api/projects?keyword=` 与 `/api/articles?keyword=`，用 `Promise.allSettled` + 逐组 `catch`，任一接口失败只清空该组，不影响另一组。
    - 新增 `views/SearchView.vue` —— `/search` 路由页，顶部大号搜索框 + 结果按「项目 / 文章」分组卡片；关键字写入 URL query（`?q=xxx`），支持分享与前进后退；`route.query.q` 变化时回填输入框。
    - `router/index.ts` 注册 `/search`；入口：`Hero.vue` 加「搜索」按钮，`ProjectsView.vue` / `ArticlesView.vue` 加「全站搜索」入口。
  - **联调**：`npm run build`（vue-tsc 类型检查 + vite build）通过；`SearchView` 单独打包 8.99KB chunk；接口实测 `keyword=AI` → 项目 3 个 + 文章 1 篇，`keyword=Vue` → 1+1，`keyword=Spring` → 1+1，`keyword=RAG` → 项目 1 + 文章 1，`keyword=Pinia` → 项目 0（技术栈字段不参与项目搜索，符合预期）。
  - **浏览器实测**：
    - 防抖生效 —— 逐字输入 `Spring`（6 字符）只触发 **1 轮** 请求（`/api/projects?keyword=Spring` + `/api/articles?keyword=Spring`），未出现逐字符请求风暴。
    - 结果分组正确 —— `?q=Vue` 渲染「项目 1 个 / 文章 1 篇」两组，高亮 `<mark>` 共 3 处（标题 + 副标题 + 标签）。
    - 三种状态齐全 —— 未输入（"输入关键字开始搜索"）/ 无结果（"没有找到与「xxx」相关的内容"）/ 有结果，均渲染正常。
    - 清空按钮生效 —— 点 × 后输入框清空、URL 回退到 `/search`、结果区重置为初始态。
    - XSS 验证 —— 输入 `<img src=x onerror=alert(1)>`，DOM 内 `img` 标签数 = 0、`script` 数 = 0、原始 HTML 不含注入串，仅作为纯文本显示在提示语里，控制台无报错。
    - 链接可达 —— 结果卡片跳 `/projects/1` 与 `/blog/rag-llm-in-practice` 均正常渲染详情页，无 404。
    - 回归 —— 博客页原有的本地搜索框（标题/摘要/标签）仍正常，输入 `RAG` 过滤出 1 篇，未被本次改动影响。
    - 控制台无 error（仅 `html2pdf.js` 依赖的 Vite 外部化 warning，与本功能无关）。
  - **已知限制**：当前为 LIKE 模糊匹配，未启用 `FTS5` 全文检索；文章量 > 1000 时再考虑落 FTS5 虚拟表（见 DATABASE_DESIGN § 八）。项目搜索只匹配 title/subtitle/description，**技术栈字段不参与匹配**（`Pinia` 搜不到属预期行为）。
  - **状态**：✅ 功能完成并验收通过。无新增遗留。
- ✅ Task-C011 访问统计（M10）：
  - **后端**：新增 `StatsService` + `StatsServiceImpl` + `StatsController`（`POST /api/stats/pv`）+ `AdminStatsController`（`GET /api/admin/stats/overview`）；新增 `StatsReportDTO` / `StatsReportVO` / `StatsOverviewVO`。纯 Redis 方案，**未新增数据表**，init.sql 无需改动。
  - **Redis Key 设计**：`pv:counter:{date}`（当日 PV，INCR）+ `pv:uv:{date}:{ip}`（访客去重标记，TTL 86400）+ `pv:uvset:{date}`（当日 UV 集合，TTL 8 天）+ `pv:page:{date}:{path}`（页面 PV）+ `pv:page:uvset:{date}:{path}`（页面 UV 集合）。UV 用「每 IP 一个 TTL 标记 + 一份当日 Set」双 key：TTL 实现按天独立计 UV，Set 让 SCARD 能 O(1) 取当日 UV 与 7 日趋势。
  - **页面维度**：额外统计每页独立 PV / UV，Dashboard 按路径分组展示，PV 倒序取前 10。
  - **路径归一化**（服务端统一处理）：剥离 query string 与 hash、去末尾斜杠（根路径保留 `/`）、`/admin/**` 直接忽略（作者后台浏览不计入访客）、超长截断至 200 字符。
  - **前端**：新增 `api/stats.ts`（`reportPageView`）；`router/index.ts` 加 `afterEach` 钩子 —— 每次路由切换上报一次页面路径，`/admin/*` 跳过；上报失败静默忽略（统计是旁路能力，不阻塞页面渲染）。
  - **管理端**：`api/admin.ts` 新增 `fetchStatsOverview` + `StatsOverview` 类型；`AdminDashboardView.vue` 新增「访问统计」区 —— 今日 PV / 今日 UV / 昨日 PV / 昨日 UV 四张卡 + 近 7 日 PV 趋势柱状图 + 今日页面访问分布（带进度条与中文路径标签）。
  - **Redis 不可用降级**：所有 Redis 操作包 try/catch，异常时打日志并返回零值，不影响前台页面渲染。
  - **联调**：`mvn package` + `npm run build` 通过；接口实测：同 IP 连报 PV 1→2 而 UV 恒为 1 / 换 IP 后 UV +1 / `/admin/dashboard` 上报返回 pv=0（不计数）/ `/blog/?page=2` 归一化为 `/blog` / 空 path 返 400 / 管理端无 token 返 401；Redis key 与 TTL 实测正确（`pv:uv:*` TTL≈86387s，`pv:uvset:*` TTL≈691195s）。
  - **浏览器实测**：5 个前台页面（`/` `/about` `/projects` `/blog` `/resume`）均上报且渲染正常，站内跳转同样生效；`/admin/dashboard` 加载 PV 增量 0；Dashboard 四张卡 + 趋势图 + 分布列表全部渲染正常；控制台无 error（仅 `front-matter` 依赖的 Vite 外部化 warning，与本功能无关）。
  - **Bug 修复**：趋势柱状图柱体渲染高度为 **0px**（`height:%` 的父级 flex 容器被压成内容高度，`100%` 相对 43px 计算后取整为 0）—— 改为在固定 `h-24` 轨道内填充百分比，实测今日柱 96px、其余日 1.91px，渲染正常。
  - **测试数据**：本次产生的 Redis `pv:*` 测试 key 已全部清理，归零。
  - **状态**：✅ 功能完成并验收通过。无新增遗留。
- ✅ Task-C010 留言板（M9）：
  - **后端**：新增 `Message` 实体 + `MessageMapper` + `MessageService(Impl)` + `MessageSaveDTO` / `MessageQuery` + `MessageVO`；新增 `MessageController`（`POST /api/messages` 提交 / `GET /api/messages` 列表）+ `AdminMessageController`（`GET /api/admin/messages` 全部列表 / `PUT /api/admin/messages/{id}/status` 显隐切换）；`message` 表沿用 init.sql 里已建好的表，无需改 DDL。
  - **限流**：Redis **ZSET 滑动窗口**（key = `message:rate:{ip}`，60s 内 1 条），不是固定窗口计数器 —— 固定窗口在窗口边界会漏放 2 条。Redis 不可用时降级放行并打日志，避免 Redis 抖动导致留言功能整体不可用。超限抛 429 业务异常。
  - **数据隔离**：`email` / `ip` 只在管理端返回，前台列表一律抹掉（`toVO(m, stripPrivate)`）。`targetType=article` 必须带 `targetId`；`home` 场景强制清空 `targetId`。
  - **前端**：新增 `api/message.ts`（`fetchMessages` / `createMessage`，带 `unwrap()` 业务码守卫）；新增 `components/business/MessageBoard.vue`（列表 + 表单 + 提交后乐观更新）；首页新增 Section 04「留言板」，文章详情页正文下方接入留言板；新增 `views/admin/AdminMessageListView.vue`（关键字搜索 / 状态筛选 / 分页 / 显隐切换），`/admin/messages` 路由 + 侧边栏导航项 + Dashboard 快速入口。
  - **联调**：`mvn package` + `npm run build`（410 modules）通过；接口实测：提交 200 / 二次提交 429 / 缺字段 400 / 非法 targetType 400 / 管理端无 token 401 / 显隐切换后前台列表同步增减；浏览器实测：首页与文章页留言板渲染、提交、隔离（文章页只显示本文章留言）全部通过，管理端显隐切换联动前台通过，控制台无报错。
  - **测试数据**：本次产生的 13 条测试留言已全部从数据库删除，留言表归零。
  - **状态**：✅ 功能完成并验收通过。遗留 R5（管理端无删除接口）见上方「已知遗留」，**本轮明确不补**。
- 🐛 修复【严重 · 假成功 + 静默丢数据】留言提交被限流/校验拦截时，前端仍提示「留言已提交」：
  - **根因**：后端业务错误一律返回 **HTTP 200**，错误码只放在 body（`{code:429}` / `{code:400}`）。而 `request.ts` 的响应拦截器只在 **HTTP 层出错**时 reject，业务码 `code !== 200` 从未被检查 —— 于是 `await createMessage()` 走成功分支，执行乐观更新插入一条实际不存在的留言并把 `total` +1，用户以为成功，刷新后留言凭空消失。
  - **修复**：`api/message.ts` 加 `unwrap()` 守卫（与 `api/admin.ts` / `api/auth.ts` 同款），业务码非 200 时抛错 reject。修复后：429 → 红色提示「留言太频繁，请 1 分钟后再试」，不插入列表、计数不变、textarea 内容保留可改后重试；400 → 红色提示「content: 留言内容不能为空」。
  - **注意**：这是**通用坑**，本项目所有后端业务错误都是 HTTP 200 + body 业务码。新增 API 时必须带 `unwrap()`，否则业务错误会被静默当成成功。
- 🐛 修复【时间差 8 小时】乐观插入的留言时间显示错误：
  - **根因**：前端乐观更新用 `new Date().toISOString()` 拼时间（UTC），服务端返回的是本地时间（Asia/Shanghai），导致提交后到刷新前这段时间列表顶部显示的时间比真实时间早 8 小时。
  - **修复**：后端 `POST /api/messages` 改为返回完整 `MessageVO`（insert 后回查一次拿 DB 权威 `create_time`）；前端乐观更新直接用服务端返回值，不再本地拼时间。实测提交后显示 `10:54`、刷新后仍 `10:54`，与系统本地时间一致。
- ✅ Task-C009 简历页 + PDF 导出（M8）：
  - **后端**：`profile` 表新增 `education` / `experience` 两个 TEXT 字段（JSON 数组字符串），`init.sql` 灌入 1 条教育 + 1 条经历种子；`Profile` 实体加两个字段；`ProfileVO` 加 `EducationVO` / `ExperienceVO` 静态内部类；`ProfileServiceImpl` 加 `parseEducation` / `parseExperience` 反序列化（与既有 `parseList` 同款容错风格）。
  - **前端**：新增 `views/ResumeView.vue`（A4 版式：头部 / 技能三段 / 工作经历 / 教育背景 / 亮点项目）；`router/index.ts` 注册 `/resume`；`Hero.vue` 加「查看简历」入口；新增 `types/html2pdf.d.ts`（该包无自带 types）；`types/index.ts` 加 `Education` / `Experience` 接口。
  - **PDF 导出**：`html2pdf.js` 走**动态 import**，单独打成 673KB chunk，仅在点击时加载，不拖慢首屏；导出失败自动降级 `window.print()`。
  - **联调**：`mvn package` + `npm run build` 通过；`GET /api/profile` 实测返回 `education` / `experience` 各 1 条；浏览器实测简历页 4 个 Section（技能 / 工作经历 / 教育背景 / 项目经历）+ 5 条 resume-item 全部渲染，无控制台报错，首页入口跳转正常。
  - **回归**：9 个前台路由 + 6 个管理端路由全部实测通过；管理端文章编辑器保存链路实测（浏览器保存 → DB → 公开 slug 路由可查 → 删除），测试数据已清理干净。
  - **状态**：✅ 功能完成并验收通过。遗留 R1（管理端无法编辑个人信息）/ R2（简历只列推荐项目）见上方「已知遗留」，**本轮明确不补**。
- 🐛 修复【严重 · 数据丢失】后端重启会清空管理端数据：
  - **根因**：`init.sql` 用 `DROP TABLE IF EXISTS` + `CREATE TABLE`，而 `application.yml` 配了 `spring.sql.init.mode=always` + `schema-locations`，**每次启动都重跑一遍**，把管理端写入的文章 / 项目全删了再灌种子。实测：新建文章 → 重启后端 → 文章消失。
  - **修复**：`init.sql` 全量改幂等写法 —— 建表 `CREATE TABLE IF NOT EXISTS`、索引 `CREATE INDEX IF NOT EXISTS`、种子 `INSERT OR IGNORE`（配合唯一索引 `uk_project_title` / `uk_profile_name` / `uk_article_slug`）；**彻底移除 DROP TABLE**。
  - **配套**：新增 `config/SchemaMigration.java`（`ApplicationRunner`）做增量加列 —— 因为 `IF NOT EXISTS` 不会给已存在的旧表补新列，启动期用 `SELECT name FROM pragma_table_info(?)` 检查并 `ALTER TABLE ... ADD COLUMN`。新增列时需同时更新 init.sql / DATABASE_DESIGN.md / 该类 MIGRATIONS。（**2026-11-17 已被 Flyway 取代**：该类与 init.sql 均已删除，后续加列改为新增 `V2__*.sql`。）
  - **实测**：新建文章 + 项目 → 重启后端 → 两者完整保留（articles=4 / projects=4，含 id=10 的新记录），种子数据未被重复灌入。
- 🐛 修复【500 错误】管理端创建时缺字段抛 SQL 异常：
  - **根因**：`article.category`、`project.category`、`project.description` 在 DB 是 `NOT NULL`，但对应 DTO 没有 `@NotBlank`，请求体不带这些字段时直接抛 `SQLiteException` → 500「服务器内部错误」。前端编辑器恰好总会带上 category，所以问题被掩盖。
  - **修复**：`ArticleSaveDTO.category`、`ProjectSaveDTO.category`、`ProjectSaveDTO.description` 补 `@NotBlank`；`ArticleServiceImpl.applyDto` 的 `readingTime` 补 null 兜底（DB 为 `NOT NULL DEFAULT 0`）。
  - **实测**：缺 category → `400 {message:"category: 分类不能为空"}`；缺 description → `400 {message:"description: 项目介绍不能为空"}`；正常路径仍 200。
- 🐛 修复【打印样式失效】`@media print` 写在 `<style scoped>` 内：scoped 会给选择器加属性限定，`body` / `@page` 等全局选择器全部失效，打印兜底形同虚设。已拆成独立的非 scoped `<style>` 块，浏览器实测打印规则已正确全局生效。
- ✅ Task-C012 后台编辑器（M11）：
  - **后端**：新增 `AdminArticleController`（`/api/admin/articles` 增删改查 + 列表含草稿）+ `AdminProjectController`（`/api/admin/projects` 同上）；新增 `ArticleSaveDTO` / `ProjectSaveDTO`（`@NotBlank` 校验标题/slug/正文）；`ArticleService` / `ProjectService` 扩展 `create / update / delete / adminList / adminGet`；slug 唯一性校验；`tags` 逗号分隔序列化、`techStack`/`gallery`/`links` JSON 序列化；`ArticleQuery` + `ProjectQuery` 加 `status` / `keyword`；`ArticleListVO` / `ProjectListVO` 加 `status`/`top`/`sort`/`updateTime` 供管理端列表使用。
  - **前端**：新增 `api/admin.ts`（10 个 CRUD 方法 + `unwrap()` 业务码防御）；新增 `components/layout/AdminLayout.vue`（可折叠侧边栏 + 顶部用户条 + router-view）；`router/index.ts` 改为嵌套路由，`/admin` 下挂 6 个子路由；新增 `AdminArticleListView`（搜索 / 状态筛选 / 分页 / 编辑删除）、`AdminArticleEditorView`（表单 + Markdown 编辑 + 实时预览）、`AdminProjectListView`、`AdminProjectEditorView`（三段技术栈 / Gallery / Links / 预览）；`AdminDashboardView` 加快速入口卡。
  - **联调**：`mvn package` 通过 + `npm run build` 200 modules 通过；接口实测文章 / 项目 CRUD 全通（创建 id=4 → 读取 → 更新 → 删除），无 token 返 401「未登录」，错 token 返 401「Token 无效或已过期」；前端 5173 + Vite proxy → 8080 链路验证通过。
  - **Bug 修复**：`api/auth.ts` 路径重复 `/api` 前缀（baseURL 已有 `/api`）导致登录 404 → 前端读 null 崩溃；`api/auth.ts` + `api/admin.ts` 增加业务码判断，失败转 reject。详见 `PROBLEM_RESOLUTION.md`。
- ✅ Task-B008 管理端登录（M5）：
  - **后端**：新增 `Admin` 实体 + `AdminMapper`（BaseMapper）+ `AdminService(Impl)` + `AdminLoginDTO` + `LoginVO` + `AuthController` (`/api/auth/login`、`/api/auth/logout`)；新增 `JwtUtils`（jjwt 0.12.6 API，HS512，secret 32 字节兜底，TTL 7 天）+ `IpUtils`（X-Forwarded-For / X-Real-IP 兼容）+ `AuthInterceptor`（拦截 `/api/admin/**`，解析 Bearer token 并把 adminId 写入 request attribute）；`WebConfig` 注册拦截器；`application.yml` 已含 `jwt.secret/expire/header/prefix` 全套配置；`AdminServiceImpl` 用 Hutool `BCrypt.checkpw` 校验 + 更新 `last_login_time/last_login_ip`；账号不存在 / 密码错 / 账号禁用分别抛 `40001 / 40301`。
  - **前端**：`stores/admin.ts` 升级为 Pinia setup store（token + admin + expiresIn 三态，全部 localStorage 持久化，提供 `setSession / clear / isAuthenticated`）；新增 `api/auth.ts`（`login / logout`）；`utils/request.ts` 拦截器升级为「HTTP 401 或 body.code === 401」双通道触发清 token + 跳 `/admin/login?redirect=...`（只在 `/admin/*` 路由下跳）；`router/index.ts` 新增 `/admin/login`（公开）+ `/admin/dashboard`（requiresAuth）+ `/admin/:pathMatch(.*)*` 兜底跳转 dashboard + `beforeEach` 守卫（未登录跳登录、已登录访问登录页跳 dashboard）；新增 `views/admin/AdminLoginView.vue`（深色登录卡 + 表单 + 错误提示 + loading）+ `views/admin/AdminDashboardView.vue`（顶部用户条 + 退出按钮 + 三个状态卡）。
  - **联调**：`mvn package` 通过 + `npm run build` 189 modules 通过；启动后端实测 `POST /api/auth/login {admin/admin123}` 返 `200` + token + admin(id=1/username=admin/nickname=袁正宇) + expiresIn=604800；错误密码返 `{code:40001, message:"用户名或密码错误"}`；`/api/admin/projects/1` 无 token / 错 token 均被拦截器返 `{code:401, message:"未登录"/"Token 无效或已过期"}`；`POST /api/auth/logout` 返 200。
- ✅ Task-B007 博客模块（M4）：
  - **前端**：ArticlesView（搜索 + 分类 chips + 标签 chips + 分页器）+ ArticleDetailView（深色头部 + 元信息 + 两栏布局正文/TOC + AI 摘要 + 阅读进度条 + 返回链接）；新增 `ArticleTOC.vue`（H2/H3 目录 + IntersectionObserver 滚动联动高亮 + 点击平滑滚动）；`MarkdownViewer.vue` 升级（手动遍历 tokens 收集 headings + 同名去重 id + 链接 `_blank` + 字面量 `\n` 兼容 normalize）。
  - **后端**：Article 模块已就位（Controller / Service+Impl / Mapper / Entity / DTO / VO），`GET /api/articles` 支持 category/tag/keyword/current/size，`GET /api/articles/{idOrSlug}` 支持 id 与 slug 双路由 + Redis `article:view:{id}` INCR 浏览量 + tags 反序列化。
  - **联调**：关闭 mock（`VITE_USE_MOCK=false`）走 Vite proxy → 8080；接口实测列表/详情/slug/category 筛选均 200；详情接口 viewCount 210 → 211 → 212 自动 +1；`npm run build` 183 modules 通过。
  - **Bug 修复**：DB 存 `\n` 字面量导致 `## H2` 解析异常 / `defineExpose` 跨组件传 ref 不可靠 / `md.parse()` 不触发 renderer.rules —— 详见 `PROBLEM_RESOLUTION.md`。
- ✅ Task-B006 项目展示页（首个前后端打通模块）：
  - **后端**：新增 Project Entity / ProjectMapper / ProjectService(+Impl) / ProjectController + ProjectQuery DTO + ProjectListVO / ProjectDetailVO；`GET /api/projects` 支持 `category` / `highlight` / `current` / `size` 查询，`status=1` 过滤，按 `highlight DESC, sort DESC, create_time DESC` 排序；`GET /api/projects/{id}` 返回详情，`techStack` / `gallery` / `links` 三个 JSON 字段在 Service 层反序列化。
  - **后端配置**：`application.yml` 增加 `spring.sql.init.mode=always` + `schema-locations=classpath:/db/init.sql`，启动期自动建表 + 灌种子（修复了原 db 文件存在但表缺失的遗留问题）。
  - **前端**：`ProjectsView`（分类筛选 chips + 卡片网格 + 分页器，`useProjectsData` composable 监听 category/current 自动重拉）、`ProjectDetailView`（深色头图 + 分类 / 推荐标签 + 三段式技术栈可视化 + MarkdownViewer 复用 + Gallery + 链接区），Vue Router 注册 `/projects` 与 `/projects/:id`。
  - **联调**：关闭 mock（`VITE_USE_MOCK=false`），走 Vite proxy → 后端 8080，`/api/projects?category=AI` 返回 2 条，`size=1&current=2` 分页正常，`/api/projects/1` 详情含 description / gallery / links / techStack。`npm run build` 175 modules 全通过。
- ✅ Task-B005 个人介绍页：`/about` 路由 + AboutView（Hero 头像 + 关注方向标签 + 三段技能栈 + Markdown 长文） + 通用 MarkdownViewer 组件（markdown-it + front-matter + 自动标题锚点 + 外链 `_blank`）。后端补齐 Profile 模块（Entity / Mapper / Service / Controller），`GET /api/profile` 返回 `ProfileVO`（stack/focus 字段已反序列化为 `List<String>`）。前后端均编译通过。
- ✅ Task-B004 首页：HomeView + Hero / SkillCloud / ProjectCard / ArticleCard / SectionHeader 业务组件，`useHomeData` 并行拉数据，Vue Router 已注册 `/` → HomeView，npm build 通过（169 modules）。当前依赖 `VITE_USE_MOCK=true` 的本地 mock 联调。
- ✅ Task-A002 初始化后端工程：JDK 17 / Maven 3.9.15 / Spring Boot 3.3.5 / MyBatis Plus 3.5.7 / jjwt 0.12.6 / springdoc 2.6.0 / Hutool 5.8.27，分层包结构 + Result 统一响应 + 全局异常拦截器 + MyBatis Plus 分页插件 + CORS + Swagger，`mvn package` 通过，`GET /api/test/hello` 返 200，`/swagger-ui.html` 可达。
- ✅ Task-A003 数据库初始化：`backend/src/main/resources/db/init.sql`，SQLite 方言 6 张表（profile / project / article / message / admin / ai_chat_log），含 admin（admin123 BCrypt 已校验）、profile 1 行、project 3 行（AI/MiniProgram/AI）、article 3 行（已发布）。SQLite 文件库 `.data/sqlite/tech_community.db` 随后端首次启动自动创建并执行 init.sql。
  - ⚠️ Task-C009 已把 init.sql 从「DROP + CREATE」改为全幂等写法（`CREATE TABLE IF NOT EXISTS` + `INSERT OR IGNORE`），原因见下方「修复【严重 · 数据丢失】」。
- ✅ 切换 MySQL → SQLite：pom.xml 替换 `mysql-connector-j` → `sqlite-jdbc` + `mybatis-plus-jsqlparser`；application.yml 数据源改为 `jdbc:sqlite:${user.dir}/../.data/sqlite/tech_community.db?foreign_keys=on&journal_mode=WAL`；MybatisPlusConfig 分页方言改为 `DbType.SQLITE`；docker-compose.yml 移除 mysql 服务，仅保留 redis。
*（内容由AI生成，仅供参考）*
*（内容由AI生成，仅供参考）*
*（内容由AI生成，仅供参考）*
