---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_56d8a3cfe83111f1961f525400f8a581
    ReservedCode1: uW8yn6nT8Aoz6brVTeeuRf1sSR/8FO9OwIByljEFpWAoq8GLZUdHVBfHjRl679ZucTtPLJMmtK+nbl50vieMtIlVpIttKuaLXz3adMcDVkzOi839AvhUsfAPJNb96WQO5xR/6MP/QBA8W8JWcgIwo/tMhPRWQXd29BIOnAyghDkR6SFQ5h8H7isIWKg=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_56d8a3cfe83111f1961f525400f8a581
    ReservedCode2: uW8yn6nT8Aoz6brVTeeuRf1sSR/8FO9OwIByljEFpWAoq8GLZUdHVBfHjRl679ZucTtPLJMmtK+nbl50vieMtIlVpIttKuaLXz3adMcDVkzOi839AvhUsfAPJNb96WQO5xR/6MP/QBA8W8JWcgIwo/tMhPRWQXd29BIOnAyghDkR6SFQ5h8H7isIWKg=
---





﻿# Problem Resolution

> 项目问题解决知识库。记录开发过程中遇到的 Bug、异常、配置错误、架构问题、数据问题，以及最终解决方案。

> **前端路径口径说明（2026-11-18）**：P1-⑧ 已把前端目录从 `src/{api,components,composables,stores,utils,views,router}/` 技术层平铺改为 `src/{app,shared,features/*,admin}/`。本文件各条目中的前端文件路径**保留问题发生当时的原路径**（还原现场、便于对照历史 commit），映射关系为：`src/api/*` → `src/shared/api/*`（`ai` → `src/features/ai/api/`，`admin`/`setting`/`upload` → `src/admin/api/`）；`src/components/common|business|layout/*` → `src/shared/components/*`（`SiteLayout` → `src/app/layouts/`，`Hero`/`SkillCloud` → `src/features/home/components/`，`ArticleTOC` → `src/features/article/components/`）；`src/views/*` → 对应 `src/features/<域>/views/*`；`src/views/admin/*` → `src/admin/views/*`；`src/stores/{site,theme}` → `src/shared/stores/`（`admin` → `src/admin/stores/`，`chat` → `src/features/ai/stores/`）；`src/utils/*` → `src/shared/utils/*`（`sse` → `src/features/ai/utils/`）；`src/router/index.ts` → `src/app/router/index.ts`。当前结构以 `docs/PROJECT_DESIGN.md` §二 与 `docs/TECH_STACK.md` §2.14 为准。

---

## 目录

<!-- 每新增一条问题记录，在此处追加一条链接，方便检索 -->

- [示例：好友列表查询失败](#示例好友列表查询失败)
- [博客详情页 Markdown 标题全部解析进 `<h1>`](#博客详情页-markdown-标题全部解析进-h1)
- [`defineExpose` 在异步挂载场景下父组件拿不到 ref](#defineexpose-在异步挂载场景下父组件拿不到-ref)
- [SQLite 字段类型映射与 Spring Boot 配置不一致](#sqlite-字段类型映射与-spring-boot-配置不一致)
- [登录接口路径重复 api 前缀导致 404](#登录接口路径重复-api-前缀导致-404)
- [后端业务码约定与 axios reject 机制冲突](#后端业务码约定与-axios-reject-机制冲突)
- [后端重启会清空管理端写入的所有数据](#后端重启会清空管理端写入的所有数据)
- [管理端创建记录缺必填字段时返回 500](#管理端创建记录缺必填字段时返回-500)
- [`@media print` 写在 scoped 样式里导致打印兜底失效](#media-print-写在-scoped-样式里导致打印兜底失效)
- [接口文档写了但后端没实现的接口没有标注](#接口文档写了但后端没实现的接口没有标注)
- [留言提交被限流拦截时前端却提示「提交成功」](#留言提交被限流拦截时前端却提示提交成功)
- [乐观插入的留言时间比真实时间早 8 小时](#乐观插入的留言时间比真实时间早-8-小时)
- [SQLite JDBC 驱动无法处理含中文的数据库路径](#sqlite-jdbc-驱动无法处理含中文的数据库路径)
- [趋势柱状图柱子渲染高度为 0px](#趋势柱状图柱子渲染高度为-0px)
- [前台页面没有全局导航，进入后回不了首页](#前台页面没有全局导航进入后回不了首页)
- [嵌套路由布局用 `<slot />` 导致子页面全部空白](#嵌套路由布局用-slot-导致子页面全部空白)
- [Hero 动画使用 @vueuse/motion v3 API 适配踩坑](#hero-动画使用-vueusemotion-v3-api-适配踩坑)
- [SEO 动态 title/description 实现注意事项](#seo-动态-titledescription-实现注意事项)
- [本地 Docker 引擎不可用导致容器化部署无法验收](#本地-docker-引擎不可用导致容器化部署无法验收)
- [容器化后 SQLite 相对路径失效与数据不持久](#容器化后-sqlite-相对路径失效与数据不持久)
- [CORS 通配来源叠加允许携带凭据](#cors-通配来源叠加允许携带凭据)
- [Redis 无密码与缺失 HTTPS 的上线缺口](#redis-无密码与缺失-https-的上线缺口)
- [本地 dev 模式下 `/uploads/**` 图片打不开](#本地-dev-模式下-uploads-图片打不开)
- [前台静默破图：种子数据图片路径根本不存在](#前台静默破图种子数据图片路径根本不存在)
- [`v-html` 渲染的 Markdown 正文图片无法套统一图片组件](#v-html-渲染的-markdown-正文图片无法套统一图片组件)
- [直接替换容器内 SQLite 主库文件导致后端 SQLITE_CANTOPEN](#直接替换容器内-sqlite-主库文件导致后端-sqlite_cantopen)

---

## 使用说明

每条记录包含：

1. **问题描述** — 出现了什么问题
2. **错误表现** — 报错信息、异常现象、影响范围
3. **问题原因** — 根本原因分析
4. **解决方案** — 修改了什么、如何修复
5. **涉及模块** — 关联的模块
6. **最终结果** — 是否解决
7. **经验总结** — 如何避免再次出现

**记录原则：**

- ✅ 已解决的、有复用价值的、影响项目结构的问题
- ❌ 普通代码修改、简单新增功能、一次性调试过程

> **口径声明（2026-11-24）**：本文件是**历史复盘**，条目按发生时的事实保留，不随技术栈演进回改。持久层已于 2026-11-24 由 SQLite 迁回 **MySQL 8.0**（Task-E021，见 [CURRENT_STATUS.md](./CURRENT_STATUS.md)），因此涉及 SQLite 的条目（字段类型映射、`SQLITE_CANTOPEN`、容器内 `.db` 相对路径、中文路径、`-wal`/`-shm` 运维等）**其结论已不适用于当前代码**，仅作为「为什么当初那样选 / 换库时要一并检查什么」的决策依据保留；换库迁移本身要复查的点，已收敛进 [db/migration/README.md](../backend/src/main/resources/db/migration/README.md) §9。

---

## 示例：好友列表查询失败

### 问题描述

好友列表页面无法正常加载好友数据。

### 错误表现

- 调用 `friend-list` 云函数后返回空数据
- 前端控制台无报错，但列表为空
- 仅影响好友模块，业务其他功能正常

### 问题原因

前端传递 `userId`，后端仍然使用 `openid` 查询，导致用户身份标识不一致，查询不到对应的关联记录。

### 解决方案

统一用户身份体系，业务层全部使用 `userId`。

修改内容：

- `friend-list` 云函数：使用 `userId` 作为查询条件
- `friend-request` 云函数：使用 `userId` 建立关联
- 好友数据结构：移除冗余的 `openid` 字段

### 涉及模块

- 用户模块
- 好友模块

### 最终结果

好友列表正常返回，问题解决。

### 经验总结

项目中用户唯一标识必须统一，避免多个身份字段（`userId` / `openid` / `unionid` 等）同时作为业务关联，否则极易产生跨模块数据不一致问题。

---

<!-- 在此处追加新的问题记录 -->

## 博客详情页 Markdown 标题全部解析进 `<h1>`

### 问题描述

打开任意文章详情页（`/blog/<idOrSlug>`），正文里所有 `## H2`、`### H3` 标题都被当成普通文本塞进第一个 `<h1>` 段落，整篇文章只有一个 H1，三段内容连成一片。

### 错误表现

- DOM 查询 `document.querySelectorAll('.markdown-body h2').length === 0`
- TOC 渲染结果为空（因为没有 H2 可收集）
- 视觉上"H2 文字和正文连在一起、没有段落分隔"

### 问题原因

**两层叠加**：

1. **数据层**：[backend/src/main/resources/db/init.sql](file:///d:/项目/AI-Tech-Community/backend/src/main/resources/db/init.sql) 中 article.content 字段在 SQL 字面量里写的是 `\\n`（双反斜杠 + n），SQLite 实际存的是字面量 `\n` 两个字符，而不是真换行符（CHAR(10)）。前端拿到的是 `"# 标题\\n## 子标题"` 而不是 `"# 标题\n## 子标题"`，markdown-it 自然把第二行当成 H1 的延续。
2. **解析层**：`md.parse()` 只走 lexer、不调用 `renderer.rules.heading_open`，所以即使我们在 rule 里挂 `__toc` 元信息收集 tags，parse 阶段也不会被触发，必须手动遍历 tokens 找 `heading_open` token + 紧随其后的 inline token。

### 解决方案

**前端修复**（不修改后端、避免改 DB seed 数据带来的回归）：

- [MarkdownViewer.vue](file:///d:/项目/AI-Tech-Community/frontend/src/shared/components/MarkdownViewer.vue) 新增 `normalize(s)` 函数：
  ```ts
  function normalize(s: string): string {
    return s.replace(/\\r\\n|\\n|\\r/g, (m) =>
      m === '\\r\\n' ? '\r\n' : m === '\\n' ? '\n' : '\r',
    )
  }
  ```
  在 `content` computed 和 `parseHeadings` 入口处都先 `normalize()`。
- `parseHeadings` 不再依赖 `__toc` 元信息，改为手动遍历 tokens 取 `heading_open` 后下一个 inline token 的 `.content`。

### 涉及模块

- 博客模块（前端 Markdown 渲染）

### 最终结果

`document.querySelectorAll('.markdown-body h2').length === 3` 验证通过；TOC 三个链接都能跳到对应锚点。

### 经验总结

- **DB 存 Markdown 用真实换行**：SQLite 没有原生 `\n` 转义，写脚本时用多行字符串字面量（或 `replace(content, '\\n', char(10))`）。
- **markdown-it 的 `parse` ≠ `render`**：`md.parse()` 只产出 token 流、不触发任何 renderer.rules，需要提前收集元信息必须手动遍历 tokens；只有 `md.render()` 才会跑渲染规则。
- **兼容策略**：当无法改上游数据时，在渲染前做 `normalize` 兜底比要求上游清洗更稳健，但要在文档里明确"这是兜底，长期应改上游"。

---

## `defineExpose` 在异步挂载场景下父组件拿不到 ref

### 问题描述

详情页 ArticleDetailView 用 `ref="markdownRef"` + watch `markdownRef.value?.headings` 想拿 MarkdownViewer 暴露的 headings 列表，TOC 始终不渲染（aside 数量为 0），但 devtools 里 h2 id 都正确生成了。

### 错误表现

- `console.log(markdownRef.value?.headings)` 输出 `undefined`
- 父组件 headings ref 一直是空数组
- `Cannot read properties of null (reading 'emitsOptions')` 异常（Vue 3 在异步 v-if 切换时容易出现）

### 问题原因

- `markdownRef` 是组件实例 proxy，**`markdownRef.value.headings` 才是真正的 ref**，需要 `.value` 再 `.value` 才能拿到数组；单纯写 `markdownRef.value?.headings` 拿到的是 ref 对象本身，不是数组。
- 即使加 `.value`，watch 的 `immediate: true` 在 MarkdownViewer setup 阶段触发时，`headings.value` 已经是空数组（parseHeadings 还没跑完），后续 watch 不会自动重新触发（因为 source 没变）。
- 跨组件传 ref 容易踩坑，**emit 事件流**才是 Vue 3 推荐做法。

### 解决方案

将 `defineExpose({ headings })` 改为：

```ts
// MarkdownViewer.vue
const emit = defineEmits<{
  (e: 'update:headings', value: TocItem[]): void
}>()

watch(
  () => props.source,
  (raw) => {
    const items = parseHeadings(raw ?? '')
    headings.value = items
    emit('update:headings', items)
  },
  { immediate: true },
)
```

父组件：

```vue
<MarkdownViewer
  v-if="article.content"
  :source="article.content"
  @update:headings="onHeadingsUpdate"
/>
```

### 涉及模块

- 博客模块（ArticleDetailView ↔ MarkdownViewer 通信）

### 最终结果

TOC 3 个链接正常渲染；滚动联动高亮正常；点击跳转正常。

### 经验总结

- **跨组件传派生数据流用 emit，不要用 defineExpose 暴露 ref**：ref 的 `.value` 嵌套 + 异步挂载时机容易踩坑，事件流简单直观。
- **watch + immediate**：在异步 setup 场景下，源为空时 immediate 会用空值触发一次，源就绪后 props 变化必须能被监听到。如果 watch 的源是 props，更稳的做法是 watch effect 内部明确 `parseHeadings(props.source)` 而不是依赖外部变量。

---

## SQLite 字段类型映射与 Spring Boot 配置不一致

### 问题描述

最初数据库选型 MySQL，Task-A003 切换到 SQLite 后，pom.xml + application.yml + MybatisPlusConfig 都改了，但 init.sql 里的字段类型仍按 MySQL 习惯（`BIGINT`、`DATETIME`、`ON UPDATE CURRENT_TIMESTAMP`）写，导致 SQLite 启动时报"near \"BIGINT\": syntax error"。

### 错误表现

- 后端启动失败：`org.sqlite.SQLiteException: near "BIGINT": syntax error`
- 表未创建，`GET /api/articles` 返 500

### 问题原因

SQLite 方言字段类型只有 `INTEGER / TEXT / REAL / BLOB` 四种，不支持 `BIGINT`、不支持原生 JSON、不支持 `ON UPDATE CURRENT_TIMESTAMP`（时间字段更新由应用层维护）。

### 解决方案

重写 [init.sql](file:///d:/项目/AI-Tech-Community/backend/src/main/resources/db/init.sql) 为 SQLite 方言：

| MySQL 写法 | SQLite 改写 |
| --- | --- |
| `BIGINT PRIMARY KEY AUTO_INCREMENT` | `INTEGER PRIMARY KEY AUTOINCREMENT` |
| `DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | `TEXT DEFAULT (datetime('now','localtime'))`，`update_time` 由 MyBatis Plus `@TableField(fill = FieldFill.INSERT_UPDATE)` 在应用层维护 |
| `JSON NOT NULL` | `TEXT NOT NULL DEFAULT '{}'` / `'[]'`，Service 层 `objectMapper.readValue()` |
| `COMMENT 'xxx'` | 不支持，写 SQL 注释 |
| `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4` | 整段删除 |

`application.yml`：

```yaml
spring:
  datasource:
    driver-class-name: org.sqlite.JDBC
    url: jdbc:sqlite:${user.dir}/../.data/sqlite/tech_community.db?foreign_keys=on&journal_mode=WAL
  sql:
    init:
      mode: always
      schema-locations: classpath:/db/init.sql
mybatis-plus:
  global-config:
    db-config:
      id-type: auto
```

`MybatisPlusConfig` 分页方言改 `DbType.SQLITE`。

### 涉及模块

- 后端基础设施（数据源 + ORM + 初始化脚本）

### 最终结果

后端启动期自动建表 + 灌种子，`GET /api/articles` 返 200 + 3 条种子文章。

### 经验总结

- **方言差异要在 init.sql 里就消灭**：跨方言迁移时不要"先跑通再说"，否则数据层坏味道会一路传染到 Service 层（JSON 字段序列化、`ON UPDATE` 自动维护等）。
- **`spring.sql.init.mode=always`**：开发期方便调试（每次启动幂等重建 + 重灌种子），生产期改 `embedded` 或关闭。
- **JSON 字段统一约定**：存 JSON 时 Service 层一定要做 `readValue`/`writeValueAsString`，VO 层暴露 `List<String>` / `Map<String,String>` 给前端，避免把 SQLite TEXT 字段直接吐给 axios。

---

## 登录接口路径重复 api 前缀导致 404

### 问题描述

Task-B008 管理端登录页面提交表单后白屏崩溃，控制台报 `Cannot read properties of null (reading 'token')`，完全无法登录。

### 错误表现

- 浏览器控制台：`Uncaught (in promise) TypeError: Cannot read properties of null (reading 'token')`
- 页面无任何错误提示，直接白屏
- 后端日志出现：`NoResourceFoundException: No static resource api/api/auth/login.`
- 该问题从 Task-B008 交付时一直存在，直到 Task-C012 手测才暴露

### 问题原因

**两层叠加**：

1. **路径重复**：axios 实例的 `baseURL` 已配置为 `/api`（见 `utils/request.ts`），但 `api/auth.ts` 里请求路径又写了 `/api/auth/login`，最终实际请求地址变成 `/api/api/auth/login` → 404。

   ```ts
   // utils/request.ts
   baseURL: import.meta.env.VITE_API_BASE_URL || '/api'

   // api/auth.ts —— 错误
   request.post('/api/auth/login', payload)   // → /api/api/auth/login
   ```

   项目其余 api 文件（`profile.ts` / `project.ts` / `article.ts` / 新增的 `admin.ts`）都遵循"路径不带 `/api` 前缀"的约定，**只有 `auth.ts` 漏改**。

2. **404 被兜底异常处理器吞掉**：后端 `GlobalExceptionHandler` 的兜底 `handleException` 把 `NoResourceFoundException` 也接住了，返回 `Result.fail(500, "服务器内部错误: ...")`，但 **HTTP 状态码仍是 200**。axios 只根据 HTTP 状态码决定 reject / resolve，于是 404 被当成"成功"返回，`res.data` 为 `null`。

3. **前端无防御**：`AdminLoginView.vue` 里直接 `adminStore.setSession({ token: res.data.token, ... })`，`res.data` 为 null 就必然抛 NPE。

### 解决方案

**1. 修正路径**（`frontend/src/api/auth.ts`）：

```ts
// 错误
request.post('/api/auth/login', payload)
// 正确
request.post('/auth/login', payload)
```

同时修正 `logout()`：`'/api/auth/logout'` → `'/auth/logout'`。

**2. 加业务码防御**，不让失败响应流到调用方：

```ts
export async function login(payload: LoginPayload) {
  const res = await request.post<ApiResult<LoginResult>, ApiResult<LoginResult>>(
    '/auth/login',
    payload,
  )
  // 后端统一用 HTTP 200 + 业务码返回失败（如 40001 用户名或密码错误），
  // 这里转成 reject，避免调用方直接读到 null。
  if (res?.code !== 200 || !res?.data?.token) {
    throw new Error(res?.message || '登录失败')
  }
  return res
}
```

**3. 全量排查同类路径**：`Grep` 所有 `request.get/post/put/delete` 调用，确认只有 `auth.ts` 一处遗漏，其余 16 处均正确。

### 涉及模块

- 管理端认证模块（前端 API 层 + 登录页）
- 后端全局异常处理（兜底 handler 吞掉 404）

### 最终结果

`npm run build` 通过（200 modules）；经 Vite proxy `POST /api/auth/login` 返回 200 + token + admin 信息；登录页正常跳转 dashboard；错误密码显示后端返回的「用户名或密码错误」文案。

### 经验总结

- **baseURL 与请求路径的边界要统一约定**：项目内所有 api 文件的路径一律**不带** `/api` 前缀，由 `baseURL` 统一承担。新建 api 文件时照抄现有文件的写法，不要凭直觉写全路径。
- **`/api` 前缀重复是本项目已发生两次的坑**（本次 + 上次 `baseURL` 调整），建议在 code review 时把「路径是否与 baseURL 重复」列为固定检查项。
- **404 必须走真正的错误状态码**：后端 `GlobalExceptionHandler` 兜底 handler 不应吞掉 `NoResourceFoundException` 这类"路由不存在"错误，否则前端完全无法感知失败。已记录为待改进项（当前用前端防御兜住，未改全局策略以免牵连前台所有页面）。
- **前端对 `res.data` 的访问必须有前置判空**：后端 `Result.fail()` 的 `data` 恒为 null，任何一处 `res.data.xxx` 都是潜在 NPE。

---

## 后端业务码约定与 axios reject 机制冲突

### 问题描述

后端统一用「HTTP 200 + 业务码（`code` 字段）」表达成功与失败（`Result<T>` 结构），但前端 axios 拦截器只按 HTTP 状态码判断成功 / 失败。这导致所有业务失败（404 资源不存在、400 slug 重复、401 未登录、500 异常）在前端都表现为"请求成功"，调用方拿到 `data: null` 后要么读到 null 属性崩溃，要么把 null 当正常数据渲染。

### 错误表现

- 本次登录崩溃：`Cannot read properties of null (reading 'token')`（根因见上一条）
- Task-C012 编辑器里，若保存时后端返回 `400 slug 已存在`，前端会静默"成功"，`res.data` 为 null，用户看不到任何提示，但数据没保存
- `DELETE` 失败时同理，页面以为删掉了，刷新后数据还在

### 问题原因

**两套语义没对齐**：

| 层 | 失败判定依据 | 实现 |
| --- | --- | --- |
| 后端 | HTTP 状态码 **恒为 200**，靠 body 里的 `code` 区分 | `GlobalExceptionHandler` 全部 handler 都返回 `Result.fail(...)`，未设 `ResponseEntity` 状态码 |
| 前端 | 只看 HTTP 状态码，2xx 一律 resolve | `utils/request.ts` 的 response 拦截器直接 `return response.data` |

前端拦截器里虽然额外处理了 `body?.code === 401`（用于跳登录），但**只针对 401 一种业务码**，其他业务码（400 / 404 / 500）全部被当作成功。

### 解决方案

**本次采取局部防御**（不动全局策略，避免牵连前台所有页面）：

在 `frontend/src/api/admin.ts` 中引入统一的解包函数，所有管理端请求都经过它：

```ts
/**
 * 后端统一用 HTTP 200 + 业务码返回失败（如 404 项目不存在、400 slug 已存在），
 * 这里统一转成 reject，避免调用方拿到 null 后崩掉。
 */
async function unwrap<T>(p: Promise<ApiResult<T>>): Promise<ApiResult<T>> {
  const res = await p
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}

export const createAdminArticle = (payload: ArticleSavePayload) =>
  unwrap(request.post<unknown, ApiResult<{ id: number }>>('/admin/articles', payload))
```

`api/auth.ts` 的 `login()` 同理内联了同样的判断。

调用方（编辑器页面）的 `try/catch` 原本就写好了，只是之前 catch 永远收不到异常，现在能正常显示后端返回的中文错误信息。

**遗留待改进**（未做，影响面较大，需要单独排期）：
- 后端 `GlobalExceptionHandler` 改为用 `ResponseEntity` 设置真实 HTTP 状态码（如 400 → HTTP 400），让 axios 原生 reject 机制生效
- 或前端在 `utils/request.ts` 拦截器里统一判断 `code !== 200` 并 reject，一次性解决所有 api 文件

### 涉及模块

- 后端全局异常处理（`common/GlobalExceptionHandler.java`）
- 前端 axios 封装（`utils/request.ts`）
- 前端所有 api 层文件

### 最终结果

管理端（auth + admin）全部接口的业务失败能正确 reject，编辑器能显示「slug 已存在」「项目不存在」等中文错误提示。前台三个 api 文件（profile / project / article）当前没有会读到 null 的失败分支，暂不受影响。

### 经验总结

- **HTTP 状态码与业务码要二选一作为主判据**，不能指望前端同时正确处理两套。后端既然已经定义了完整的 `code` 体系（`40001` / `40101` / `40401` 等，见 API_DOCUMENT.md § 八），前端就应该统一以 `code` 为准。
- **新增 api 文件时统一走 `unwrap()`**，不要直接裸调 `request.get/post`，否则又会漏掉业务码判断。
- **改全局策略前先评估影响面**：axios 拦截器的行为一变，前台所有页面（首页 / 关于 / 项目 / 博客）的错误处理路径都会改变，需要配合回归测试。本次选择局部防御是权衡后的稳妥做法，但要在代码里留注释说明是临时方案。
- **写接口要特别小心**：读接口拿到 null 顶多渲染空白，写接口拿到 null 会让用户以为"保存成功"却什么都没存，属于静默数据丢失。

---

## 后端重启会清空管理端写入的所有数据

### 问题描述

Task-C009 联调时发现：在管理端新建一篇文章，重启后端，文章不见了（管理端列表回到只有 3 条种子数据）。项目同理。

### 错误表现

- 管理端新建文章 id=10 → 重启后端 → `GET /api/admin/articles` 只剩 3 条种子，id=10 消失
- 静默丢失，**没有任何报错**，用户以为保存成功了
- 该问题自 Task-A003 引入 init.sql 起就一直存在，直到 Task-C009 才被发现

### 问题原因

**两处配置叠加**：

1. `init.sql` 用的是「先删后建」：

   ```sql
   DROP TABLE IF EXISTS profile;
   CREATE TABLE profile ( ... );
   ```

2. `application.yml` 让它**每次启动都跑一遍**：

   ```yaml
   spring:
     sql:
       init:
         mode: always
         schema-locations: classpath:/db/init.sql
   ```

   `mode=always` 的本意是「首次启动自动建表灌种子」，但配合 `DROP TABLE` 就变成了「每次启动都清库重灌」。

   更隐蔽的是 `application.yml` 的路径写的是 `${user.dir}/../.data/sqlite/...`（`user.dir` = 后端工作目录），而 `README` 里写的是 `backend/data/...` —— 文档和实际路径对不上，导致第一反应会去错误的路径找数据库。

### 解决方案

**1. init.sql 全面改幂等写法**（关键改动，禁止再用 DROP）：

| 原来 | 改成 |
| --- | --- |
| `DROP TABLE IF EXISTS xxx;` | 删除（改成 `CREATE TABLE IF NOT EXISTS`） |
| `CREATE TABLE xxx (...)` | `CREATE TABLE IF NOT EXISTS xxx (...)` |
| `CREATE INDEX xxx ON ...` | `CREATE INDEX IF NOT EXISTS xxx ON ...` |
| `INSERT INTO xxx (...)` | `INSERT OR IGNORE INTO xxx (...)` |

`INSERT OR IGNORE` 依赖唯一约束才能真正去重，所以给没有唯一索引的表补了：

- `uk_profile_name ON profile(name)`
- `uk_project_title ON project(title)`
- `uk_article_slug` / `uk_admin_username`（原本就有）

**2. 新增 `config/SchemaMigration.java` 做增量加列**：

因为 `CREATE TABLE IF NOT EXISTS` **不会给已存在的旧表补上新列**，而这个项目不可能要求每个开发者删库重建。新增列的流程变成：

```java
private static final List<String[]> MIGRATIONS = List.of(
        new String[]{"profile", "education", "TEXT NOT NULL DEFAULT '[]'"},
        new String[]{"profile", "experience", "TEXT NOT NULL DEFAULT '[]'"}
);

@Override
public void run(ApplicationArguments args) {
    for (String[] m : MIGRATIONS) {
        if (columnExists(m[0], m[1])) continue;
        jdbcTemplate.execute("ALTER TABLE " + m[0] + " ADD COLUMN " + m[1] + " " + m[2]);
    }
}

private boolean columnExists(String table, String column) {
    // 用 pragma_table_info 表值函数，精确取出列名
    // （直接 PRAGMA table_info(...) 会返回 6 列，SingleColumnRowMapper 报列数不匹配）
    List<String> columns = jdbcTemplate.queryForList(
            "SELECT name FROM pragma_table_info(?)", String.class, table);
    return columns.contains(column);
}
```

> 踩坑：最初写成 `PRAGMA table_info(profile)` + `queryForList(sql, String.class)`，启动直接抛 `IncorrectResultSetColumnCountException: expected 1, actual 6` —— PRAGMA 返回的是完整行（cid / name / type / notnull / dflt_value / pk），必须用 `SELECT name FROM pragma_table_info(?)` 只取一列。

### 涉及模块

- 后端基础设施（init.sql / SchemaMigration / application.yml）
- 管理端 CRUD（文章 / 项目）

### 最终结果

- 实测：新建文章 id=10 + 项目 id=10 → 重启后端 → **两者完整保留**（articles=4 / projects=4），种子数据未被重复灌入
- 新增的 `education` / `experience` 列在旧库上通过 ALTER TABLE 自动补上，无需删库
- `mvn package` + `npm run build` 均通过

### 经验总结

- **`spring.sql.init.mode=always` + `DROP TABLE` 是组合炸弹**：任何「每次启动都执行」的脚本都不能含破坏性 DDL。要么脚本幂等，要么把 mode 改成 `embedded`（仅嵌入式库首次执行）。
- **种子数据用 `INSERT OR IGNORE` 而非 `INSERT`**，配合唯一索引，才能做到「有就跳过、没有才插入」。
- **加了列不能只改建表语句**：`IF NOT EXISTS` 天然不处理加列，必须配一个轻量 migration 组件（本项目用 `ApplicationRunner` + `ALTER TABLE`），否则老库永远拿不到新列。
- **改 schema 时三处要同步**：init.sql 的 CREATE TABLE、`DATABASE_DESIGN.md` 的建表 SQL、`SchemaMigration.MIGRATIONS`。漏任何一处都会导致「新建库能跑、老库报错」。

---

## 管理端创建记录缺必填字段时返回 500

### 问题描述

用 curl / PowerShell 直接调管理端创建接口（不带 category 字段），后端返回 500「服务器内部错误」，而不是应有的 400 参数校验失败。

### 错误表现

```
{"code":500,"message":"服务器内部错误: ### Error updating database.
  Cause: org.sqlite.SQLiteException: [SQLITE_CONSTRAINT_NOTNULL]
  A NOT NULL constraint failed (NOT NULL constraint failed: article.category)","data":null}
```

同类问题：`project.category`、`project.description` 也一样。

### 问题原因

**DB 约束和 DTO 校验对不上**：

```sql
category   TEXT    NOT NULL,   -- DB 要求非空
```

```java
private String category;       // DTO 没加 @NotBlank，直接放行 null
```

`@Valid` 是有的（`AdminArticleController.create` 上有 `@Valid @RequestBody`），但 DTO 字段没加 `@NotBlank`，校验器无从拦。Service 层 `applyDto` 直接 `entity.setCategory(dto.getCategory())` 传 null，MyBatis 生成的 INSERT 不含该列 → SQLite 用列默认值 → 但列是 NOT NULL 且没默认值 → 抛约束异常 → 被全局异常处理器兜住变成 500。

**为什么一直没被发现**：前端编辑器 `AdminArticleEditorView.buildPayload()` 里 `category: form.category || undefined`，而表单 `category` 默认值是 `'Frontend'`，**永远会带上 category**，所以走前端界面永远触发不了。

### 解决方案

**1. 给 DTO 补校验**：

```java
// ArticleSaveDTO
@NotBlank(message = "分类不能为空")
private String category;

// ProjectSaveDTO
@NotBlank(message = "分类不能为空")
private String category;

@NotBlank(message = "项目介绍不能为空")
private String description;
```

**2. Service 层补 null 兜底**（DB 里是 `NOT NULL DEFAULT 0` 的字段）：

```java
entity.setReadingTime(dto.getReadingTime() == null ? 0 : dto.getReadingTime());
```

### 涉及模块

- 管理端文章 / 项目 CRUD（DTO 校验 + Service 层）

### 最终结果

| 请求 | 修复前 | 修复后 |
| --- | --- | --- |
| 文章缺 category | 500 SQL 异常 | `400 {"message":"category: 分类不能为空"}` |
| 文章缺 readingTime / tags | 500 SQL 异常 | `200` 正常创建 |
| 项目缺 category | 500 SQL 异常 | `400 {"message":"category: 分类不能为空"}` |
| 项目缺 description | 500 SQL 异常 | `400 {"message":"description: 项目介绍不能为空"}` |

### 经验总结

- **DB 的 NOT NULL 是最后一道防线，不是第一道**：DTO 层校验必须和 DB 约束一一对应，否则约束异常会从「参数错误」降级成「服务器故障」。
- **前端总是带全字段 → 掩盖了后端契约缺失**：用 curl 直接打接口才能测出这类问题。写完 DTO 后要对照 `init.sql` 逐列核一遍 NOT NULL。
- **500 是"我没料到"的信号**：参数校验类问题应该返回 400 + 可读文案。看到 500 先查是不是某个非空字段没兜底。

---

## `@media print` 写在 scoped 样式里导致打印兜底失效

### 问题描述

简历页的 PDF 导出有 html2pdf.js 和 `window.print()` 两条路。html2pdf.js 在简历页写死了 `@media print` 样式作为兜底，但那段样式当时放在 `<style scoped>` 里，实际完全没生效。

### 错误表现

- 用浏览器「打印 → 另存为 PDF」时，页面把顶部操作条（返回首页 / 导出 PDF 按钮）和页脚也打进去了
- 简历卡片的圆角、阴影、外边距全都在，白底打印出来很脏
- `body { background: #fff }` 没生效，深色背景被一起打印

### 问题原因

Vue SFC 的 `<style scoped>` 会给所有选择器加一个属性限定（`[data-v-xxxxxxx]`）：

```css
/* scoped 编译后实际是 */
body[data-v-xxxxxxx] { background: #fff; }   /* ← 匹配不到任何元素 */
@page[data-v-xxxxxxx] { ... }                /* ← @page 根本不支持属性选择器 */
.resume-sheet[data-v-xxxxxxx] { ... }        /* ← 这个能用 */
```

而 `@page` 这种**页面级伪类**、以及 `body` 这种**组件外部的元素**，加属性限定后全部失效。

### 解决方案

把打印样式拆成**独立的非 scoped `<style>` 块**（Vue 允许一个 SFC 有多个 style 块）：

```vue
<style scoped>
.resume-h3 { ... }
.resume-item { ... }
</style>

<!-- 打印兜底样式：不能用 scoped（body / @page 等全局选择器会被加上属性限定而失效） -->
<style>
@media print {
  @page { size: A4; margin: 14mm 12mm; }
  body { background: #fff; }
  .resume-sheet { box-shadow: none !important; border: none !important; padding: 0 !important; }
  .resume-item, .resume-sheet section { break-inside: avoid; page-break-inside: avoid; }
}
</style>
```

### 涉及模块

- 简历页 PDF 导出（`frontend/src/views/ResumeView.vue`）

### 最终结果

浏览器实测打印规则已正确全局生效：遍历 `document.styleSheets` 找到 `@media print` 块，其中 `body` / `@page` / `.resume-sheet` 规则均以全局选择器形式存在（`scoped: false`）。

### 经验总结

- **`<style scoped>` 只适合组件内部元素**：凡是 `body` / `html` / `@page` / `:root` 这类组件外部的选择器，必须放进非 scoped 的 style 块。
- **Tailwind 的 `print:hidden` 变体可用**：顶部操作条直接加 `print:hidden` 类即可在打印时隐藏，比写一堆自定义打印样式省事。
- **打印样式要单独验证**：不能只看屏幕效果，要用浏览器的打印预览（Ctrl+P）确认版式。

---

## 接口文档写了但后端没实现的接口没有标注

### 问题描述

Task-C009 做简历页时发现：`API_DOCUMENT.md` 里定义了 `PUT /api/admin/profile`（更新个人信息），但后端根本没实现这个接口，前端也没有个人信息编辑页。文档写得煞有介事，接口清单表里也列着，看起来像是能用的。

同样情况的还有 `POST /api/admin/upload/image`（图片上传）和 `POST /api/admin/auth/password`（改密码）。

### 错误表现

- 接手的人（或未来的自己）照着 API 文档调 `PUT /api/admin/profile` → 404
- 简历页做完才发现：**教育背景 / 工作经历只能直接改数据库**，没有任何界面入口
- API 文档第九章「完整接口清单」把未实现的接口和已实现的混在一起，无法区分

### 问题原因

**文档是「设计稿」，代码是「实现」，但两边没有做「已实现 / 未实现」的区分**。

本项目是多文档驱动的开发（PROJECT_DESIGN / FUNCTION_REQUIREMENTS / API_DOCUMENT / DATABASE_DESIGN / CURRENT_STATUS），每份文档都是**按计划写的**，而不是**按实际代码反向校准的**。实现和文档之间缺少一道校验：

- 文档先写好（含全部接口设计）
- 实现时按 P0 / P1 优先级**只做一部分**
- 但文档不会因为「这轮没做」而回退标记

结果就是文档永远比代码多，读者无法分辨哪些是真能调的。

### 解决方案

**1. API_DOCUMENT.md 正文标注状态**：

```markdown
### 1.2 更新个人信息（管理端）· 🚧 未实现

> ⚠️ **本接口目前不存在**（Task-C009 结束时确认）。
> `ProfileService` 只有 `getProfile()`，没有对应的 PUT 接口，也没有 `ProfileSaveDTO`；
> 前端也没有个人信息编辑页。调用 `PUT /api/admin/profile` 会返回 404。
>
> **当前简历内容（含教育背景 / 工作经历）只能直接改数据库**：
> `UPDATE profile SET education = '[...]', experience = '[...]' WHERE id = 1;`
>
> 补齐方案见 FUNCTION_REQUIREMENTS.md 的 Task-C009 遗留项 R1。
```

**2. 第九章接口清单表加 🚧 标记 + 表尾说明**：

```markdown
| Profile | PUT | /api/admin/profile | 管理端 | 🚧 **未实现**（见 § 1.2） |
| Upload  | POST | /api/admin/upload/image | 管理端 | 🚧 未实现，后台编辑器暂用 URL 文本代替 |

> 标注 🚧 的为**设计稿、尚未实现**的接口，调用会返回 404。
> 完整的「已实现 / 未实现」对照以 CURRENT_STATUS.md 为准。
```

**3. FUNCTION_REQUIREMENTS.md 任务块内加「遗留项」表**（区分「做完了」和「做完但有尾巴」）：

```markdown
#### ⚠️ 本任务遗留（暂缓实现 · 不阻塞验收）

| # | 遗留项 | 现状 | 补齐时需要动的地方 |
| --- | --- | --- | --- |
| R1 | 管理端无法编辑个人信息 | ... | ① 后端 ... ② 前端 ... ③ 注意 JSON 序列化 |
| R2 | 简历只展示「首页推荐」项目 | ... | 确认产品预期 ... |
```

**4. 代码里也留 TODO**（防止「文档写了但代码里找不到」）：
- `ProfileService.java` 里注释说明 PUT 接口未实现 + 补齐时的序列化坑
- `ResumeView.vue` 里注释说明 `highlight: 1` 的取数范围和影响

**5. CURRENT_STATUS.md 汇总所有已知遗留**：

```markdown
## 已知遗留（暂缓实现）

| # | 遗留项 | 影响 | 标注位置 |
| --- | --- | --- | --- |
| R1 | 管理端无法编辑个人信息 | ... | FUNCTION_REQUIREMENTS.md / API_DOCUMENT.md § 1.2 / ProfileService.java TODO |
```

### 涉及模块

- 文档体系（API_DOCUMENT / FUNCTION_REQUIREMENTS / CURRENT_STATUS）
- 简历模块（ProfileService / ResumeView）

### 最终结果

- 4 项已知遗留（R1 个人信息编辑 / R2 简历项目范围 / R3 图片上传 / R4 无 git 仓库）在**文档正文、接口清单表、代码 TODO、CURRENT_STATUS 汇总表**四处都能查到
  - ⚠️ 勘误（2026-10-30）：R4「无 git 仓库」与实际不符 —— 仓库已存在且已配置 GitHub 远程（`origin` = `Fuljack/AI-Tech-Community`，分支 `main`）。CURRENT_STATUS.md 中的 R4 已同步修正。
- 读者不会再误以为 `PUT /api/admin/profile` 能用
- Task-C009 明确标记为「功能完成并验收通过」，遗留项单独挂账，不影响验收结论

### 经验总结

- **「这轮没做」和「永远不做」要分开记**：遗留项要写清「现状 + 影响 + 补齐时要动哪里」，否则下一个人还得重新调研一遍。
- **文档必须能反映代码的真实状态**：API 清单表是别人查接口的第一入口，未实现的接口必须显式标注，不能默认「文档写了就是有的」。
- **在代码里留 TODO 比只在文档里写更有效**：改代码的人一定会看到 TODO，不一定会去翻 MD。
- **遗留不等于没做完**：本轮任务的功能验收标准已全部满足，遗留项是「产品决策待定 / 排期靠后」，两者要分开表述，否则会让人以为任务没做完而重做一遍。

---

## 留言提交被限流拦截时前端却提示「提交成功」

### 问题描述

Task-C010 留言板的浏览器实测中发现：连续提交两条留言，第二条被后端限流（429）拒绝，但前端**显示绿色「留言已提交，感谢你的关注！」**，列表里也插入了这条留言。刷新页面后它却凭空消失。

### 错误表现

- 后端实际返回（HTTP 状态码仍是 **200**，错误码只在 body 里）：

  ```json
  {"code":429,"message":"留言太频繁，请 1 分钟后再试","data":null,"ts":1793327963717}
  ```

- 前端表现：绿色成功提示 + 列表顶部插入该留言 + 计数 +1 + textarea 被清空
- 刷新后：计数回落，该留言消失，**数据库无此记录**
- 同样的现象也出现在参数校验错误上（`{"code":400,"message":"nickname: 昵称不能为空"}`）

确定性复现：UI 提交 A（成功，占用限流窗口）→ 立刻 UI 提交 B → UI 显示成功 → 查 DB 无 B。

### 问题原因

**新写的 `api/message.ts` 漏掉了业务码守卫。**

本项目的既有约定是：后端业务错误一律返回 HTTP 200，错误码放在 body 的 `code` 字段。前端 `utils/request.ts` 的响应拦截器只在 **HTTP 层出错**时 reject，业务码从未被检查 —— 所以 `await createMessage()` 会走成功分支。

`api/admin.ts`（Task-C012）和 `api/auth.ts`（Task-B008）都各自写了 `unwrap()` / 内联判断来防御，**新文件没有照做**。

更危险的是写入路径：写接口拿到 null 会执行乐观更新，把失败当成成功，属于**静默数据丢失**（读接口顶多渲染空白）。

### 解决方案

在 `frontend/src/api/message.ts` 补上与 `api/admin.ts` 同款的 `unwrap()` 守卫，`fetchMessages` / `createMessage` 全部经过它：

```ts
async function unwrap<T>(p: Promise<ApiResult<T>>): Promise<ApiResult<T>> {
  const res = await p
  if (res?.code !== 200) {
    throw new Error(res?.message || '请求失败')
  }
  return res
}
```

组件侧不需要改：`catch` 分支把 `error.message` 写进 `errorMsg`（红色样式），而 `form.content` 只在 try 分支里清空 —— 错误时 textarea 内容保留，用户能改后重试。

### 涉及模块

- 前端 API 层（`api/message.ts`）
- 前端 axios 封装（`utils/request.ts`）
- 前端留言板组件（`components/business/MessageBoard.vue`）
- 后端留言模块（`message/service/impl/MessageServiceImpl.java` 的限流逻辑本身是正确的）

### 最终结果

浏览器复测通过：429 → 红色提示「留言太频繁，请 1 分钟后再试」，不插入列表、计数不变、textarea 保留；400 → 红色提示「content: 留言内容不能为空」。F5 刷新后被限流的那条确实不在数据库里，**无假成功、无静默丢数据**。

### 经验总结

- **这是本项目的通用坑，不是留言板独有**：所有后端业务错误都是 HTTP 200 + body 业务码。任何新增 api 文件如果裸调 `request.get/post`，业务错误都会被静默当成成功。
- **写路径必须比读路径更严格**：读接口失败顶多空白，写接口失败会让用户以为「保存成功」却什么都没存。前端所有 `post/put/delete` 调用一律走 `unwrap()`。
- **`unwrap()` 的复制成本比抽象成本低**：项目里已有两份同样的实现（admin.ts / auth.ts），本次再复制第三份。抽成 `utils/api.ts` 公共方法会更干净，但属于跨文件重构，本轮没做 —— **下次新增 api 文件时优先抽到公共处**，避免第 4 份副本。
- **浏览器实测不可省**：这个 bug 在接口直连测试里完全测不出来（PowerShell 直接调接口能看到 429），只有走完整 UI 链路才会暴露「假成功」。

---

## 乐观插入的留言时间比真实时间早 8 小时

### 问题描述

留言提交成功后，列表顶部立即出现的新留言显示时间为 `2026-10-30 02:29`，而数据库里的真实值是 `2026-10-30 10:29`。刷新页面后（数据重新从服务端拉取）又变回正确的 `10:29`。

### 错误表现

| 阶段 | 显示时间 |
| --- | --- |
| 提交成功后（乐观更新，未刷新） | `2026-10-30 02:29` ❌ |
| F5 刷新后（服务端数据） | `2026-10-30 10:29` ✅ |

### 问题原因

前端乐观更新时自己拼时间戳：

```ts
createTime: new Date().toISOString().slice(0, 19).replace('T', ' ')
//                    ^^^^^^^^^^^ UTC，不是本地时间
```

`toISOString()` 返回 **UTC** 时间，而服务端返回的是本地时间（`application.yml` 里 `jackson.time-zone: Asia/Shanghai`，DB 用 `datetime('now','localtime')`）。相差 8 小时。

组件里的 `formatDate` 只做 `slice(0,16)` 截取，不做时区换算，于是 UTC 值被原样显示。

### 解决方案

**让服务端成为时间的唯一权威**，前端不再自己拼：

1. 后端 `MessageService.createMessage` 返回类型从 `Long` 改为 `MessageVO`；insert 后回查一次拿 DB 权威的 `create_time`（Java 侧插入后该字段仍是 null，且 Jackson 配了 `non_null` 会直接省略它）：

   ```java
   messageMapper.insert(entity);
   // create_time 由数据库默认值（datetime('now','localtime')）填充，插入后 Java 侧仍是 null，
   // 回查一次拿服务端权威值，前端乐观更新直接用，避免客户端拼时间导致时区偏差。
   Message saved = messageMapper.selectById(entity.getId());
   return toVO(saved == null ? entity : saved, true);
   ```

2. 前端乐观更新直接用服务端返回值：

   ```ts
   const created = res.data
   if (created?.id) {
     list.value.unshift(created)
     total.value += 1
   } else {
     await load()   // 兜底：服务端没返回实体时重新拉一次列表
   }
   ```

### 涉及模块

- 后端留言模块（`message/service/MessageService.java` / `message/service/impl/MessageServiceImpl.java` / `message/controller/MessageController.java`）
- 前端留言板组件（`components/business/MessageBoard.vue`）

### 最终结果

浏览器复测：提交后立即显示 `2026-10-30 10:54`，F5 刷新后仍为 `10:54`，与系统本地时间（GMT+0800）一致。

### 经验总结

- **前端永远不要自己造时间戳**：客户端时钟可被改、时区可不同、格式可能不一致。让服务端生成并回传，前端只负责显示。
- **乐观更新不等于本地生成数据**：乐观更新的本意是「先渲染、后校正」，不是「先编造、后丢弃」。用服务端返回值渲染才是真乐观。
- **insert 后回查一次很便宜**：主键自增场景下多一次 SELECT 的成本远低于「时间对不上」这种玄学 bug 的排查成本。
- **`toISOString()` 是个陷阱**：它永远输出 UTC。需要本地时间字符串就用 `new Date().toLocaleString('sv-SE')` 之类的写法，或干脆不用 —— 服务端有值就用服务端的。

---

## SQLite JDBC 驱动无法处理含中文的数据库路径

### 问题描述

想清理测试数据时，用 `sqlite-jdbc` 驱动以绝对路径连库报：

```
java.sql.SQLException: path to 'D:/项目/AI-Tech-Community/.data/sqlite/tech_community.db': 'D:\项目' does not exist
```

### 错误表现

路径明明存在（`Test-Path` 返回 True），驱动却报「不存在」。`ShortPath` 取到的也是原路径（该卷未启用 8.3 短名）。

### 问题原因

`sqlite-jdbc` 3.45.x 在解析 JDBC URL 里的文件路径时，按平台默认编码处理，在 Windows 中文路径（GBK 字符）下解析失败，把 `D:/项目` 截断成了 `D:`。这是驱动对非 ASCII 路径的已知限制。

注意：应用本身**不受影响** —— Spring Boot 用的是 `${user.dir}/../.data/sqlite/tech_community.db` 相对路径，且 `application.yml` 注释里已说明「绝对路径，避免与启动时的 cwd 不一致」。

### 解决方案

临时脚本改用**相对路径 + 把工作目录切到数据库所在目录**：

```java
String url = "jdbc:sqlite:tech_community.db";
```

```powershell
cd D:\项目\AI-Tech-Community\.data\sqlite
java -cp "$sqlite;$slf4j" ...\CleanupMessages.java
```

### 涉及模块

- 仅测试辅助脚本，不涉及业务代码

### 最终结果

13 条测试留言全部删除，留言表归零，前台与管理端列表均为 0 条。

### 经验总结

- **清理测试数据优先走应用层接口**：本项目有 `PUT /api/admin/messages/{id}/status` 可隐藏、也有管理端 CRUD，直接用 HTTP 接口更安全（不会误删生产数据），也不会踩驱动 / 编码问题。
- **绕不开时用相对路径**：Windows 中文路径下 JDBC 驱动有坑，`cd` 到目标目录 + 相对文件名是最省事的绕法。
- **本机没有 sqlite3 CLI 时**：可以用 `mvn dependency:build-classpath` 导出 classpath 拿到驱动 jar，再 `java -cp <jar> Xxx.java`（Java 11+ 单文件源码直接运行）。

---

## 趋势柱状图柱子渲染高度为 0px

### 问题描述

Task-C011 访问统计的管理端 Dashboard 加了「近 7 日 PV 趋势」柱状图。接口数据正常（7 根柱子的数值和 inline style 里的百分比都对：10-24~10-29 为 `2%`，10-30 为 `100%`），但浏览器实测所有柱子的 `getBoundingClientRect().height` 全是 **0px**，图表区域一片空白，只能看到数值和日期标签。

### 根因

柱子的高度用的是**百分比**，但百分比需要一个**有确定高度**的父容器才能解析：

```html
<!-- 修复前 -->
<div class="flex h-36 items-end gap-2">
  <div class="flex flex-1 flex-col items-center gap-1.5">
    <span>66</span>
    <div style="height: 100%" />   <!-- ← 百分比基准是父容器 -->
    <span>10-30</span>
  </div>
</div>
```

外层 `h-36`（144px）是**固定高度**，但柱子的直接父容器是 `flex flex-col` —— 它的**高度由内容撑开**（数值 + 柱体 + 日期 ≈ 43px），不是 144px。于是 `height: 100%` 相对 43px 计算 = 43px，浏览器取整后本该是 43px……但这个父容器本身又处在 `items-end` 的 flex 上下文里，被压缩到只剩内容高度，**百分比高度在「内容高度 + 百分比」互相依赖**时无法解析，回退为 `auto` → 高度 0。

关键点是：**`height: %` 与 flex 父容器的 `align-items: stretch` 叠加时会出现循环依赖**，柱子最终高度为 0。

### 解决方案

把「柱体」和「轨道」拆成两层：**轨道给固定高度，柱子用百分比填轨道**。

```html
<!-- 修复后 -->
<div class="flex gap-2">
  <div class="flex flex-1 flex-col items-center gap-1.5">
    <span>66</span>
    <div class="flex h-24 w-full items-end">      <!-- 轨道：确定高度 96px -->
      <div style="height: 100%" />                <!-- 柱子：相对轨道解析 -->
    </div>
    <span>10-30</span>
  </div>
</div>
```

外层去掉 `h-36` 和 `items-end`，改由轨道自己撑高度（`h-24` = 96px）。百分比基准从「内容高度」变成「确定的 96px」，循环依赖消失。

### 涉及模块

- `frontend/src/views/admin/AdminDashboardView.vue`（访问统计趋势图）

### 最终结果

浏览器复测：今日柱 `getBoundingClientRect().height = 96px`（满格），其余 6 根 `1.91px`（≈2% 最小可见细条），基线对齐（top 坐标一致），柱体数量为 0 的情况消失。页面访问分布的进度条宽度也全部非零。

### 经验总结

- **百分比高度必须配确定高度的父容器**：`height: %` 的基准是父元素的**内容盒高度**，父元素若是 `flex` + 内容撑开，就会形成「百分比 ↔ 内容高度」的循环依赖，浏览器解析失败回退 0。
- **画柱状图的标准解法是「轨道 + 填充」两层结构**：外层轨道给固定像素高度（`h-24`），内层柱子用 `%` 填充轨道。这样既保留了按数值比例缩放的能力，又让百分比有了确定基准。
- **别只看数据对不对**：接口返回的数值、inline style 的百分比都正确，但渲染结果为 0 —— 这类问题只有用 `getBoundingClientRect()` 实测才能发现。单元测试和类型检查都测不出来。

---

## 前台页面没有全局导航，进入后回不了首页

> **后续演进（Task-D019 反转了本方案，先读这段再看下文）**：本文记录的修复是「加一层全站顶栏 `SiteNav`」——它解决了「回不了首页」，但同时把首页的单页叙事肢解成了多页结构（顶栏 5 个平级入口与首页 6 段 Section 重复表达同一套信息）。Task-D019 的处理是**换一种兜底方式**：删掉顶栏，`/about` 并入首页 Section 01（`#about`），仅保留左上角「← 首页」+ 右上角主题切换两枚 `fixed` 浮动入口。**「必须有回首页入口」这条结论仍然成立，但实现形态不是顶栏**；新增前台页面仍只需挂进 `SiteLayout` children，不要自行写导航。

### 问题描述

Task-C013 搜索功能验收时发现：进入 `/search` 页面后**没有办法回到首页**。进一步排查发现这不是搜索页的个别问题 —— `/about`、`/projects`、`/blog`、`/resume` 等**所有非首页的前台页面都没有回首页的入口**，用户只能靠浏览器后退键或手改 URL 回家。

### 错误表现

- `/search?q=Vue` 页面上没有任何「首页」链接，只有搜索框和结果卡片
- `/projects` 和 `/blog` 列表页同样没有回首页入口（只有分类筛选 chips）
- 各详情页有局部返回链接（`/projects/1` 有「← 返回项目列表」，`/blog/:slug` 有「← 返回文章列表」），但**这些链接只能回列表页，列表页本身是死胡同**
- `App.vue` 里只有一个裸 `<RouterView />`，项目里**不存在任何全局导航组件**

影响范围：全部 8 个前台路由的信息架构 —— 用户从首页进入二级页面后，站点变成「只能进不能出」。

### 问题原因

**根因是页面架构与设计稿的假设不一致，不是某个页面漏写链接。**

`UI_DESIGN.md` 定义的页面结构是「**单页纵向滚动** + Section 交替」，即默认整个站点就是首页一个长页面（Hero → 技术能力 → 亮点项目 → 最新文章 → 留言板 → 联系），顶部靠 `#projects` / `#articles` 这类**锚点**跳转。

这个假设在只有首页时完全成立。但项目后来陆续加了 `/about`、`/projects`、`/blog`、`/resume`、`/search` 等独立路由页面 —— **每加一个页面，就多一处「进得去出不来」的死角**，因为没有任何一个共享的导航层负责兜底。

具体表现：

1. `App.vue` 只渲染 `<RouterView />`，没有 layout 壳层 → 没有放全局导航的位置
2. 每个视图各自独立渲染完整的 `<main>`，连页脚都是各写一份（`HomeView` / `AboutView` / `ResumeView` 各有一份 footer）
3. 路由表是**扁平的顶层路由**，没有嵌套结构 → 即使想加 layout 也无处挂载

深层原因：**每次新增页面只考虑了「这个页面怎么进」，没考虑「从别的页面怎么进、进来之后怎么出去」**。

### 解决方案

引入「布局壳层 + 全局导航」两层结构，把导航从「每个页面的责任」变成「框架的默认能力」。

**1. 新增 `components/layout/SiteNav.vue`（全局导航栏）**

- 左侧 Logo（`A` 渐变方块 + 姓名）**始终是回首页的入口**，带 `aria-label="回到首页"`
- 右侧桌面端导航：首页 / 关于 / 项目 / 博客 / 简历 + 搜索按钮
- 当前路由高亮：`isActive()` 判断 + `aria-current="page"` + `bg-emerald-50 text-emerald-700`
- 移动端（`< md`）折叠为汉堡按钮 + 抽屉，`watch(() => route.fullPath)` 自动收起
- `sticky top-0 z-50` 吸顶 + `backdrop-blur` 毛玻璃

**2. 新增 `components/layout/SiteLayout.vue`（前台布局壳）**

```
SiteLayout
├── SiteNav        ← 顶部导航
├── <RouterView /> ← 子路由出口
└── footer         ← 统一页脚
```

管理端路由通过 `showSiteChrome = !route.path.startsWith('/admin')` 判断跳过，不干扰 `AdminLayout`。

**3. 路由改为嵌套结构**

`router/index.ts` 里把 `/` 作为父路由、`component` 指向 `SiteLayout.vue`，所有前台页面挂到它的 `children` 下。**404 页也移进 children** —— 出错时同样能导航回首页。

**4. 收敛重复代码**

- `HomeView` / `AboutView` / `ResumeView` 各自删掉 footer，统一由 `SiteLayout` 提供
- 新增 `stores/site.ts`（`useSiteStore`）缓存站点名，避免每个页面各拉一次 `/api/profile`

**5. 打印兼容**

简历页有 PDF 导出，`SiteNav` 与页脚都加 `print:hidden`，实测 `@media print` 中 `.print\:hidden { display: none; }` 生效，导出的 PDF 不含导航栏。

**6. 顺手修正配色不一致**

`NotFoundView.vue` 原来用 `primary-500`（蓝色系），与站点 emerald 主色不符，改为 `emerald-500`。`tailwind.config.js` 里定义的 `primary` 色板全站未被使用，属于历史遗留。

### 涉及模块

- `frontend/src/router/index.ts`（改为嵌套路由）
- `frontend/src/components/layout/SiteNav.vue`（新增）
- `frontend/src/components/layout/SiteLayout.vue`（新增）
- `frontend/src/stores/site.ts`（新增）
- `frontend/src/views/HomeView.vue` / `AboutView.vue` / `ResumeView.vue`（删除重复 footer）
- `frontend/src/views/NotFoundView.vue`（配色修正）

### 最终结果

浏览器实测 9 个前台路由全部正常：`/` `/about` `/projects` `/projects/1` `/blog` `/blog/:slug` `/resume` `/search?q=Vue` `/no-such-page`

- 均有导航栏 + logo 回首页入口 + 正确高亮项
- 无横向滚动条（`scrollWidth === clientWidth`）
- 点 logo 从 `/search` 跳回 `/`，首页完整渲染（Hero + 6 Section + h1「袁正宇」）
- 404 页带导航；管理端 `/admin/dashboard` **不出现**前台导航，侧边栏 4 个菜单项完整
- 移动端抽屉逻辑验证通过（展开 6 入口 / `aria-expanded` 切换 / 跳转后自动收起）

### 经验总结

- **多页面站点的导航必须放在框架层，不能放在页面层**：从「每个页面各写一个返回链接」改为「布局壳层统一提供」，才能根治「进得去出不来」。逐页补链接是打补丁 —— 这次补了 5 个页面，下次加第 6 个还会忘。
- **新增路由时先想清楚三件事**：从哪进（入口）、到哪去（出口）、当前在哪（高亮）。本次问题的本质是只答了第一问。
- **布局壳层的引入要一次做全**：路由嵌套、页脚收敛、站点信息缓存、404 归属、移动端适配、打印样式 —— 缺一项就会留下新的死角（比如漏了 404 页面，出错时仍是死胡同）。
- **设计稿的「单页」假设会传染**：UI_DESIGN.md 定义的「单页纵向滚动」没约束「多页面时必须有全局导航」，导致后续每加一个页面都在裸奔。**架构约定要写进文档，否则后来的页面作者看不到**。
- **`<slot />` 和 `<RouterView />` 不能互换**：见下一条记录。

---

## 嵌套路由布局用 `<slot />` 导致子页面全部空白

### 问题描述

实现 `SiteLayout` 时，最初把子路由的渲染出口写成了 `<slot />`。结果：导航栏正常显示，但**页面主体区域完全空白** —— 所有前台页面的内容都不渲染。

### 错误表现

- DOM 里 `#app` 只有 2720 字符，内容是 `<header>...</header>` + 一个空的 `<div class="flex-1">`
- `document.querySelectorAll('main section').length === 0`
- `document.querySelector('h1')` 返回 `null`（首页应该有 h1「袁正宇」）
- 控制台**无任何报错** —— 这是最难排查的一点，Vue 不会警告「你用错了组件」，只是静默不渲染
- `App.vue` 的 `<RouterView />` 正常（导航栏渲染出来了），只有嵌套层级断掉

### 问题原因

**`<slot />` 和 `<RouterView />` 是两套完全不同的机制：**

| | `<slot />` | `<RouterView />` |
|---|---|---|
| 用途 | 父组件向子组件**传内容** | 渲染**当前路由匹配的组件** |
| 内容来源 | 父组件使用子组件时传入的模板内容 | 路由表里 `component` 字段指向的组件 |
| 嵌套路由 | ❌ 不参与 | ✅ 唯一的渲染出口 |

嵌套路由的渲染链路是：`App.vue` 的 `<RouterView />` → 渲染 `SiteLayout.vue` → `SiteLayout` 内部的 `<RouterView />` → 渲染 `children` 里匹配到的 `HomeView.vue`。

我用 `<slot />` 替换了链路上的最后一环，`SiteLayout` 就变成了一个「只接收外部传参」的普通组件 —— 而 `App.vue` 用 `<RouterView />` 使用它时**没有传任何 slot 内容**，于是渲染出空 div。没有报错，因为语法完全合法，只是语义不对。

### 解决方案

把 `SiteLayout.vue` 里的 `<slot />` 换成 `<RouterView />`，并显式 import：

```ts
import { useRoute, RouterView } from 'vue-router'
```

```html
<div class="flex-1">
  <RouterView />
</div>
```

### 涉及模块

- `frontend/src/components/layout/SiteLayout.vue`

### 最终结果

修复后 9 个前台路由全部正常渲染内容（首页 h1「袁正宇」+ 6 个 Section，各详情页标题正确），`npm run build`（含 `vue-tsc` 类型检查）通过。

### 经验总结

- **`<slot />` 不会报错，只是静默不渲染**：这类「页面全白但控制台干净」的问题，先怀疑渲染出口用错，而不是先去翻业务逻辑。
- **布局组件的判断标准**：如果它是用 `<RouterView />` 在路由表里 `component` 字段挂载的（嵌套路由），那它内部**必须**用 `<RouterView />`；只有被当作普通组件 `<MyLayout>...</MyLayout>` 使用时，才用 `<slot />`。
- **Vue Router 官方推荐的两种布局写法**：① 嵌套路由 + 父路由 `component` 指向布局（布局内用 `<RouterView />`）；② 每个路由各自 import 布局组件包一层（`<RouterView />` 不出现在布局里）。**两种写法混用是最容易出错的**。本项目采用①，好处是新增前台页面只需往 `children` 里加一条即自动获得导航与页脚。
- **静默失败比报错更危险**：报错至少会提示方向。这次没有任何报错，只能靠「检查渲染链路每一环的输出」来定位 —— 遇到「组件存在但内容为空」，先确认渲染出口组件名，再看数据。

---

## Hero 动画使用 @vueuse/motion v3 API 适配踩坑

### 问题描述

首页 Hero 动画实现滚动视差效果时，直接照搬 @vueuse/motion v2 时代的写法调用 `useSpring()` / `useReducedMotion()`，结果在 `vue-tsc` 类型检查阶段连环报错，动画无法编译通过。

### 错误表现

- `useReducedMotion()`（0 参调用）报 `Expected 1-2 arguments`（TS2554）
- `useSpring(yRef, opts)` 报类型不匹配：期望的是 `Partial<PermissiveMotionProperties>` 对象（如 `{ y: 0 }`），而不是单个数值 Ref（TS2345 / TS2551）
- `useScroll()` 在 v14 里调用不传参数报 `Expected 1 arguments, but got 0`（TS2554）
- 即使强行通过类型检查，`useSpring` 的返回值是 `SpringControls` 对象，**没有 `.value` 属性**（只有 `.values`），与 v2 的 ref 语义完全不同

### 问题原因

版本升级导致 API 签名变化，与直觉不符：

1. `@vueuse/motion@3.0.3` 的 `useSpring` 接受 **MotionProperties 对象**（`{ y: 0 }`）而非单个数值 Ref，且返回的是 **controls 风格对象**（无 `.value`、仅有 `.values`），本质是 v3 全面转向「controls API」。
2. `@vueuse/core` v14 中 `useReducedMotion` 的签名改为需要 1-2 个参数（接收 fallback 值），不再是 v2 的 0 参调用。
3. `useScroll` 在 v14 中同样要求显式传参（至少传入元素 / 窗口引用），不再有无参默认用法。

### 解决方案

放弃对这三个易出错包装函数的依赖，回归更底层、更稳定的 API：

- 滚动视差改用 `@vueuse/core` 的 `useWindowScroll()`（无参，返回 `{ x, y }` 的 Ref），视差位移直接基于 `y.value` 计算。
- reduced-motion 偏好判断改用原生 `window.matchMedia('(prefers-reduced-motion: reduce)').matches`，不再依赖 `useReducedMotion()`。
- 检测到 `prefers-reduced-motion: reduce` 时，视差直接返回 `translate3d(0, 0, 0)`，禁用位移动画，尊重用户系统级动画偏好。
- 修改内容：
  - `frontend/src/components/business/Hero.vue`：替换 useSpring / useScroll / useReducedMotion 三处调用
  - `frontend/src/main.ts`：保留 `MotionPlugin` 全局注册（`v-motion` 指令仍可用），不影响上述替换

### 涉及模块

- `frontend/src/components/business/Hero.vue`
- `frontend/src/main.ts`

### 最终结果

`vue-tsc` 类型检查 0 error，`npm run build` 通过（485 modules）；CDP 实测 7 个前台路由回归正常，Hero 进场动画与滚动视差均正常，`prefers-reduced-motion` 降级路径验证通过。

### 经验总结

- **升级 @vueuse 系列前先查 changelog / 类型签名**：`@vueuse/motion` v3 是破坏性升级（controls 风格 API），`@vueuse/core` v14 也改了 `useReducedMotion` / `useScroll` 的签名，不能按 v2 记忆写代码。
- **API 越花哨越容易踩坑，回退底层 API 是稳健方案**：滚动位置用 `useWindowScroll()`、系统偏好用原生 `matchMedia`，两个都不需要参数、语义直观、长期稳定，比包装函数更可靠。
- **`prefers-reduced-motion` 降级是动画的必备分支**：视差 / 位移动画在用户开启「减少动态效果」时应整体禁用，不能只在视觉层做 fade，位移类动画同样要处理。
- **类型检查能提前拦截这类 API 不匹配**：本次三个报错全部来自 `vue-tsc` 阶段，说明保持严格 TS 编译配置能有效防止「运行时才发现动画坏掉」。

---

## SEO 动态 title/description 实现注意事项

### 问题描述

为站点实现 SEO 动态 `title` / `description`：前台与管理端全部路由需要按页面内容输出正确的 `<title>` 与 `<meta name="description">`，且详情页（项目 / 文章）必须在异步数据到达后**覆盖**路由级的通用 title，不能出现「undefined」拼接或 meta 标签重复。

### 错误表现

- 若在详情页初始化时就拼接 `document.title = \`${article.title} - ${site.name}\``，数据未到达时 `article.title` 为 undefined，页面标题出现 `undefined - 袁正宇`
- 路由级通用 description 若直接用 `route.meta.description`，详情页异步数据到达后如果不主动覆盖，搜索引擎看到的是千篇一律的通用描述
- 若每次设置 meta 时直接 `document.querySelector('meta[name="description"]')` 并赋值，在多次进入不同页面时容易重复创建 / 覆盖错乱，需要统一 upsert 逻辑

### 问题原因

SPA 的 SEO 信息天然分为「路由级（静态可枚举）」与「数据级（异步到达）」两层：

1. 路由配置里只能写通用 title / description（首页、列表页、详情页模板级别），详情页的真实内容（项目名、文章标题、摘要）只有发请求之后才知道，存在「先渲染后覆盖」的时间差。
2. `document.title` 直接拼字符串时，数据未就绪字段为 `undefined`，JS 会把它转成字符串 `"undefined"` 拼进标题。
3. `<meta name="description">` 如果只用 `querySelector` 取首个节点改 content，重复导航时可能命中错误节点或残留旧值；需保证「有则更新、无则创建」的幂等 upsert。

### 解决方案

**1. 新建 `frontend/src/utils/seo.ts` 统一出口：**

```ts
export function applyDocumentTitle(pageTitle: string, description?: string) {
  // 站点名取自 useSiteStore；未加载时先 load() 补全；失败兜底「袁正宇」
  // document.title = `${pageTitle} - ${siteName}`
  // upsertMetaDescription：有 <meta name="description"> 则更新 content，没有则创建
}

export function cleanTextForMeta(md: string, maxLen = 160) {
  // 压缩连续空行 / 空白，去掉 Markdown 语法噪声，按 160 字截断
}
```

- `applyDocumentTitle(pageTitle, description?)`：站点名优先从 `useSiteStore` 取（未加载则先 `load()` 再补全，失败兜底「袁正宇」），最终拼接 `xxx - 袁正宇` 写入 `document.title`；description 走 `upsertMetaDescription`（存在即更新、不存在即创建）。
- `cleanTextForMeta(md, maxLen = 160)`：压缩空行、去除 Markdown 标记噪声，截断到 160 字符，防止 description 过长或被换行符破坏。

**2. 路由配置全部补 `meta`：**

- `router/index.ts` 全部前台与管理端路由补 `meta: { title, description }`，并用 `declare module 'vue-router'` 增强 `RouteMeta` 类型（`title?: string; description?: string`），保证类型安全。
- 复用既有 `afterEach` 钩子统一改写：**先**执行 title / description 改写，**再**执行访问统计上报（顺序固定，避免统计延迟阻塞标题更新）。

**3. 详情页数据到达后覆盖通用 title：**

- `ProjectDetailView.vue`：数据到达后用 `project.title + subtitle/description` 覆盖通用 title；接口 404 / 不存在时降级为「项目不存在」+ 对应描述。
- `ArticleDetailView.vue`：数据到达后用 `article.title + summary/aiSummary/content` 覆盖通用 title（`cleanTextForMeta` 处理 content 截断）；不存在时降级为「文章不存在」+ 对应描述。

**4. `index.html` 静态兜底：**

- 保留静态兜底 `<title>袁正宇 · 个人主页</title>`（JS 未执行时的默认值）。
- 新增静态 description 与 `og:title` / `og:description` / `og:type`，保证无 JS 或社交抓取时也有基本信息。

### 涉及模块

- `frontend/src/utils/seo.ts`（新增）
- `frontend/src/router/index.ts`（meta + afterEach + RouteMeta 增强）
- `frontend/src/views/ProjectDetailView.vue` / `frontend/src/views/ArticleDetailView.vue`
- `frontend/index.html`

### 最终结果

`npm run build` 通过（vue-tsc + vite build，0 error）；CDP 逐路由实测 13 条路由（首页 / about / projects / projects/1 / blog / blog/rag-llm-in-practice / resume / search / no-such-page / projects/9999 / blog/nonexist-slug / admin/login / admin/dashboard）title 与 description 全部正确，0 JS 异常、0 控制台 error；SPA 站内点击导航跳转 5 条路由 title/description 同步更新；不存在资源的详情页正确显示「项目不存在 / 文章不存在」。

### 经验总结

- **SEO 信息分两层处理，不能一把梭**：路由级 `meta` 管「静态可枚举」的页面，详情页数据级覆盖管「异步内容」，两层各司其职，且覆盖逻辑要放进数据到达后的回调，而不是初始化时。
- **字符串拼接前先判空**：任何「数据字段 + 站点名」的 title 拼接都要确认字段已就绪，否则 `undefined` 会直接进标题；统一走 `seo.ts` 出口可集中规避。
- **meta description 用 upsert 而不是裸赋值**：「查不到就创建、查到就更新」的幂等写法可以避免重复导航时的标签错乱，多个页面共享一套逻辑。
- **afterEach 里改写顺序要固定**：title 改写与访问统计上报共用同一个钩子时，先改 SEO 信息再上报统计，避免统计失败拖累页面标题。
- **静态兜底不可省**：`index.html` 的静态 title / og 标签是 JS 未执行时的最后防线，也是社交平台抓取的入口，动态逻辑再完善也要保留。
*（内容由AI生成，仅供参考）*

## 本地 Docker 引擎不可用导致容器化部署无法验收

### 问题描述

Task-E018 完成容器化产物（双 Dockerfile / Compose 三服务 / Nginx SSE 反代）后，需要执行 `docker compose up -d --build` 启动 redis + backend + frontend 做全链路验收，但本机所有 docker 命令直接失败，容器镜像无法构建、服务无法拉起。

### 错误表现

- `docker info` 返回非 0，报 `failed to connect to the docker API at npipe:////./pipe/dockerDesktopLinuxEngine; ... The system cannot find the file specified.`
- `docker compose up -d --build` 无法连接引擎，直接退出
- `wsl -l -v` 提示「适用于 Linux 的 Windows 子系统没有已安装的分发版」，「可通过运行 Microsoft Store 安装分发版」
- `wsl --status` 提示「找不到 WSL 2 内核文件。请运行 `wsl --update` 手动更新内核」
- 影响范围：Docker 侧全部验收动作（`compose up`、`compose ps`、`exec frontend nginx -t`、`http://localhost:8082` 全链路）全部阻塞；不影响代码编译与静态配置校验

### 问题原因

Docker Desktop for Windows 的 Linux 容器模式依赖 WSL 2 后端，而本机从未完成 WSL 2 初始化：既没有安装 WSL 2 内核，也没有装任何 Linux 发行版，因此名为 `dockerDesktopLinuxEngine` 的命名管道根本不会被创建。Docker Desktop 窗体可能能启动，但引擎进程无法起来，所有 CLI 调用都会落到「管道不存在」。

### 解决方案

**1. 修复主机环境（根因）：**

```powershell
wsl --update          # 补 WSL 2 内核（或 wsl --install 一次装内核 + Ubuntu）
# 重启主机，再启动 Docker Desktop，等待右下角鲸鱼图标转成 steady 状态
docker info            # 能看到 Server Version 才算引擎就绪
```

**2. 引擎不可用期间的降级验证（已执行，全部通过）：**

- `docker compose config` → exit 0，校验 compose 语法、服务依赖、volume / network 引用无循环
- `mvn clean package -DskipTests` → BUILD SUCCESS（18.0s），产物 jar 79.7 MB，确认镜像内构建链路可行
- 以容器等价参数（`SQLITE_PATH=/app/data/tech_community.db`、`REDIS_HOST`/`REDIS_PORT`、`TZ=Asia/Shanghai`）本地启动后端：空库自动建表并写入种子数据，`GET /api/profile`、`GET /api/articles?page=1&size=2` 均 200
- `init.sql` 幂等性复核：重复执行不重复插入、不报错

**3. 待引擎就绪后补测的验收项：**

```bash
docker compose up -d --build
docker compose ps                      # 期望 redis / backend / frontend 三个 healthy
docker compose exec frontend nginx -t  # 配置语法
# 浏览器访问 http://localhost:8082 全链路（含 /api/ai/chat 流式）
```

### 涉及模块

- `backend/Dockerfile`、`frontend/Dockerfile`
- `docker-compose.yml`（healthcheck、depends_on、volume、network）
- `docs/DEPLOYMENT.md`（部署前置条件需补 WSL 2 / Docker Desktop 就绪说明）
- 主机环境：WSL 2、Docker Desktop

### 最终结果

配置层与构建层验证通过（`compose config` exit 0、jar 构建成功、容器等价参数下接口 200）；容器级启动验收**未完成**，阻塞点为 WSL 2 / Docker 引擎未就绪，需按上述步骤修复主机环境后补测。

### 经验总结

- **容器化任务开工先探活**：动手写 Dockerfile 之前先执行 `docker info`，引擎不可用就先修环境，否则会在最后一步卡死，交付物只能停在「配置正确但未运行」的中间态。
- **区分「静态校验」与「运行验证」**：`docker compose config`、`mvn package`、等价参数本地启动，只能证明配置和构建成立，不能替代「镜像真的能起、健康检查真的能过」，交付时必须如实标注未验证项，不能含糊成「已完成」。
- **Docker 报「管道不存在」优先查 WSL**：`npipe:////./pipe/dockerDesktopLinuxEngine` 找不到，九成是 WSL 2 内核缺或发行版缺，不是 Docker Desktop 装坏了，先 `wsl --update` 而不是重装 Docker。
- **Windows 下 `wsl -l -v` 输出可能被 CLIXML 包装**：PowerShell 里取不到干净文本时改用 `cmd /c "wsl -l -v"`，能直接看到「没有已安装的分发版」这类关键提示。

## 容器化后 SQLite 相对路径失效与数据不持久

### 问题描述

项目原本以单文件 SQLite 落地数据，库路径在 `application.yml` 中写的是相对路径（`../.data/sqlite/tech_community.db`），适合本地开发。容器化后该路径在镜像内既不存在也无写权限，且容器一旦重建，写在容器可写层里的数据会一起消失（管理员改过的 profile、新增文章全部丢失）。

### 错误表现

- 沿用默认相对路径启动容器，SQLite 无法创建/打开数据库文件（父目录不存在或只读），应用启动阶段即失败
- 即便路径能写通，`docker compose down` / `docker compose up --build` 重建后端容器后，库文件随旧容器销毁，数据表现为「重启即清空」
- 影响范围：所有依赖持久化的业务数据（站点 profile、文章、留言、访问统计落库部分）

### 问题原因

1. **相对路径依赖工作目录**：`../.data/sqlite` 是相对「进程启动目录」解析的，本地 IDE 启动时为 `backend/` 的上级，容器内工作目录是 `/app`，`..` 会跳到 `/`，该目录不属于运行用户，不可写。
2. **容器文件系统非持久**：容器可写层随容器生命周期存亡，SQLite 作为「单文件数据库」必须依赖 volume 才能跨容器、跨重建保留数据。
3. **镜像内不应携带数据**：库文件如果被打进镜像，每次重建都会回到镜像里的旧快照，等同数据回滚。

### 解决方案

**1. 库路径外部化：** `application.yml` 中 SQLite 路径改为占位符（`SQLITE_PATH` 环境变量注入），保留本地开发默认值不写死。

**2. Compose 中显式指定容器内路径 + named volume：**

```yaml
backend:
  environment:
    SQLITE_PATH: /app/data/tech_community.db
  volumes:
    - tc-sqlite:/app/data      # 数据持久化，重建容器不丢
volumes:
  tc-sqlite:                   # named volume，由 Docker 管理，可 docker volume inspect
```

**3. 同批处理的外部依赖外部化：** `REDIS_HOST` / `REDIS_PORT` / `REDIS_PASSWORD` 一并改为环境变量（容器内 `redis`、本地 `localhost`），避免镜像里写死主机名；`JWT_SECRET`、`CONFIG_SECRET`、`LLM_API_KEY` 等密钥统一走 `.env`（已在 `.gitignore` 中排除），镜像内不落任何明文 key。

**4. 权限与用户：** 后端镜像使用非 root 用户 `appuser(10001)`，`/app/data` 在构建阶段 chown 给该用户，避免挂卷后写权限不足。

### 涉及模块

- `backend/src/main/resources/application.yml`（SQLITE_PATH / REDIS_* 占位符）
- `docker-compose.yml`（`tc-sqlite` named volume、environment、`.env` 注入）
- `backend/Dockerfile`（非 root 用户、`/app/data` 目录与权限）
- `.env.example`（密钥模板）、`.gitignore`（`.env` / `.env.local` / `.env.*.local`）

### 最终结果

已解决。以容器等价参数启动后端，空库自动建表并写入种子数据，`GET /api/profile` 与 `GET /api/articles?page=1&size=2` 均返回 200；`init.sql` 幂等性复核通过。容器重建后的数据保留依赖 `tc-sqlite` volume，待 Docker 引擎就绪后补齐 `down` + `up` 的实测验证。

### 经验总结

- **凡是「文件型」存储进容器都要先问三件事**：路径是不是绝对路径、父目录是否存在、属主是否是可写用户，三者缺一都会在启动阶段炸。
- **持久化一律用 named volume**：绑定挂载（bind mount）在 Windows 下还有路径映射与权限坑，named volume 跨平台一致，`docker compose down -v` 也能明确表达「连数据一起清」。
- **数据不要进镜像**：镜像只装程序，数据只放 volume；否则重建即回滚。
- **配置项一次外部化到底**：库路径、Redis 地址、密钥同一批做成环境变量，避免容器化后零散地一个个补，漏一个就在运行时才暴露。

## CORS 通配来源叠加允许携带凭据

### 问题描述

上线前安全审查发现 `WebConfig` 同时配置了 `allowedOriginPatterns("*")` 与 `allowCredentials(true)`：服务端对**任意来源**的跨域请求都回显 `Access-Control-Allow-Origin` 并允许带 Cookie / Authorization 头，等于把同源策略在浏览器侧拆掉。当时线上虽然只有前后端分离的本地开发场景需要跨域，但配置一旦随容器一起上生产，就是一个零成本的攻击面。

### 错误表现

- 任意第三方站点脚本可直接向 `/api/**` 发起带凭据的跨域请求并读到响应内容（读接口数据、触发写接口）
- 更隐蔽的影响：日后若接入 Cookie 会话、或把管理端 token 挪到 Cookie，攻击面会从「读数据」升级为「借用登录态」
- 影响范围：全部 `/api/**` 接口，含公开的 AI 对话与需鉴权的 `/api/admin/**`

### 问题原因

1. **`allowedOriginPatterns("*")` 是「模式匹配」，与 `allowedOrigins("*")` 不同 —— 后者在 `allowCredentials=true` 时会被 Spring 直接拒绝（抛异常），前者则放行**。两者组合是 Spring 官方明确警示的高危配置，但编译期、运行期都不报错，配置写完毫无异样。
2. **本地开发需求被直接带进生产配置**：Vite dev server（5173）与容器前端（8082）都需要跨域，为省事用了通配。
3. **项目实际是「同源部署」**：Nginx 反代 `/api`，浏览器根本不触发跨域 —— 通配白拿了一份攻击面，却没换来任何可用性。

### 解决方案

**1. 改为精确来源白名单：**

```java
// 之前的写法（高危）
registry.addMapping("/**")
        .allowedOriginPatterns("*")
        .allowCredentials(true);

// 现在：来源由配置注入，解析后只注册真实存在的白名单
@Value("${app.cors.allowed-origins:}")
private String allowedOrigins;
```

**2. 白名单解析做三层清洗**（`parseOrigins()`）：去首尾空白 → 去尾斜杠 → 只保留 `http://` / `https://` 开头的绝对来源，含 `*` 的条目直接丢弃并打 `WARN`。

**3. 安全缺省：白名单为空时不注册任何 CORS 映射**，即完全不发 `Access-Control-Allow-Origin`。同源部署的线上站点毫无影响，而「忘了配」的结果是「跨域不可用」而不是「跨域全开」——**默认方向反过来了**。

**4. 配置入口外部化：** `application.yml` 加 `app.cors.allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173,http://127.0.0.1:5173,http://localhost:8082,http://127.0.0.1:8082}`，默认值只覆盖本地开发；生产 `.env` 留空即可。

`allowCredentials(true)`、`maxAge(3600)`、方法集 `GET/POST/PUT/DELETE/OPTIONS/PATCH` 保持不变（前端确实需要带 `Authorization` 头）。

### 涉及模块

- `backend/src/main/java/com/fuljack/community/config/WebConfig.java`
- `backend/src/main/resources/application.yml`（`app.cors.allowed-origins`）
- `.env.example`（`CORS_ALLOWED_ORIGINS`）
- `docs/API_DOCUMENT.md`（跨域策略）、`docs/DEPLOYMENT.md`（§10.3）

### 最终结果

已解决并实测：白名单来源回显 `Access-Control-Allow-Origin` + `Access-Control-Allow-Credentials: true`；非白名单来源被拒（403）；白名单置空或误配 `*` 时响应中**完全不出现 CORS 头**；预检 `OPTIONS` 正确返回方法集、`authorization` 请求头与 `Max-Age: 3600`。`mvn -DskipTests package` RC=0。

### 经验总结

- **看到 `allowedOriginPatterns("*")` 就要检查 `allowCredentials`**：两者同时出现等于把跨域凭据交给任何人，且 Spring 不会报错提醒。
- **同源部署不需要 CORS**：先判断浏览器是否真的跨域（是否同 host + 同 port + 同 scheme），再决定要不要开白名单；「为了保险先全开」是本末倒置。
- **安全配置的默认方向要选「不可用」**：白名单缺失时宁可不发头，也不要回落通配 —— 配置错误应该表现为功能失效（容易被发现），而不是安全失效（不易被发现）。
- **通配符要主动清洗而不是信任输入**：用户把 `*` 填进环境变量是很常见的手滑，代码里丢弃 + WARN 比写在文档里更可靠。

## Redis 无密码与缺失 HTTPS 的上线缺口

### 问题描述

容器化产物（Task-E018）落地后，部署链路能跑通，但两项上线硬要求是空白：**Redis 以无密码方式启动**，**全链路只有 HTTP，没有 HTTPS 与 HSTS**。文档里只写了「对外暴露前必须补上」，代码与配置层没有任何拦截或提示。

### 错误表现

- `docker compose up -d` 直接起一个无认证 Redis，只要端口可达（或内网被横向移动）即可读写全部缓存：`ai:chat:ctx:*` 对话上下文、`pv:*` 统计、`message:rate:*` 限流键 —— 删限流键即可绕过留言与 AI 对话的频率限制
- 站点通过 HTTP 提供服务：管理端 JWT 在链路上明文传输，可被同网段嗅探/篡改；无 HSTS 时用户浏览器不会强制升级，降级攻击（sslstrip）可行
- 缺少 `nosniff` / `X-Frame-Options` / `Referrer-Policy` / `Permissions-Policy`：MIME 嗅探、点击劫持、Referer 泄露、摄像头麦克风滥用均无浏览器侧兜底
- 影响范围：生产部署全链路（前端入口 + 中间件），不影响本地开发

### 问题原因

1. **本地开发习惯直接进生产模板**：本地 `localhost:6379` 无密码最省事，compose 照搬；且端口已绑 `127.0.0.1`，容易误以为「不暴露公网就安全」，忽略了容器网络内与内网横向访问。
2. **HTTPS 被当成「有域名再说」的事**：实际上 TLS 终结、301 跳转、HSTS、安全响应头都能先在 Nginx 层写好，证书只需要丢进目录，不该和代码一起等域名。
3. **`.env` 里 `REDIS_PASSWORD` 存在但是空值**：有变量、无约束，看起来「已经支持了」，实际没有任何机制保证它被填。

### 解决方案

**1. Redis 条件认证（一个变量切换，不维护两份 compose）：**

```yaml
command: >
  sh -c 'if [ -n "$$REDIS_PASSWORD" ]; then
           exec redis-server --appendonly yes --requirepass "$$REDIS_PASSWORD";
         else
           exec redis-server --appendonly yes;
         fi'
```

healthcheck 同步判断（`redis-cli --no-auth-warning -a ... ping`），否则设了口令后容器会被误判不健康、连带 `depends_on: service_healthy` 卡住后端启动。`.env.example` 注释改为「生产必须设置，`openssl rand -base64 32` 生成」。

**2. HTTPS 走 compose `profile`，默认行为零变化：**

- 新增 `frontend/nginx-https.conf`：80 端口除 `/healthz`（容器探针必须直出 200，否则探针收到 301 判不健康）外全量 `301 → https://$host$request_uri`；443 端口 `TLSv1.2 TLSv1.3` + 现代 ECDHE 套件 + `shared:SSL:10m` 会话缓存 + `ssl_session_tickets off`；`Strict-Transport-Security: max-age=31536000; includeSubDomains`。
- compose 增加 `profiles: ["https"]` 的 `frontend-https` 服务，复用前端镜像，只读挂载 `./certs` 与 https 配置；默认 `docker compose up -d` 完全不受影响，没有证书也不会把部署搞挂。
- 证书命名约定 `certs/fullchain.pem` + `certs/privkey.pem`，`certs/` 与 `*.pem` 加入 `.gitignore`（**证书永不入库**）。

**3. 安全响应头补齐到 HTTP 版：** `nginx.conf` 补 `X-Content-Type-Options: nosniff`、`X-Frame-Options: SAMEORIGIN`、`Referrer-Policy: strict-origin-when-cross-origin`、`Permissions-Policy: camera=(), microphone=(), geolocation=()`（HTTP 下不发 HSTS，无意义且有误伤风险）。

### 涉及模块

- `docker-compose.yml`（redis command / healthcheck、`frontend-https` 服务与 https profile）
- `frontend/nginx-https.conf`（新建）、`frontend/nginx.conf`
- `application.yml`（`redis.password` 注释）、`.env.example`（`HTTPS_PORT` / `REDIS_PASSWORD` 说明）
- `.gitignore`（`certs/`、`*.pem`）
- `docs/DEPLOYMENT.md`（§10 HTTPS 与安全加固 + 排障表）、`docs/PROJECT_DESIGN.md` §九、`docs/TECH_STACK.md` §3.5.1

### 最终结果

已解决。Redis：口令为空时启动无 `NOAUTH` 告警、读写正常；口令非空（临时 6380 实例带 `--requirepass`）认证通过、告警 0 行。HTTPS：`docker compose config` 默认与 `--profile https` 均 exit 0；引擎恢复后完成容器级实测 —— `tc-frontend-https` healthy、`nginx -t` successful、HTTP 8083 对 `/` 返回 `301 → https://127.0.0.1/`、对 `/healthz` 直出 200、HTTPS 443 `/` 200 且 `Strict-Transport-Security: max-age=31536000; includeSubDomains` 与四项安全头齐全、`/api/profile` 反代 200（1156 B）、TLSv1.2 与 TLSv1.3 握手均成功、`/assets/*` 缓存头 `public, max-age=2592000, immutable`、`/api/ai/chat` SSE 在 HTTPS 侧仍 `chunked` + `X-Accel-Buffering: no` + 5 帧分片 + `[DONE]`。CORS 侧：白名单为空时带 `Origin: https://evil.example.com` 的预检返回 403 且无 `Access-Control-Allow-Origin`，符合「缺配置即功能失效」的设计方向。

### 经验总结

- **「端口只绑回环」不等于「中间件安全」**：容器网络、内网横向、误改端口绑定都能打破这个假设；能开认证就开，成本只是一个环境变量。
- **需要「可选启用」的能力用 compose profile**：把 HTTPS 写成独立服务 + profile，比改默认服务更容易落地 —— 没有证书时部署照旧能跑，评审也敢合。
- **Nginx `add_header` 不继承**：location 内一旦写了任意 `add_header`，server 级的安全头就全部失效。本次在每个带 `add_header` 的 location 里重复声明了安全头，这是必须记住的坑。
- **容器探针路径不要被 301 劫持**：健康检查端点必须在那层「不跳转」的 server 里直出，否则一次上线全量失败。
- **上线检查项要能被执行**：把「Redis 要设密码」「要上 HTTPS」写进文档是无效约束，要么由配置默认值强制（安全缺省），要么由 compose / CI 校验，否则永远停在「待补」。


## 静态资源 Cache-Control 响应头重复

### 问题描述

容器化部署后用 `curl -D -` 检查响应头，发现 `/` 与 `/index.html` 返回 `Cache-Control: no-cache,no-cache, no-store, must-revalidate` —— 同一个头出现两次且值自相矛盾；`/assets/*.js` 返回 `max-age=2592000,public, immutable`，同样是两段拼接。浏览器按「最严格者生效」处理虽然没立刻出故障，但头部语义已经失控，CDN / 中间代理行为不可预测。

### 错误表现

- `GET /` → `Cache-Control: no-cache,no-cache, no-store, must-revalidate`（`no-cache` 与 `no-store` 同时存在）
- `GET /index.html` → 同上
- `GET /assets/admin-*.js` → `Cache-Control: max-age=2592000,public, immutable`（逗号后缺空格，两段值硬拼）
- 功能层面表现为「偶发拿到旧页面」与「协商缓存失效」，难以复现、难以归因

### 问题原因

Nginx 的 `expires` 指令**本身就会生成 `Cache-Control`**：`expires -1;` 生成 `no-cache`，`expires 30d;` 生成 `max-age=2592000`。而 `add_header Cache-Control ...` 是**追加**一个同名头，不是覆盖。两者同时写，响应里就有两个 `Cache-Control`，客户端/代理各自取自己认的那一个。

另外 Nginx 的 `add_header` 继承规则是「子级一旦定义任意 `add_header`，父级全部失效」，所以安全头不得不在每个 location 里重复声明，进一步放大了「随手再加一条 `add_header`」的机会。

### 解决方案

每个 location 只保留**一种**产生 `Cache-Control` 的手段：

- `location = /index.html`：删掉 `expires -1;`，只留 `add_header Cache-Control "no-cache, no-store, must-revalidate";`，并在原位置留注释说明「不要再同时写 expires」。
- `location /assets/`：删掉 `expires 30d;`，把两者合并为单条 `add_header Cache-Control "public, max-age=2592000, immutable";`。
- `frontend/nginx.conf` 与 `frontend/nginx-https.conf` **两处同步修改** —— HTTPS 版是独立文件，改一份漏一份等于没修。

### 涉及模块

- `frontend/nginx.conf`（`location = /index.html`、`location /assets/`）
- `frontend/nginx-https.conf`（同两处）
- 镜像重建：`docker compose build frontend` + 容器 force-recreate 才生效（配置文件是进镜像的，不是挂载的）

### 最终结果

已解决。重建镜像后实测：HTTP 8082 首页 `Cache-Control: no-cache, no-store, must-revalidate`（单次）、`/assets/*` 为 `public, max-age=2592000, immutable`；HTTPS 443 侧同样为单次值。四项安全头（`X-Content-Type-Options` / `X-Frame-Options` / `Referrer-Policy` / `Permissions-Policy`）均仍存在，`/api/*` 反代 200、SPA 回退 200 未受影响。

### 经验总结

- **`expires` 和 `add_header Cache-Control` 是互斥的两种写法**，只用一种。看到响应头里逗号后没空格的拼接值，基本就是两段值被硬连起来了。
- **响应头问题必须用 `curl -D -` 看原始头**，浏览器 DevTools 会把同名头合并显示，反而看不出重复。
- **一份配置多个变体时按清单改**：HTTP / HTTPS 两份 nginx 配置同时存在，任何配置类修复都要问一句「另一份改了吗」。
- 配置进镜像的服务，改完必须 `build` + `force-recreate`，`docker compose restart` 不会重新拉配置。

## HTTPS 实例与默认前端争用宿主端口

### 问题描述

按「HTTPS 走 compose profile」的方案起 `frontend-https` 服务做 HTTPS 回归时，容器反复重启、`curl` 全部返回 000（连不上），日志报 `host not found in upstream "backend:8080"`。一度被误判为容器网络 / DNS 故障，实际根因是**端口绑定失败导致容器起不来**，错误日志把真正原因盖住了。

### 错误表现

- `docker ps` 里 `tc-frontend-https` 一直显示 `Up 1 second (health: starting)` —— 每次查都是「刚起 1 秒」，是典型的重启循环特征
- `docker inspect tc-frontend-https --format '{{range $k,$v := .NetworkSettings.Networks}}...'` 输出**为空**，容器没附着到任何网络
- `docker logs tc-frontend-https`：`[emerg] host not found in upstream "backend:8080" in /etc/nginx/conf.d/default.conf:12`
- `curl http://127.0.0.1:18083/`、`curl -k https://127.0.0.1:18443/` 均返回 000
- 真正的错误只出现在 `docker compose up` 的输出里：`driver failed programming external connectivity on endpoint tc-frontend-https: Bind for 0.0.0.0:8082 failed: port is already allocated`

### 问题原因

两层原因叠加：

1. **`frontend-https` 的 80 端口映射复用了 `WEB_PORT` 变量**（`"${WEB_PORT:-8082}:80"`），而默认 `frontend` 服务已经占了宿主 8082。两个服务不能同时运行，一启动就撞端口。
2. **报错链路误导**：端口绑定失败时，容器的**网络没有建立**，于是容器内 nginx 启动时解析不到 `backend` 这个服务名，抛出 `host not found in upstream`。这条 DNS 错误信息比端口冲突「更像根因」，直接排查方向跑偏。

此外，`docker compose up` 在 PowerShell 下输出会被 CLIXML 进度对象污染（`#< CLIXML ... 正在准备首次使用模块`），真实报错行容易被淹没 —— 必须用 `cmd /c "... > log 2>&1"` 落盘再读。

### 解决方案

给 HTTPS 实例的 HTTP 入口一个**独立变量与独立默认值**，与默认前端解耦：

```yaml
ports:
  - "${HTTPS_PORT:-443}:443"
  # HTTP 入口保留，仅用于 301 跳 https
  # 刻意用独立的 HTTPS_WEB_PORT（默认 8083）而非复用 WEB_PORT：
  # 共用 8082 会直接 "Bind for 0.0.0.0:8082 failed: port is already allocated" 起不来
  - "${HTTPS_WEB_PORT:-8083}:80"
```

`.env.example` 同步补 `HTTPS_WEB_PORT=8083` 及说明。这样 `docker compose --profile https up -d` 时默认前端与 HTTPS 实例可以并存，方便逐路径对照验收。

排查动作同时固化：容器反复重启时，先看 `RestartCount`，再看「网络别名是否为空」，最后回到 `compose up` 的落盘输出找 daemon 报错，而不是只读容器内日志。

### 涉及模块

- `docker-compose.yml`（`frontend-https.ports`）
- `.env.example`（新增 `HTTPS_WEB_PORT`）
- `docs/DEPLOYMENT.md`（HTTPS 端口说明）

### 最终结果

已解决。`docker compose --profile https config` 解析为 `frontend: 8082→80`、`frontend-https: 443→443 / 8083→80`，exit 0。实际并存运行四个容器全部 healthy：

```
tc-frontend-https | Up (healthy) | 0.0.0.0:443->443/tcp, 0.0.0.0:8083->80/tcp
tc-frontend       | Up (healthy) | 0.0.0.0:8082->80/tcp
tc-backend        | Up (healthy) | 127.0.0.1:8080->8080/tcp
tc-redis          | Up (healthy) | 127.0.0.1:6379->6379/tcp
```

8083 对 `/` 返回 `301 → https://127.0.0.1/`、`/healthz` 直出 200；443 侧首页 200 且安全头与 HSTS 齐全；8082 默认部署行为零变化。

### 经验总结

- **「容器反复重启 + 网络为空」优先怀疑端口/卷占用**，而不是 DNS 或网络配置。`host not found in upstream` 常常只是「容器没有网络」的下游症状。
- **可选项服务的端口变量不要与默认服务共用**：复用 `WEB_PORT` 看着省事，实际把两个服务的生命周期绑死，反而失去「并存对照验收」的能力。
- **PowerShell 下跑 `docker compose up` 必须落盘**：`cmd /c "... > log 2>&1"` 再 `Get-Content`，否则 daemon 的真实报错会被 CLIXML 进度对象挤掉。
- 排障顺序建议固定：`RestartCount` → `NetworkSettings.Networks` 是否为空 → `compose up` 落盘输出 → 容器内日志。


---

## 本地 dev 模式下 `/uploads/**` 图片打不开

### 问题描述

图片改为本地磁盘存储后，生产环境由 Nginx `location /uploads/` 直出，本地用 `npm run dev`（Vite，5173）调试时，页面里数据库存的 `/uploads/2026/11/xxx.png` 全部裂图。

### 错误表现

- 浏览器里图片请求返回 404，Network 面板显示 `http://localhost:5173/uploads/2026/11/xxx.png` 404
- 后端容器本身正常（直接 `curl http://localhost:8080/uploads/...` 是 200）

### 问题原因

1. **Vite dev server 没有 `/uploads` 代理**：`vite.config.ts` 只代理了 `/api`，`/uploads` 请求落到 Vite 的静态文件中间件，找不到文件直接 404。
2. 前端使用的路径是**同源相对路径**（`/uploads/...`），并非 `http://localhost:8080/uploads/...`，所以不会有跨域请求逃到后端。
3. 生产能正常是因为 Nginx 有 `location /uploads/`；dev 没有对应的「Nginx 角色」。

### 解决方案

1. `frontend/vite.config.ts` 的 `server.proxy` 增加 `/uploads` → `http://127.0.0.1:8080`（`changeOrigin: true`）。
   - 用 `127.0.0.1` 而不是 `localhost`：Node 18+ 的 `localhost` 会优先解析到 `::1`，而后端只监听 IPv4，会偶发 `ECONNREFUSED`。
2. 后端补一份静态映射（`UploadStaticConfig`）：`/uploads/**` → `file:{UPLOAD_DIR}/`，让后端自身也能直出，
   便于不开前端、直接用 8080 调试和 Swagger 里点开图片。
3. 两处并存不冲突：dev 走 Vite 代理，容器内走 Nginx alias。

### 涉及模块

- `frontend/vite.config.ts`（server.proxy）
- `backend/.../config/UploadStaticConfig.java`
- `frontend/nginx.conf`、`frontend/nginx-https.conf`（生产直出）

### 最终结果

- `curl http://localhost:5173/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png` → 200（经 Vite 代理到后端）
- `curl http://localhost:8082/uploads/...` → 200（Nginx 直出，`image/png`，带 30 天缓存头）
- 两端口字节一致（MD5 与源图相同）

### 经验总结

同一份「URL → 磁盘文件」映射在三种环境下各有一套实现（Vite 代理 / 后端静态映射 / Nginx alias），
**新增静态资源目录时必须三处都改**，否则只有生产能用，本地调试一律裂图。
另：dev 下若图片真的不存在，后端会返回 HTTP 200 + `{"code":404,...}` 的 JSON 体（全局异常处理器统一包了 Result），
浏览器仍表现为裂图，排查时不要只盯状态码，要看响应体。

---

## 前台静默破图：种子数据图片路径根本不存在

### 问题描述

前台首页头像、项目卡片封面、项目详情截图、文章封面/详情封面全部裂图，但页面自身不报错，用户只看到一个个破损图标。

### 错误表现

- 浏览器 Network 面板中，`/assets/hero.png`、`/assets/projects/ai-assistant.png`、`/assets/articles/vue3.png` 等请求一律 404
- 页面无任何错误提示、无占位块，纯破图；`console` 里只有浏览器自带的图片加载失败，没有 JS 异常
- 生产/容器环境必现，本地 dev 下也一样

### 问题原因

1. **种子数据里的图片路径是设计稿臆造出来的**：`init.sql` 写入 `profile.avatar='/assets/hero.png'`、`project.cover='/assets/projects/*.png'`、`project.gallery='/assets/projects/*-1.png,...'`、`article.cover='/assets/articles/*.png'`，共 10 处，但仓库里从来没有这些 png。
2. **`frontend/public` 下只有 `favicon.svg` / `icons.svg`**，`dist/assets` 里也只有构建产物，`/assets/*.png` 无对应文件；Nginx 的 `location /assets/` 是 `try_files $uri =404`，所以必然 404。
3. **渲染层没有任何兜底**：`<img :src="...">` 加载失败时浏览器只画破图，不会触发业务提示；此外 `ArticleCard.vue` 与 `ArticleDetailView.vue` 当时**根本没有渲染封面**（文档却标注为已完成，属误标）。
4. **`ProjectDetailView.vue` 顶部的深色纯色块**其实是「封面占位」，但被写成了硬编码色块，永远不会显示真实封面。

### 解决方案

1. **新增统一图片组件 `components/common/AppImage.vue`**：`src` 归一化（空 → `''`、外链/`data:`/`blob:` 原样、相对路径补前导 `/`）+ 空值占位块 + `@error` 兜底，占位文案统一带「可在管理后台上传」提示。所有前台图片（`Hero.vue` / `ProjectCard.vue` / `ArticleCard.vue` / `ArticleDetailView.vue` / `ProjectDetailView.vue`）统一改走该组件。
2. **补上缺失的渲染**：`ArticleCard.vue` 新增 16:9 封面区、`ArticleDetailView.vue` 在 tags 下方新增封面位；`ProjectDetailView.vue` 的深色纯色块替换为真实 `project.cover`，Gallery 每张截图同样包一层 `AppImage`。
3. **清掉 10 条坏种子数据**：`init.sql` 与运行库中把 `avatar` / `cover` 置 `''`、`gallery` 置 `[]`，不再引用不存在的 `/assets/*.png`。空值由 `AppImage` 渲染为占位块，语义变成「尚未上传」，而不是「图挂了」。
4. **划清边界**：图片一律用 `/uploads/yyyy/MM/{uuid}.{ext}` 相对路径，由管理页上传写入；不再往 `frontend/public/assets` 塞静态图。

### 涉及模块

- `frontend/src/components/common/AppImage.vue`（新增）
- `frontend/src/components/business/{Hero,ProjectCard,ArticleCard,MarkdownViewer}.vue`
- `frontend/src/views/{ArticleDetailView,ProjectDetailView}.vue`
- `backend/src/main/resources/db/init.sql`（种子数据置空）

### 最终结果

已解决。`GET /api/profile` 返回 `"avatar":""`、`GET /api/projects` 三条 `cover` 全空、`GET /api/articles` 三条 `cover` 全空、`GET /api/projects/1` 返回 `"gallery":[]`；前台首页、项目详情、文章详情、卡片均显示统一占位块而非破图。`vue-tsc --noEmit` 无报错、`npm run build` 成功。

### 经验总结

「未上传」与「上传了但丢了」是两种不同状态，必须靠**空值**区分，而不是靠一个不存在的路径去撞 404。**种子数据里所有指向静态资源的路径都必须是仓库中真实存在的文件**，否则等于给未来埋一个必现的破图。另外，`<img>` 天然不会报错，凡是用户可见的图片都必须显式 `@error` 兜底，否则线上出问题只能靠肉眼发现。

---

## `v-html` 渲染的 Markdown 正文图片无法套统一图片组件

### 问题描述

把前台所有图片统一改成 `AppImage` 后，文章正文（Markdown 渲染）里的图片仍是裸 `<img>`，加载失败时继续破图。

### 错误表现

- 文章详情页正文中插入的图片路径失效时，破图无任何占位或提示，与页面其它位置的统一兜底风格不一致
- 尝试在 `MarkdownViewer.vue` 里对 `<img>` 加 `:error` 绑定不起作用

### 问题原因

`MarkdownViewer.vue` 的正文是 `v-html` 注入的 HTML 字符串，Vue 不会对其中的标签做编译，**模板里写的任何指令、事件绑定、组件都不会作用于 v-html 内容**。因此既不能换成 `<AppImage>`，也不能给其中的 `img` 挂 `@error`。

### 解决方案

改用**事件委托 + 捕获阶段**：在包裹正文的容器上监听 `@error.capture="onImgError"`。`error` 事件不冒泡，但会在捕获阶段经过祖先节点，因此在容器上能收到；命中 `HTMLImageElement` 后给该图打 `dataset.fallbackApplied='1'` 防止重复处理，再 `replaceWith` 一个 `.md-img-placeholder` 占位块（文案「图片加载失败（可在管理后台上传后重新插入）」），样式用 `.markdown-body :deep(.md-img-placeholder)` 补在 `scoped` 样式里。

### 涉及模块

- `frontend/src/components/business/MarkdownViewer.vue`（模板 `@error.capture`、`onImgError`、占位块样式）

### 最终结果

已解决。正文中失效图片被替换为带提示的占位块，不再出现裸破图；正常图片不受影响。

### 经验总结

`v-html` 是「Vue 管不到的黑盒」，一切依赖组件/指令的方案都失效。图片兜底这类全局需求要用**原生 DOM 层面的捕获监听**实现，而不是试图把组件塞进 HTML 字符串。

---

## 直接替换容器内 SQLite 主库文件导致后端 SQLITE_CANTOPEN

### 问题描述

把修正后的 SQLite 库文件用 `docker cp` 覆盖进容器卷、重启后端后，`tc-backend` 直接起不来。

### 错误表现

- `docker logs tc-backend` 报 `org.sqlite.SQLiteException: [SQLITE_CANTOPEN] Unable to open the database file`
- 容器反复重启，`/api/profile` 探测失败，健康检查长时间 `starting`
- 宿主机上文件明明存在、路径也对

### 问题原因

两个原因叠加，都不是「文件不存在」：

1. **属主错误**：`docker cp` 拷进去的文件属主是宿主/其他容器的 uid（本次是 `1000:redis`），而后端容器内以 `uid=10001(appuser)` 运行，无读权限，因此 SQLite 报 `CANTOPEN`。
2. **残留 WAL/SHM**：覆盖 `.db` 时旧的 `tech_community.db-wal` / `-shm` 还在，与新版主库不匹配，即使权限修好也会在打开阶段异常。

### 解决方案

停后端 → 删除残留 `-wal` / `-shm` → 把属主改成容器内运行用户 → 重启：

```bash
docker compose stop backend
docker run --rm -v ai-tech-community_tc-sqlite:/data redis:7-alpine \
  sh -c 'rm -f /data/tech_community.db-wal /data/tech_community.db-shm && chown 10001:10001 /data/tech_community.db && chmod 644 /data/tech_community.db'
docker compose up -d backend
```

随后 `GET /api/profile` 返回 200、`tc-backend` 恢复 healthy，种子数据置空结果落盘生效。

### 涉及模块

- named volume `ai-tech-community_tc-sqlite`
- `docs/DEPLOYMENT.md` §五（已补该坑的处置命令）

### 最终结果

已解决。三容器均 healthy，接口回归通过（avatar/cover 全空、gallery 为 `[]`）。

### 经验总结

往 named volume 里写文件时，**权限模型跟着写入方走，不跟着目标容器的运行用户走**。凡是替换容器内数据文件，都要同时确认「属主/权限 + 伴生文件（`-wal`/`-shm`）」，`SQLITE_CANTOPEN` 优先查权限而不是查路径是否存在。
*（内容由AI生成，仅供参考）*

## springdoc 配置误置于 spring 命名空间导致配置静默失效，生产环境暴露完整接口文档

### 问题描述

`backend/src/main/resources/application.yml` 中 `springdoc:` 段被缩进为 `spring:` 的子键，而 springdoc-openapi 的全部配置项前缀是顶级 `springdoc.*`，整段配置从未被绑定；同时缺少 profile 隔离，公网站点可直接访问 Swagger UI 与完整 OpenAPI 描述。

### 错误表现

- 启动无任何报错或告警，`/v3/api-docs`、`/swagger-ui/index.html` 均返回 200，表面看配置"生效了"；
- 配置里的 `operations-sorter: method`（接口按 HTTP 方法排序）从未生效，文档中接口顺序与源码声明顺序一致；
- 生产环境与开发环境行为完全相同，`/v3/api-docs` 直接吐出约 38 KB 完整接口定义。

### 问题原因

YAML 缩进决定层级。`springdoc` 作为 `spring:` 的子级时被解析成未知属性 `spring.springdoc.*`，宽松绑定找不到对应的 `@ConfigurationProperties`，未知属性默认静默忽略——既不报错也不生效。端点之所以"能用"，是因为 `api-docs.enabled`、`swagger-ui.enabled` 的默认值本就是 `true`，默认路径也正好是 `/v3/api-docs` 与 `/swagger-ui/index.html`，**"配置错位"的结果恰好等于"默认值"**，因此完全没有暴露。

### 解决方案

1. 把 `springdoc:` 整段从 `spring:` 下提升为顶级键，与 `server` / `spring` / `app` / `mybatis-plus` / `jwt` / `logging` / `llm` 同级；
2. 新增 `application-prod.yml`：`springdoc.api-docs.enabled=false`、`springdoc.swagger-ui.enabled=false`；
3. `docker-compose.yml` 的 backend 增加 `SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-prod}`，容器默认以生产 profile 运行；
4. `frontend/nginx.conf` 与 `frontend/nginx-https.conf` 对 `location ^~ /swagger-ui`、`location ^~ /v3/api-docs` 直接 `return 404` 兜底。

### 验证结果

| 场景 | `/v3/api-docs` | `/swagger-ui/index.html` |
| --- | --- | --- |
| dev（本地裸跑 jar，端口 18085） | 200，38026 字节 OpenAPI JSON，正文 `{"openapi":"3.0.1",...}` | 200（734 字节 HTML） |
| prod（本地裸跑 jar，端口 18081） | 响应体 `{"code":404,"message":"接口不存在: /v3/api-docs","data":null}` | 同样业务 404 |
| prod 容器 · 经 nginx 8082 | HTTP 404，`Not Found`（10 字节纯文本，nginx 层拦截） | HTTP 404，`Not Found` |
| prod 容器 · 直连后端 8080 | HTTP 200 + 业务 404 JSON（85 字节，springdoc 层关闭） | HTTP 200 + 业务 404 JSON（95 字节） |

两点需注意：

- prod 下 **HTTP 状态码仍是 200**：`GlobalExceptionHandler` 的兜底分支把任何未匹配路由包装成统一响应体（静态图片也走同一通道），判定必须以**响应体**为准；
- `nginx -t` 已在容器内补验：`docker compose exec frontend nginx -t` → `syntax is ok`（首次验证时 Docker daemon 未运行，后补跑通过）。
- 一个伴随约束：nginx 两段 `location` 是**硬编码 404，不看 Spring profile**，因此开发环境想看 Swagger 必须「dev profile + 注释 nginx 两段」同时放开，否则经 8082 一律 404。本地裸跑后端最省事，该约束已写入 `DEPLOYMENT.md` §三 与 `DOCKER_SETUP.md`。

### 涉及模块

- `backend/src/main/resources/application.yml`、`backend/src/main/resources/application-prod.yml`
- `docker-compose.yml`（backend environment）
- `frontend/nginx.conf`、`frontend/nginx-https.conf`
- `docs/DEPLOYMENT.md` §三 / §四 / §10.4、`docs/TECH_STACK.md` §3.6、`docs/DOCKER_SETUP.md`

### 经验总结

"配置写了但没生效"最常见的形态不是报错，而是**结果恰好等于默认值**。给第三方 starter 加配置时先确认属性前缀是不是顶级（springdoc / mybatis-plus / jjwt 这类都不是 `spring.*` 的子命名空间），再用 `--debug` 启动看条件评估报告或 `/actuator/env` 确认属性真被绑定。对外暴露类端点（Swagger、actuator、h2-console）要做 **profile 隔离 + 网关层兜底** 双保险，只靠一层迟早漏。另外，从本次起把 `/v3/api-docs` 是否可达纳入上线自检清单。

*（内容由AI生成，仅供参考）*
*（内容由AI生成，仅供参考）*


## Docker Desktop 引擎起不来（dockerDesktopLinuxEngine 管道不存在），根因是 HKLM 环境变量被裁剪

### 问题描述

2026-11-26 做 Task-E022 多副本运行期验收时，本机 Docker 引擎不可用：`docker version` 只有 Client 段，Server 段报 `open //./pipe/dockerDesktopLinuxEngine: The system cannot find the file specified`；`docker desktop status` 返回 `Could not retrieve status. Is Docker Desktop running?`。通过桌面快捷方式启动 3 次（含 1 次重启尝试）后仍未就绪，等待 20s / 45s / 105s / 145s / 185s 多次复核均为同一错误。

### 错误表现

- CLI 侧只能看到"命名管道不存在"，看不出 Docker 自身是否崩过；
- `docker ps` 同样报管道错误，容器全不可见；
- 表面上像是「Docker Desktop 没启动」，但反复拉起也不生效。

### 问题原因

Docker Desktop 后端 `com.docker.backend.exe` 在**初始化阶段**就崩了，日志原文：

```
backend crashed ... initializing settings: getting default data folder: unable to get 'ProgramData'
initializing engine paths: retrieving VM directory path: unable to get 'ProgramData'
```

往下查发现是宿主环境的问题，不是 Docker 损坏：`HKLM\SYSTEM\CurrentControlSet\Control\Session Manager\Environment` 里一批标准系统变量缺失 —— `ProgramData`、`PUBLIC`、`ALLUSERSPROFILE`、`SystemRoot`、`ProgramFiles`、`ProgramFiles(x86)`、`ProgramW6432`、`CommonProgramFiles`、`CommonProgramW6432` 全部为空/未设置。Windows 系统组件进程内有兜底取值，Docker 后端没有，读到空值即退出。

已排除的因素：WSL2 与虚拟化（`vmcompute`、`HvHost` 均 Running，`VirtualMachinePlatform` 已启用）、`com.docker.service`（当前为用户级安装 + WSL2 后端，`AlwaysRunService=false`，不注册该服务不构成障碍）、许可协议（`LicenseTermsVersion: 2` 已接受）、权限（会话本身是管理员）。

### 解决方案

1. **当轮解法**：在完整用户会话下直接拉起 `Docker Desktop.exe`，其启动链新起的后端进程未再命中 ProgramData 报错，引擎与 WSL2 后端正常就绪；
2. **根治方案（未执行）**：恢复上述 HKLM 环境变量，例如
   `[Environment]::SetEnvironmentVariable('ProgramData','C:\ProgramData','Machine')` 等 7 项。该操作会写 `HKLM\...\Session Manager\Environment`，属高危环境变更，**须用户明确授权后再做**；本轮只做了"当前会话能起来"，并把重启后复发风险明确写进 `CURRENT_STATUS.md`。

### 验证结果

| 检查项 | 结果 |
| --- | --- |
| `docker version` | Server 段正常：Docker Desktop 4.87.0 (236836) / Engine 29.7.2, linux/amd64, containerd v2.2.5, runc 1.3.6 |
| `docker desktop status` | `Status: running` |
| 命名管道 | `dockerDesktopLinuxEngine` 与 `docker_engine` 均可连接 |
| `docker ps` | mysql:8.0、redis:7-alpine、backend、frontend 四个容器全部 healthy |
| 启动日志 | `unable to get 'ProgramData'`、`backend crashed` 零命中 |

引擎恢复后立刻承接了 Task-E022 的运行期验收：`--scale backend=3` 三副本全部 healthy，经 nginx 连打 30 次 `/api/profile` 按 9/11/10 分散，跨副本限流与 SSE 帧序均实测通过（见 `DEPLOYMENT.md` §6.1）。

### 涉及模块

- 宿主机 `HKLM\SYSTEM\CurrentControlSet\Control\Session Manager\Environment`（本轮未改动）
- Docker Desktop 4.87.0（本地安装，未重装、未改安装配置）
- 关联文档：`docs/DEPLOYMENT.md` §6.1、`docs/CURRENT_STATUS.md`（Task-E022 / 当前状态「环境」）

### 经验总结

「应用起不来」要先分清是应用坏了还是环境缺料。Docker Desktop 这类依赖 `ProgramData` / `PUBLIC` 绝对路径的后端，在环境变量被裁剪过的机器上会在初始化阶段静默崩，而 CLI 只抛"命名管道不存在"这一层皮，非常容易被误判成"没打开"。排查顺序应当是：① 先翻 Docker 自己的后端日志（`%LOCALAPPDATA%\Docker\log\`）拿真实崩溃点；② 再核对 HKLM 环境变量块是否完整；③ 最后才怀疑 WSL / 虚拟化 / 服务 / 权限。另外，恢复系统环境变量属于写注册表的高危动作，能靠"当前会话直接拉起进程"先绕开的就先绕开，同时把复发条件写进状态文档，别让下一个人再踩一遍。

*（内容由AI生成，仅供参考）*

## WSL 3.0.5 双形态下 System32 旧 wsl.exe 抢占 PATH，Docker Desktop 误判 WSL 未安装

### 问题描述

Docker Desktop Linux 引擎反复起不来，`docker info` 连不上 `dockerDesktopLinuxEngine`。上一轮已定位并修复「HKLM 环境变量块被裁剪」这一层，但问题再次复发；本轮下钻一层，发现真正的入口层根因是 `wsl` 命令被解析到 `System32` 下的旧转发器程序，而非 WSL 3.0.5 的真实入口。

### 错误表现

- `wsl --version` 无任何输出、退出码 0（输出 0 字节）；`wsl -l -v` 报「未安装用于 Linux 的 Windows 子系统」，退出码 -1
- Docker Desktop 4.87.0 启动预检查读到空输出，判定 WSL 缺失，引擎不启动，`docker info` 只能报命名管道不存在
- 影响范围：宿主机全部依赖 WSL 的命令行调用，以及 Docker Desktop Linux 引擎的整条启动链路

### 问题原因

- `C:\Windows\System32\wsl.exe` 是 FileVersion `10.0.19041.3636`、2026/4/24 写入、Owner 为 `NT SERVICE\TrustedInstaller` 的旧 stub／转发器，二进制内不含指向 `C:\Program Files\WSL` 的转发字符串，也没有对应的 Appx 包身份；被调用时静默返回空内容且 rc=0
- Windows 拼接环境变量时固定把系统 Path 排在用户 Path 之前，而用户级 `WindowsApps` 排在末尾，因此 `wsl` 永远命中 `System32` 的旧 stub
- WSL 本体实际已升级到 3.0.5.0（Appx 状态 Ok，InstallLocation 位于 `C:\Program Files\WindowsApps\...`），但 MSI 包只分发 `PFiles64\WSL\*`，不覆盖 `System32\wsl.exe`，所以升级、重装都不会改变这个入口层命中结果
- Docker Desktop 的 WSL 可用性判断只看命令输出，输出为空即视为缺失，不校验退出码与真实路径

### 解决方案

修改方式（已完成）：

- 在 `HKLM\SYSTEM\CurrentControlSet\Control\Session Manager\Environment` 的 `Path` 值**首位**插入绝对路径 `C:\Users\Administrator\AppData\Local\Microsoft\WindowsApps`（原值 838 字符、不含百分号变量、类型 REG_SZ），随后广播 `WM_SETTINGCHANGE`
- 修改前已备份：`temp\Path_backup_before_WindowsApps.txt`（原完整 Path 文本）与 `HKLM_Environment_backup.reg`（含原系统级环境变量键），回滚时直接覆写 Path 即可
- 明确不删除 `C:\Windows\System32\wsl.exe`：其属 TrustedInstaller 所有的系统组件

以下尝试均已验证为**无效**（原因：都没有触及 PATH 入口层）：winget 重装 WSL（被网络阻断，报 0x80072efd）、AppxManifest 原地重注册、向 `C:\Program Files\WSL` 补充 `resources.pri`、重启 `wslservice`、`wsl --update`（0 秒静默返回）。

### 涉及模块

- 宿主机 PATH：`HKLM\SYSTEM\CurrentControlSet\Control\Session Manager\Environment`
- WSL 3.0.5.0（Appx + MSI 双形态安装）
- Docker Desktop 4.87.0 及其 `dockerDesktopLinuxEngine` 命名管道
- 关联文档：`docs/CURRENT_STATUS.md`「环境」段

### 最终结果

已解决。重启后实测：

| 检查项 | 结果 |
| --- | --- |
| `Get-Command wsl` | 解析到 `C:\Users\Administrator\AppData\Local\Microsoft\WindowsApps\wsl.exe` |
| `wsl --version` | 正常输出 376 字符，版本 3.0.5.0 |
| `wsl -l -v` | 列出 `docker-desktop`，状态 Running，版本 2 |
| `docker info` | 引擎 29.7.2 就绪 |
| 容器状态 | tc-frontend、tc-backend-1/2/3、tc-mysql、tc-redis 全部 Up (healthy) |

### 经验总结

- 同一个「wsl 不可用」现象可能有两层根因：一是系统环境变量块完整性，二是命令解析入口。修完一层不等于修完，复发时必须再往下钻一层，不要停在已修过的结论上。
- 判断一条命令是否真的可用，不能只看退出码，要看输出字节数。`rc=0` 但输出 0 字节，通常意味着命中的是 stub／转发器而非真实程序；第一步应当 `Get-Command` 看解析到的绝对路径。
- Windows 系统 Path 恒在用户 Path 之前，靠往用户级环境变量加 `WindowsApps` 提升优先级没有用，必须在系统级 Path 首位插入绝对路径。
- Owner 为 TrustedInstaller、FileVersion 停在 19041 的系统目录二进制，要按「系统组件遗留物」处理：新版构件的 Appx／MSI 都不会覆盖它，重装、re-register 这类动作注定无效，别在错误层反复试错。
- 每次改 `HKLM\...\Environment` 前先导出 `.reg` 与原 Path 文本，回滚成本几乎为零，这类高危变更才敢动手。

*（内容由AI生成，仅供参考）*

---

## SQLite 单文件库无法支撑多实例写入（持久层由 SQLite 迁回 MySQL 8.0 · Task-E021）

### 问题描述

项目后端使用 SQLite 作为唯一数据源，而 SQLite 采用单进程文件锁模型 —— 一旦将后端复制成多个副本同时运行，各副本对同一 `.db` 文件的并发写入会直接冲突崩溃，导致整个水平扩展方案不可行。

### 错误表现

- 多副本后端同时启动时出现数据库连接失败或数据损坏；
- Flyway 版本表在多个副本间各自维护，版本分叉后迁移脚本顺序错乱；
- 项目被钉死在「单实例 + 本地磁盘」上，无法通过增加副本提升吞吐与可用性。

### 问题原因

SQLite 的设计目标是轻量嵌入式存储，其 WAL/Journal 机制与事务模型不支持真正的并行写入。当业务增长到需要无状态后端多副本运行时，单文件库成为硬阻塞点。

### 解决方案

- 持久层整体切换为 **MySQL 8.0**（InnoDB / utf8mb4 / utf8mb4_0900_ai_ci），原以 TEXT 存 JSON 的字段保持不变，时间字段统一 DATETIME 并由应用层维护；
- 引入 Flyway 接管建表与版本管理，`V1__baseline.sql` 重写为非幂等 DDL（7 表 + 12 索引 + 种子数据），已有数据的库走 baseline 不打重跑 V1；
- compose 新增 mysql:8.0 服务（健康检查 + `./.data/mysql` 数据卷 + depends_on service_healthy），backend 去文件化，连接信息全部走 MYSQL_* 环境变量；
- MyBatis-Plus 分页方言改 DbType.MYSQL，契约测试改用 H2 内存库 MODE=MySQL 兼容模式验证 DDL 语法。

### 涉及模块

- backend/pom.xml（mysql-connector-j、flyway-mysql）、application.yml、db/migration/V1__baseline.sql
- infra/config/MybatisPlusConfig.java、docker-compose.yml、contract/OpenApiContractTest.java
- docs/CURRENT_STATUS.md、DEPLOYMENT.md、DOCKER_SETUP.md、TECH_STACK.md、README.md

### 最终结果

后端自此不再持有任何数据库文件，变成真正无状态的进程，可通过 docker compose up -d --scale backend=N 横向复制多副本；mvn -B clean verify 34 用例全绿、compose config 两种 profile exit 0。容器内真实读写实测待 Docker 引擎恢复后补跑。

### 经验总结

做水平扩展前必须先拆掉「单实例独占的数据源」这个硬阻塞 —— 无论选 PostgreSQL 还是 MySQL，核心是把状态外移到独立服务。MySQL 具备行级锁、MVCC、连接池与备份生态，后续加只读副本和监控都有落点。迁移时 Flyway 基线脚本必须是非幂等 DDL，避免重复建表；Hikari 池参数需环境变量化，否则多副本时连接数会失控。

---

## Nginx upstream 字面量域名只解析一次导致扩容后空转（Nginx 变量 proxy_pass · Task-E022）

### 问题描述

后端完成无状态化改造后，前端 Nginx 仍沿用静态 upstream 块反代后端，当用 --scale backend=3 拉起三个副本时，三个容器全部 healthy，但实际只有其中一个吃到了流量，另两个健康却空转。

### 错误表现

- `--scale backend=3` 后三副本全部 Up (healthy)，nginx -t 两份配置均 successful；
- 经 nginx 连打请求发现流量集中在单一副本上，其余副本 CPU 几乎为零；
- 限流状态跨副本共享正常（同一 IP 打到不同副本返回 42902），证明 Redis 侧没问题，故障点在反向代理层。

### 问题原因

静态 upstream block 里的 server 地址在 nginx 启动时只解析一次，之后 nginx 就记住了一个固定的副本 IP。扩容后虽然多了新副本，但 DNS 缓存不会自动刷新，所有请求仍然定向到最初拿到的那个 IP，造成「扩容了但没生效」的典型隐形故障。

### 解决方案

- 删除 frontend/nginx.conf 与 nginx-https.conf 中的 static upstream backend_upstream { server backend:8080; keepalive 16; } 块；
- 改为 resolver 127.0.0.11 valid=10s ipv6=off + set $backend_pool backend:8080 + 两处 proxy_pass http://$backend_pool，利用 Docker 内置 DNS 每次按有效期重新解析；
- 配合 .env.example 中 DB_POOL_MAX_SIZE 注释改为多副本容量公式（副本数 × DB_POOL_MAX_SIZE < max_connections）。

### 涉及模块

- frontend/nginx.conf、frontend/nginx-https.conf、docker-compose.yml、.env.example
- docs/DEPLOYMENT.md §6.1、DOCKERS_SETUP.md 多副本章节、CURRENT_STATUS.md、README.md

### 最终结果

3 副本实测 30 次请求按 9/11/10 分散，SSE 帧完整，跨副本限流生效，uploads 共享卷互读正常，扩容真正落地。

### 经验总结

**不要把后端服务名写成字面量域名**。proxy_pass 里写字面量域名时 nginx 只在启动那一刻解析一次，扩容后大部分副本空转是最隐蔽的一种扩容失效模式。正确做法是用 resolver 动态解析 + 变量代理，valid 值控制 DNS 缓存刷新频率。此外多副本场景下务必提前计算容量约束：副本数 × 池大小不能超过 MySQL max_connections，每份 JVM 堆也要计入宿主机内存预算。

---

## Redis 副本在 Windows bind mount 上全量同步失败，卡在 loading MASTER DB（Task-E023）

### 问题描述

将 Redis 单节点升级为 Sentinel 主从时，主节点沿用旧的 `./.data/redis` bind mount 目录，从节点起来后一直无法完成首次全量同步，healthcheck 永远失败。

### 错误表现

- `tc-redis-replica-1` / `tc-redis-replica-2` 状态长期 `unhealthy`，`FailingStreak` 持续增长；
- `tc-redis-master` 日志出现 `Failed trying to load the MASTER synchronization DB from disk`；
- 从节点 `INFO replication` 显示 `master_link_status:down`，反复 `Full resync` → 失败 → 重连，形成无限循环；
- 主节点上 `INFO persistence` 显示 `rdb_last_bgsave_status:ok`、RDB 文件存在，磁盘看起来完全正常。

### 问题原因

从节点首次同步需要主节点 `BGSAVE` 出一个 RDB，把文件路径通过 `+FULLRESYNC` 交给从节点读取。Docker Desktop(Windows) 的 bind mount（`./.data/redis:/data`）跨了 WSL2 虚拟机与 Windows 文件系统两层映射，「同一进程刚写出的文件能被立刻读回」这个语义在它上面不成立 —— 主节点刚写出的 RDB 在读端看到的是旧内容或长度不符，从节点加载失败。命名卷（named volume，落在 WSL2 的 ext4 里）没有这层转换，语义正常。

### 解决方案

- 主节点、两个从节点各用一个**命名卷**：`redis-data` / `redis-replica-1-data` / `redis-replica-2-data`（compose 里声明在顶层 `volumes:`）；
- 从节点 healthcheck 从 `ping` 改为同时校验 `role:slave` **且** `master_link_status:up`，避免「能 ping 通但同步已断」被判成健康；`start_period` 给到 20s 留出全量同步时间；
- 文档标注：原 `./.data/redis` 的 AOF 不会被自动迁移，升级后主节点从空库启动（Redis 里只有会话/限流/计数这类可重建数据，丢无业务影响），确需保留时先 `docker cp` 再重启。

### 涉及模块

- `docker-compose.yml`（Redis 主/从数据卷、healthcheck）
- `docs/DEPLOYMENT.md` §五 数据持久化、§6.2、排障表；`docs/DOCKER_SETUP.md` 数据持久化；`docs/PROBLEM_RESOLUTION.md` 本文

### 最终结果

改用命名卷后重建整组：两从 20 秒内完成全量同步，`master_link_status:up`、`state=online`、`lag=0`，`docker ps` 全部 healthy；`sentinel failover mymaster` 30 秒内完成主从切换，切换后两从自动改挂新主。

### 经验总结

**在 Windows 上跑有状态容器，别用 bind mount 当数据盘**。凡是需要「一个进程写、另一个进程立刻读同一文件」的语义（Redis 主从全量同步、MySQL 逻辑备份落盘、日志采集 tail），bind mount 都可能悄悄失效，且失败信息指向的是数据文件损坏这种误导性方向。Docker Desktop(Windows) 上优先用命名卷，只在需要宿主机直接编辑/查看的场景（如 nginx.conf、uploads）才用 bind mount。另一个教训是**健康检查不能只测连通性**：主从复制断掉的从节点照样能回 PONG，必须检查 `master_link_status`。

---

## 哨兵配置写主机名报 FATAL，resolve-hostnames 未开启（Task-E023）

### 问题描述

用 `sentinel monitor mymaster redis 6379 2`（写 Docker 服务名而非 IP）配置哨兵，容器启动即退出。

### 错误表现

- 哨兵容器反复重启，日志只有一行 `*** FATAL CONFIG FILE ERROR ***`，随后退出码 1；
- 内容形如 `Can't resolve instance hostname` / `Unresolvable hostname`；
- 同一份配置把 `redis` 换成具体 IP 就正常启动，容易误判成「哨兵不支持服务名」。

### 问题原因

Redis 6.2 引入 `resolve-hostnames` 配置项，**默认值是 `no`**。此时 `sentinel monitor` 的 host 参数必须是可解析的 IP，写主机名会直接 FATAL。项目统一用 Docker 内置 DNS（服务名互访），地址本来就会随容器重建、故障转移漂移，正是最需要写主机名的场景。

### 解决方案

- 生成 `sentinel.conf` 时显式写入 `sentinel resolve-hostnames yes`（并且因为本配置里还会出现主机名，顺带保证 `announce-hostnames` 语义一致）；
- 哨兵的 `sentinel monitor` 保留服务名 `redis`（主节点服务名保持不变，后端 `REDIS_HOST=redis` 与本地开发路径都不受影响）；
- 口令场景补 `sentinel auth-pass <master-name> <password>`，否则哨兵以匿名身份无法 `INFO` 主节点，永远判不出主存活；
- healthcheck 用 `sentinel get-master-addr-by-name <master>` 的输出做匹配，能返回地址即说明哨兵已就绪，比 `ping` 更有意义。

### 涉及模块

- `docker-compose.yml`（redis-sentinel-1/2 的启动命令与 healthcheck）
- `docs/DEPLOYMENT.md` §6.2、§10.2、排障表；`docs/PROBLEM_RESOLUTION.md` 本文

### 最终结果

两哨兵正常启动并互相发现（各看到对方 + 2 个从节点），`get-master-addr-by-name mymaster` 返回一致地址；`sentinel failover mymaster` 返回 OK，30 秒内完成主节点提升，后端 Lettuce 自动重连新主、未重启。

### 经验总结

**Redis 6.2 之后的默认值是给「单机静态部署」设计的**，在容器 DNS 环境里几乎都要反过来配：`resolve-hostnames` 要开、地址要写服务名而不是 IP（写 IP 会随着容器重建失效，写死在配置里更糟）。另外哨兵的三个时间参数要一起看：`down-after-milliseconds`（判主观下线）、`quorum`（判客观下线所需的哨兵票数）、`failover-timeout`（一轮转移的总预算），写 `2` 的 quorum 意味着必须部署至少 2 个哨兵，否则永远凑不够票数 —— 部署哨兵数量要由 quorum 反推。
