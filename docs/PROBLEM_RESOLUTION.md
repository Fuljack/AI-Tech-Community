---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_45c3d0abd7e811f1a216525400248c00
    ReservedCode1: zOCBJq/g7Y6bBDIY3vB3QBubHG/noQzS2VEyV8aMK7Ifu2G+D9M4DeYx09HDFvlxuqphlnQtWCPCmD4UYVcnoo8vx6Miwp93xM3RFQ6A4dvi34zR7F4St0w9qPCq/UV/QcOfP3YZSTnI7U/hRaUrlx9sRjDnR8K0RXACG2pwgvdVIDaegaOwUWYfR20=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_45c3d0abd7e811f1a216525400248c00
    ReservedCode2: zOCBJq/g7Y6bBDIY3vB3QBubHG/noQzS2VEyV8aMK7Ifu2G+D9M4DeYx09HDFvlxuqphlnQtWCPCmD4UYVcnoo8vx6Miwp93xM3RFQ6A4dvi34zR7F4St0w9qPCq/UV/QcOfP3YZSTnI7U/hRaUrlx9sRjDnR8K0RXACG2pwgvdVIDaegaOwUWYfR20=
---

﻿# Problem Resolution

> 项目问题解决知识库。记录开发过程中遇到的 Bug、异常、配置错误、架构问题、数据问题，以及最终解决方案。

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

- [MarkdownViewer.vue](file:///d:/项目/AI-Tech-Community/frontend/src/components/business/MarkdownViewer.vue) 新增 `normalize(s)` 函数：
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
- 后端留言模块（`service/impl/MessageServiceImpl.java` 的限流逻辑本身是正确的）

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

- 后端留言模块（`service/MessageService.java` / `service/impl/MessageServiceImpl.java` / `controller/MessageController.java`）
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
