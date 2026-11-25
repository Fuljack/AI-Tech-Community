---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_5276e5aae83111f1a20652540072b1e8
    ReservedCode1: jPb2ezdNkpAa0+1R6ygyxqwoeu9gBOuFYxUUT/1FmV09UZe8LaXCcUF5PUPUfLa+18E+d7IeK7LwMXztTDkJxr/q9rX7XmwwAzmCFmSRL4mIO77F1MhPUGEmotpvjyfUjHyH87soZoNYHLdSTkljXcnRWGIblHd+wD5UMTNMO1RNqyuxdzv1duFT8Ds=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_5276e5aae83111f1a20652540072b1e8
    ReservedCode2: jPb2ezdNkpAa0+1R6ygyxqwoeu9gBOuFYxUUT/1FmV09UZe8LaXCcUF5PUPUfLa+18E+d7IeK7LwMXztTDkJxr/q9rX7XmwwAzmCFmSRL4mIO77F1MhPUGEmotpvjyfUjHyH87soZoNYHLdSTkljXcnRWGIblHd+wD5UMTNMO1RNqyuxdzv1duFT8Ds=
---

# 技术栈详解（AI 增强型个人开发者主页）

> 本文档对项目使用的每一项技术做 **选型说明 + 关键能力 + 在项目中的角色**，方便面试时讲解。

---

## 一、技术总览

```
┌──────────────────────────────────────────────────────────┐
│                       访客                              │
└────────────────────────┬─────────────────────────────────┘
                         │
┌────────────────────────▼─────────────────────────────────┐
│  前端：Vue3 + TS + Vite + Tailwind + shadcn-vue          │
│  ─ Markdown 渲染：markdown-it + Shiki + front-matter     │
│  ─ AI 对话 UI：流式打字机效果                            │
└────────────────────────┬─────────────────────────────────┘
                         │ RESTful API（管理端用 JWT）
┌────────────────────────▼─────────────────────────────────┐
│  后端：Spring Boot 3 + MyBatis Plus + JWT                │
└────────┬───────────────────────────┬────────────────────┘
         │                           │
┌────────▼────────┐         ┌────────▼────────┐
│    MySQL 8.0    │         │  Redis 7 主从    │
│ (InnoDB/utf8mb4)│         │ 1 主 2 从 + 2 哨兵│
└─────────────────┘         └─────────────────┘
                         │
                  ┌──────▼───────┐
                  │  LLM + RAG   │  ◄──  DeepSeek / GPT
                  └──────────────┘
```

---

## 二、前端技术栈

### 2.1 Vue 3（核心框架）

- **选用版本**：Vue 3.4+
- **关键能力**：
  - **Composition API** + `<script setup>`：逻辑复用更优雅，TypeScript 友好
  - **响应式系统**：基于 Proxy 的 `ref` / `reactive` / `computed` / `watch`
  - **生命周期**：`onMounted` / `onUnmounted` 等组合式生命周期
- **项目角色**：所有页面与组件的基础
- **面试可讲点**：
  - Composition API 与 Options API 的取舍
  - `ref` vs `reactive` 的使用边界
  - Vue 3 响应式原理（Proxy + Reflect + track/trigger）

### 2.2 TypeScript（类型系统）

- **关键能力**：
  - 静态类型检查、泛型、联合类型、类型守卫
  - `interface` 与 `type` 的差异
  - `Pick` / `Omit` / `Partial` / `Required` 等工具类型
- **项目角色**：所有 API 响应、组件 props、store state 强约束
- **面试可讲点**：类型体操、声明文件、Vue 组件 `defineProps<T>()` 泛型

### 2.3 Vite 5（构建工具）

- **关键能力**：
  - 基于 ESM 的极速冷启动（`<200ms`）
  - 原生 ESM + esbuild 预构建依赖
  - Rollup 生产打包
  - 插件机制：`@vitejs/plugin-vue`
- **面试可讲点**：Vite vs Webpack（开发态 ESM + 生产态 Rollup）

### 2.4 Vue Router 4（路由）

- **关键能力**：
  - 嵌套路由、动态路由、编程式导航
  - **路由懒加载**：`() => import('@/views/...')`
  - **路由守卫**：`beforeEach` 实现管理端登录校验
- **项目角色**：
  - 前台公开路由 + 管理端受限路由
  - 懒加载优化首屏

### 2.5 Pinia（状态管理）

- **关键能力**：
  - 组合式 store（`defineStore`）
  - 支持 Composition API 风格的 `setup store`
  - 体积小（~1KB），天然支持 TS
  - DevTools 支持
- **项目角色**：`useAdminStore` / `useThemeStore` / `useSiteStore` / `useChatStore`（AI 会话）
- **面试可讲点**：Pinia vs Vuex（移除 mutations、完整 TS 支持）

### 2.6 Tailwind CSS（样式）

- **关键能力**：
  - 原子化 CSS：`flex` / `grid` / `text-lg` / `bg-blue-500`
  - JIT 引擎按需生成
  - 暗色模式（`dark:` 前缀）
- **暗色模式策略**（Task-C014 实现）：`darkMode: 'class'` —— 由 `<html>` 上的 `.dark` 类名控制，**不是** `prefers-color-scheme` 媒体查询（媒体查询无法覆盖用户手动切换）。
  - 切换开关：`stores/theme.ts` 的 `useThemeStore`（`light` / `dark` / `system` 三档，偏好持久化到 `localStorage`）
  - 防首屏白闪：`index.html` 内联同步脚本在 Vue 加载前就把 `.dark` 挂上 —— CSS 加载和 JS 初始化之间不会有亮色一帧
  - 三档背景对应 `UI_DESIGN.md` 的白 / 浅灰 / 深色：`slate-900`（页面底）/ `slate-950`（交替区）/ `slate-800`（卡片）
- **项目角色**：所有页面与组件样式
- **面试可讲点**：原子化 CSS vs BEM，JIT 原理

### 2.7 shadcn-vue（基础组件）

- **关键能力**：
  - 基于 **Radix Vue**（无样式可访问性组件）
  - **不是组件库，而是源码**：复制组件代码到项目，自由修改
  - 与 Tailwind 完美集成
- **项目角色**：Button / Modal / Input / Dropdown / Toast 等基础组件
- **面试可讲点**：可访问性（a11y）、Radix 抽象思想

### 2.8 markdown-it（Markdown 解析）

- **关键能力**：
  - 遵循 CommonMark 规范
  - 插件机制：标题锚点、目录生成、Emoji、脚注
  - 自定义渲染规则
- **项目角色**：把后端返回 / 上传的 Markdown 文本转为 HTML

### 2.9 Shiki（代码高亮）

- **关键能力**：
  - 基于 **VSCode TextMate 语法** + 主题
  - 服务端 / 构建期高亮，零运行时开销
  - 支持 200+ 语言
- **项目角色**：Markdown 文章内代码块语法高亮
- **面试可讲点**：Shiki vs highlight.js vs Prism

### 2.10 front-matter（YAML 头解析）

- **关键能力**：解析 Markdown 文件头部的 YAML 元数据（标题、标签、日期、作者）
- **项目角色**：文章 front-matter → 文章元信息

### 2.11 VueUse（工具集）

- **关键能力**：80+ 组合式工具函数（`useLocalStorage`、`useIntersectionObserver`、`useDebounceFn` 等）
- **项目角色**：阅读进度条、滚动监听、防抖、主题切换

### 2.12 Axios（HTTP 客户端）

- **关键能力**：
  - 请求 / 响应拦截器（统一注入 Token、统一错误处理）
  - 请求取消（`AbortController`）
  - 自动 JSON 转换
- **项目角色**：与后端 API 通信

### 2.13 @vueuse/motion（动画）

- **关键能力**：声明式入场动画、滚动驱动动画
- **项目角色**：首页 Hero、项目卡片、AI 回答打字机效果

### 2.14 目录组织：按业务域垂直切（P1-⑧，2026-11-18）

- **组织方式**：原 `src/{api,components,composables,stores,utils,views,router}/` 技术层平铺改为四层语义 —— `app/`（入口与装配：main、App、router、SiteLayout、404）、`shared/`（跨域共享：request/seo/mock、site/theme store、多域复用的业务组件、api 类型）、`features/{home,article,project,ai,resume,search}/`（域内 views + 专属 components + api + composables + store + 单测）、`admin/`（管理端 9 视图 + 3 组件 + admin/setting/upload 三组 api + store + AdminLayout）
- **依赖方向**：`app → features → shared`、`admin → shared`，单向无环；`features` 各域之间零互相引用，`shared` 不反向依赖上层。入口页面（router）放 `app` 而非 features，路由表是全站装配职责
- **判据（决定一个组件放哪）**：被 ≥2 个域使用即下沉 `shared/components`（`MarkdownViewer` 被 5 处使用、`ArticleCard` / `ProjectCard` / `SectionHeader` 各 2~4 处、`MessageBoard` 被 home/article 复用）；只被单域使用才留在该域。`api/` 层同样按此原则：`api/ai` 只服务 ai 域留在域内，其余请求封装因多域共用归 `shared/api`
- **搬迁安全性**：已有 `@/*` 别名（tsconfig paths + vite alias）覆盖绝大多数引用，搬迁以「整串替换引用路径」为主；配置层只需改 `index.html` 的入口 `/src/main.ts` → `/src/app/main.ts`
- **回归断言**：搬迁只允许改引用路径字面量。验收方式是抹掉所有引用路径字面量后对 68 个源文件做内容哈希比对，新旧集合必须完全一致（本次 0 差异）；外加 `npm run test` 24 用例全绿、`npm run build`（`vue-tsc -b` 类型检查 + vite 构建）exit 0
- **固定路径**：`src/types/generated.ts` 位置不变（`npm run gen:types` 输出与 CI 漂移检测都依赖它），域重组不碰契约产物

---

## 三、后端技术栈

### 3.1 Spring Boot 3（后端框架）

- **选用版本**：3.2+
- **关键能力**：
  - 基于 Spring 6 + Jakarta EE 9+
  - 自动配置（`@AutoConfiguration`）
  - 内嵌 Tomcat
  - Java 17+ 基线
- **面试可讲点**：Spring Boot 自动配置原理、`AutoConfiguration.imports`

### 3.2 MyBatis Plus（ORM）

- **关键能力**：
  - 内置 CRUD：`BaseMapper<T>`
  - 分页插件 `PaginationInnerInterceptor`
  - 逻辑删除、字段自动填充
  - LambdaQueryWrapper 链式查询
- **项目角色**：唯一数据访问层，实体 `@TableName` 直连 MySQL 表
- **方言绑定**：`infra/config/MybatisPlusConfig.java` 注册 `PaginationInnerInterceptor(DbType.MYSQL)`
  —— 换库时这一行必须同步改（2026-11-24 已随迁库由 `DbType.SQLITE` 改为 `DbType.MYSQL`），否则分页 SQL 会按旧方言生成
- **面试可讲点**：MyBatis Plus 与 MyBatis 区别、`#{}` vs `${}`、插件原理、分页方言如何影响 `LIMIT` 生成

### 3.3 MySQL 8.0（数据库 · 独立服务）

- **选用版本**：MySQL 8.0（`mysql:8.0` 镜像，容器服务名 `mysql`）
- **关键能力**：
  - 引擎 / 字符集：`InnoDB` + `utf8mb4` / `utf8mb4_0900_ai_ci`，每表显式声明
  - 强事务、行级锁、MVCC：支撑 backend 多实例并发写
  - 驱动：`mysql-connector-j`（版本由 Spring Boot BOM 管理，不写死版本号）
  - 连接参数全部走环境变量：`MYSQL_HOST` / `MYSQL_PORT` / `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD`
  - 连接池：HikariCP，`DB_POOL_MAX_SIZE` / `DB_POOL_MIN_IDLE` 可调
- **项目角色**：个人信息 / 项目 / 文章 / 留言 / AI 日志 / 运行期配置的主存储；数据落在容器数据卷 `./.data/mysql`
- **为什么从 SQLite 迁过来（水平扩展第一步）**：
  - SQLite 是**单文件 + 单进程写锁**，后端一旦横向复制多实例就写冲突，无法水平扩展
  - 数据库独立成服务后 backend 变成无状态进程，可以多副本 + 反代负载均衡
  - MySQL 具备行级锁、MVCC、连接池与备份生态，后续加只读副本、监控都有落点
- **迁移 / 版本管理**：Flyway 10.10.0（需显式引入 `flyway-mysql`，MySQL 支持不在 `flyway-core` 内）
  - 基线脚本 `db/migration/V1__baseline.sql`（MySQL 非幂等 DDL），启动时自动执行一次
  - 已有数据的库靠 `baseline-on-migrate=true` + `baseline-version=1` 打基线，不重跑 V1
- **面试可讲点**：
  - 为什么做持久层迁移：单文件库无法支撑多实例写入
  - `TEXT` 存 JSON vs 原生 `JSON` 类型的取舍（原生 JSON 会重排键、去空格）
  - 时间字段为何用 `DATETIME` 且不写 `ON UPDATE CURRENT_TIMESTAMP`（更新时间由业务代码控制）
  - utf8mb4 下唯一索引长度为什么收在 191（`191*4 < 3072B` 索引键上限）
  - 备份方式：`mysqldump --single-transaction` 逻辑备份 vs 冷备数据卷

### 3.4 Redis 7（会话 / 限流 / 计数）+ Sentinel 主从

- **关键能力**：
  - 数据结构：String / Hash / List / Set / ZSet
  - 持久化：RDB / AOF
  - 过期策略、内存淘汰
  - **主从复制 + Sentinel 自动故障转移**（水平扩展第三步，Task-E023，2026-11-26）
- **项目角色**：后端已是纯无状态进程，**所有跨请求状态都压在 Redis**：
  - AI 会话上下文 `ai:chat:ctx:*`
  - 三级限流键 `ai:chat:lock:*`（单用户 5s）/ `ai:chat:quota:*`（日配额）/ `ai:chat:budget:*`（全站日预算）
  - 浏览量计数器、留言频次、首页 Profile 缓存（`profile:home`）
- **高可用形态**：1 主 2 从 + 2 Sentinel（`quorum=2`），主下线 5 秒判定、哨兵投票后自动提升新主；客户端用 Lettuce **Sentinel 模式**（`spring.data.redis.sentinel.master/nodes`），订阅 `+switch-master` 自动跟随新地址，切换期间后端无需重启
- **一致性取向**：异步复制，故障转移可能丢最后几百毫秒写入 —— 丢的是会话上下文 / 限流计数这类**可重建数据**，业务可接受；不做 WAIT 同步复制，避免拖慢每次写
- **面试可讲点**：哨兵为什么不保证零丢失（异步复制 + 脑裂）、为什么顺序性写入要 `min-replicas-to-write`、缓存击穿 / 雪崩 / 穿透、滑动窗口限流、单点故障治理的三步走（持久层 → 无状态副本 → 共享中间件 HA）

### 3.5 JWT（认证）

- **关键能力**：
  - 无状态 Token：Header.Payload.Signature
  - 使用 jjwt 库签发与解析
- **项目角色**：**管理端**单点登录（访客无需登录）
- **面试可讲点**：JWT vs Session、密钥安全管理、Token 刷新

### 3.5.1 安全基线（Task-E019）

| 层面 | 选型 / 做法 | 说明 |
| --- | --- | --- |
| 跨域 | Spring MVC `CorsRegistry` + 精确来源白名单 | 不用 `allowedOriginPatterns("*")`；同源部署下 CORS 实际不触发，白名单只为本地开发 |
| 传输层 | Nginx 443 TLSv1.2/1.3 + HSTS | 证书放 `certs/`（已 gitignore），HTTP 全量 301；按 `--profile https` 启用，不改变默认部署行为 |
| 响应头 | `nosniff` / `X-Frame-Options` / `Referrer-Policy` / `Permissions-Policy` | 注意 nginx `add_header` 不继承：location 内一旦有 `add_header` 就要把安全头重复声明 |
| 中间件 | Redis `--requirepass` + 端口只绑回环 | 口令走 `.env`，主节点 `requirepass`、从节点 `requirepass + masterauth`、哨兵 `sentinel auth-pass` 四处必须同步；healthcheck 用 `redis-cli --no-auth-warning -a` 适配 |
- **面试可讲点**：为什么 CORS 通配 + `allowCredentials(true)` 是高危、HSTS 与 301 的先后关系、容器化后中间件口令怎么管

### 3.6 springdoc-openapi（API 文档）

- **关键能力**：自动生成 OpenAPI 3 规范 + Swagger UI
- **项目角色**：开发与联调时接口文档
- **环境隔离**（2026-11-17）：`springdoc.*` 是**顶级配置前缀**，此前误写为 `spring:` 的子键，导致 `operations-sorter: method` 静默失效（详见 `PROBLEM_RESOLUTION.md`）。已提升为顶级键；新增 `application-prod.yml` 关闭 `api-docs` 与 `swagger-ui`；容器默认 `SPRING_PROFILES_ACTIVE=prod`；nginx 对 `/swagger-ui`、`/v3/api-docs` 直接 404
- **契约导出（P1-⑥，2026-11-17）**：`OpenApiContractTest`（`@SpringBootTest` + `@AutoConfigureMockMvc`）在 `mvn test` 阶段请求 `/v3/api-docs` 并写入 `docs/openapi/openapi.json`，无需启动端口、不连真实 Redis/LLM（`@DynamicPropertySource` 把 SQLite 指向 `target/`、`llm.enabled=false`）。契约必须**字节级可复现**：`springdoc.writer-with-order-by-keys: true` + `SwaggerConfig` 里自定义 `OpenApiCustomizer`（tags 固定自然序、`operationId` 由「HTTP 方法+路径」派生），否则每次生成的键序/ID 随机，CI diff 全是噪音
- **前端类型生成**：`openapi-typescript`（devDependency）读契约产出 `frontend/src/types/generated.ts`（`npm run gen:types`）。该包 peer 声明 `typescript@^5`、项目用 `~6.0.2`，靠 `frontend/.npmrc` 的 `legacy-peer-deps=true` 兜住，升级 typescript 时应一并升级该工具以去掉变通

### 3.7 Lombok + MapStruct

- **Lombok**：`@Data` / `@Builder` / `@Slf4j`
- **MapStruct**：编译期生成 Bean 映射代码

### 3.8 测试与持续集成

- **前端单测**：Vitest + jsdom（`npm run test`，24 用例）。SSE 帧解析从 `api/ai.ts` 抽为 `src/utils/sse.ts` 纯函数后单测——覆盖半帧残留、CRLF、心跳注释帧、非法 JSON 静默丢弃、`[DONE]` 停止解析、多字节字符被切片切开后拼回、流尾缺空行兜底；`stores/chat.ts` 覆盖 sessionId 生成/恢复/非法值丢弃、pending→streaming、空增量无副作用、abort 置 `stopped` 并落盘、150ms 节流（fake timers）
- **后端单测**：JUnit 5 + Mockito，`mvn -B verify` 共 34 用例（LLM 客户端 8 + RAG 服务 25 + OpenAPI 契约导出 1）
- **CI**：`.github/workflows/ci.yml` 双 job —— `backend`（temurin 17 + maven 缓存 + `mvn -B verify` → 契约漂移检测，失败上传 surefire 报告）、`frontend`（Node 22 + npm 缓存 + `npm ci` → 生成类型漂移检测 → `npm run test` → `npm run build`）；push / PR / 手动触发，同分支旧任务自动取消
- **契约漂移检测（P1-⑥，2026-11-17）**：两个 job 各自用仓库内已提交产物做 `git diff --exit-code` 校验，不跨 job 传 artifact —— backend 验 `docs/openapi/openapi.json` 与当前代码一致，frontend 验 `src/types/generated.ts` 与契约一致。契约过期即 CI 红，错误提示直接给出重新生成命令（`mvn -B test -Dtest=OpenApiContractTest` / `npm run gen:types`），避免「代码改了文档没改」的静默腐坏

### 3.9 包组织：按业务域垂直切（P1-⑤，2026-11-18）

- **组织方式**：由「按技术层平铺」（`controller/ service/ mapper/ entity/ dto/ vo/` 各一类桶）改为「域内纵向分层」——`com.fuljack.community` 下 8 个业务域 `auth / profile / project / article / message / stats / admin / ai`，外加无业务语义的 `common`（Result / 异常 / 全局处理）与技术设施 `infra`（config / utils / 连通性自检 controller）。每域内部再分 `controller / service / service/impl / mapper / entity / dto / vo`，只建实际存在的层（`admin`、`stats` 无 entity/mapper）
- **收益**：改一个需求只动一个目录；域的边界（谁能依赖谁）一眼可见，`infra` 不反向依赖业务域；面试可讲「为什么这么切」——按变更频率与数据归属切，而非按框架约定切
- **两处非显然归属**：`AuthInterceptor` 放 `auth`（只服务管理端 JWT 鉴权且调用 `AdminService`，放 `infra` 会形成 infra→业务域 的反向依赖）；`TestController`（`/api/test/hello|db|redis`）放 `infra.controller`（连通性自检，无业务数据语义）
- **三处随包名硬编码的配置**（新增域时必须同步，否则静默失效）：① 启动类 `@MapperScan` 逐域列举 6 个 `*.mapper` 包 —— 不能扫父包，否则各域同为无注解 interface 的 `Service` 会被注册成 Mapper；② `mybatis-plus.type-aliases-package` 用折叠标量逐行列举 6 个 `*.entity` 包 —— 该字段类型是 `String`，写 YAML 数组会在绑定阶段失败；③ springdoc 目前无包路径过滤（`SwaggerConfig` 只有 info + `OpenApiCustomizer`），若将来加 `groups` / `packagesToScan` 需同步新路径
- **回归断言**：重构不得改接口路径与 DTO/VO 结构，因此验收基准是 `docs/openapi/openapi.json` 与 `frontend/src/types/generated.ts` **字节不变**（md5 `01094041…` / `610CF3A4…`）。`mvn -B verify` 34 用例全绿 + 契约字节未变 ⇒ 零 API 行为变更
- **已知限制**：`type-aliases-package` 的别名注册仅在 MyBatis 初始化时生效，现有测试不跑真实 SQL（RAG 为 mock、契约测试只导出文档），且工程无 Mapper XML，风险低；接入集成测试时建议补一条真实查询用例覆盖别名解析

---

## 四、AI 相关（核心差异化）

### 4.1 LLM 接入（OpenAI 兼容接口）

- **能力**：AI 个人助手问答（唯一用途。原「文章摘要 / 自动标签」已于 2026-11-04 取消，见 [PROJECT_DESIGN.md](./PROJECT_DESIGN.md) § 三）
- **实现方式**：通过 `RestTemplate` / `WebClient` 调用 `/v1/chat/completions`
- **可选模型**：GPT-4o / DeepSeek / 通义千问 / Ollama 本地

### 4.2 Prompt 工程

- **角色设定**：袁正宇的个人 AI 助手
- **限定规则**：「仅基于已知资料回答，资料外问题明确告知」
- **输出格式**：第一人称、Markdown
- **温度控制**：问答 0.5（项目只有这一种 LLM 用途）

### 4.3 RAG（检索增强生成）

- **极简实现**：不依赖向量数据库
  - 「个人类」问题 → 检索 `profile` 表
  - 「项目类」问题 → 关键词匹配 `project` 表
  - 「技术类」问题 → 关键词检索 `article` 表 topN
- **进阶**：可后续接入向量数据库（pgvector / Milvus）

### 4.4 SSE 流式输出

- **后端**：`SseEmitter` 推送 `data: {content:"..."}`
- **前端**：EventSource 或 `fetch` + ReadableStream

---

## 五、基础设施

### 5.1 Docker + docker-compose

- **作用**：一键拉起 MySQL / Redis 主从哨兵（1 主 2 从 + 2 哨兵）/ 后端（可 N 副本）/ 前端（Nginx），共八组服务
- **关键文件**：`docker-compose.yml` / Dockerfile / `.dockerignore`

### 5.2 Nginx

- **作用**：静态资源服务 + 反向代理后端 API
- **关键配置**：`location /api/` 代理到后端 `8080`；**副本发现**用 `resolver 127.0.0.11 valid=10s ipv6=off` + `set $backend_pool backend:8080` + 变量 `proxy_pass http://$backend_pool`，而非静态 `upstream` 块 —— 后者只在 nginx 启动时解析一次域名、只记住一个副本 IP，`--scale backend=N` 后流量会全压在一个副本上

---

## 六、工程化

| 工具 | 用途 |
| --- | --- |
| ESLint | JS / TS 静态检查 |
| Prettier | 代码格式化 |
| Husky | Git hooks |
| lint-staged | 暂存区文件 lint |
| EditorConfig | 编辑器统一配置 |

---

## 七、为什么选 Vue 3 而不是 React

| 维度 | Vue 3 | React 18 |
| --- | --- | --- |
| 中文生态 | 极佳 | 良好 |
| 学习曲线 | 平缓 | 略陡 |
| 模板 vs JSX | SFC 模板（HTML-like） | JSX（JS-like） |
| 国内岗位 | 较多 | 较多 |
| 状态管理 | Pinia（官方） | Redux / Zustand（多选） |
| 组件库 | shadcn-vue | shadcn/ui |

> 选择 Vue 3 主要因为：**国内岗位匹配度高 + Composition API + `<script setup>` 模板直观 + Pinia 体验简洁 + Shiki 高亮生态成熟**。

---

## 八、可选扩展（按需引入）

- **向量数据库**（pgvector / Milvus）：升级 RAG 体验
- **博客评论**：Giscus（GitHub Issues 驱动）
- **访问统计**：轻量自建 / Umami
- **简历 PDF 导出**：`html2pdf.js` 或 `jsPDF` + `html2canvas`
- **动画强化**：Motion One / GSAP
- **Vue I18n**：中英双语
*（内容由AI生成，仅供参考）*
