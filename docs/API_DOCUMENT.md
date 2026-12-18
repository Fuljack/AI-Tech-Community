---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_55967d87e83111f1a20652540072b1e8
    ReservedCode1: 5UG59BVbdK9aEiGKqYmMe6iEPBSCQbf5Y86LV14XZkUNetEjtLx+ER7hSajt66XZ0uG3EEQavzeHAeWNsySMxQwGoei1uOZD598o4okKuiLfe/h3M7aXFgz+j+/G3FIWsOns+adBXPKglH2d5bwRkBuCz21dSy7aq7jFrLUEpG9tP3Fw+7C85Ku4loM=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_55967d87e83111f1a20652540072b1e8
    ReservedCode2: 5UG59BVbdK9aEiGKqYmMe6iEPBSCQbf5Y86LV14XZkUNetEjtLx+ER7hSajt66XZ0uG3EEQavzeHAeWNsySMxQwGoei1uOZD598o4okKuiLfe/h3M7aXFgz+j+/G3FIWsOns+adBXPKglH2d5bwRkBuCz21dSy7aq7jFrLUEpG9tP3Fw+7C85Ku4loM=
---

# 接口文档（AI 增强型个人开发者主页）

> **Base URL**：`http://localhost:8080`
> **统一前缀**：`/api`
> **认证方式**：仅 `/api/admin/**` 需 Header 携带 `Authorization: Bearer <token>`；**前台接口全部公开，包含 `POST /api/ai/chat`（SSE，访问者无需登录）**。
> **数据格式**：`application/json; charset=utf-8`
> **机器可读契约（P1-⑥）**：本文档的等价机读版本是 [`docs/openapi/openapi.json`](./openapi/openapi.json)（OpenAPI 3.0.1，由后端 `OpenApiContractTest` 从 springdoc 导出，含 26 个 path / 54 个 schema / 14 个 tag）。前端类型 `frontend/src/types/generated.ts` 由它生成（`npm run gen:types`），**接口变更后必须重新生成两者并一起提交**，否则 CI 的契约漂移检测会失败。契约与人读文档冲突时以契约为准并回头修本文档。详见 [`docs/openapi/README.md`](./openapi/README.md)。
> **跨域策略（Task-E019）**：默认同源部署（Nginx 反代 `/api`），浏览器不触发跨域。仅当 `CORS_ALLOWED_ORIGINS` 显式配置精确来源时，服务端才对**白名单内**来源回显 `Access-Control-Allow-Origin`（配合 `Access-Control-Allow-Credentials: true`、`Max-Age: 3600`，方法集 `GET/POST/PUT/DELETE/OPTIONS/PATCH`）；白名单为空或误配 `*` 时不下发任何 CORS 头，非白名单来源的跨域请求浏览器侧即被拦截。
> **传输要求**：生产入口为 HTTPS，HTTP 请求一律 `301` 跳转；HSTS 生效后浏览器会强制后续请求走 HTTPS。
> **统一响应结构**：

```json
{
  "code": 200,
  "message": "ok",
  "data": { /* 业务数据 */ }
}
```

**分页响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "records": [ /* 列表 */ ],
    "total": 100,
    "current": 1,
    "size": 10
  }
}
```

---

## 一、Profile 模块（个人信息）

### 1.1 获取个人信息

- **GET** `/api/profile`
- **权限**：公开
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "name": "袁正宇",
    "title": "Software Engineer",
    "avatar": "https://...",
    "intro": "关注 Vue3 / AI 应用 / 全栈开发",
    "about": "# 关于我\n...",
    "location": "北京",
    "email": "me@example.com",
    "github": "https://github.com/xxx",
    "focus": ["Vue3", "AI 应用", "全栈开发"],
    "frontendStack": ["Vue3", "TypeScript", "Tailwind", "Vite"],
    "backendStack": ["Spring Boot", "MySQL", "Redis"],
    "aiStack": ["LLM", "Prompt", "RAG", "LangChain"],
    "education": [
      {
        "school": "某某大学",
        "degree": "软件工程",
        "period": "2018.09 - 2022.06",
        "desc": "主修数据结构与计算机网络"
      }
    ],
    "experience": [
      {
        "company": "某某科技有限公司",
        "role": "前端开发工程师",
        "period": "2022.07 - 至今",
        "desc": "负责中后台管理系统前端架构"
      }
    ]
  }
}
```

### 1.2 更新个人信息（管理端）· 🚧 未实现

> ⚠️ **本接口目前不存在**（Task-C009 结束时确认）。
> `ProfileService` 只有 `getProfile()`，没有对应的 PUT 接口，也没有 `ProfileSaveDTO`；
> 前端也没有个人信息编辑页。调用 `PUT /api/admin/profile` 会返回 404。
>
> **当前简历内容（含教育背景 / 工作经历）只能直接改数据库**：
> `UPDATE profile SET education = '[...]', experience = '[...]' WHERE id = 1;`
>
> 补齐方案见 [FUNCTION_REQUIREMENTS.md](file:///d:/项目/AI-Tech-Community/docs/FUNCTION_REQUIREMENTS.md) 的 Task-C009 遗留项 R1。
> 以下为设计稿（实现时需注意：`Profile` 实体的 stack / education / experience 字段是 JSON 字符串，保存时要序列化）。

- **PUT** `/api/admin/profile`
- **Header**：`Authorization: Bearer <token>`
- **请求体**：

```json
{
  "name": "袁正宇",
  "title": "Software Engineer",
  "intro": "...",
  "about": "# 关于我\n...",
  "focus": ["Vue3", "AI 应用"],
  "frontendStack": ["Vue3"],
  "backendStack": ["Spring Boot"],
  "aiStack": ["LLM"],
  "education": [
    { "school": "某某大学", "degree": "软件工程", "period": "2018.09 - 2022.06", "desc": "..." }
  ],
  "experience": [
    { "company": "某某科技有限公司", "role": "前端开发工程师", "period": "2022.07 - 至今", "desc": "..." }
  ]
}
```

### 1.3 更新头像（管理端）· ✅ 已实现（2026-11-13）

> 只更新头像单字段，不对 `PUT /api/admin/profile` 做整体替换，避免「只想换头像却要重发整份资料」。
> 需 `Authorization: Bearer <token>`（`AuthInterceptor` 保护）。

- **PUT** `/api/admin/profile/avatar`
- **请求体**：

```json
{ "avatar": "/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png" }
```

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| avatar | string | 是 | 允许三种形态：① `/uploads/` 开头的站内相对路径；② `http://` / `https://` 外链；③ 空串 `""` 表示清空头像。其余形态返回 400 `头像地址不合法`；长度上限 512 |

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": { "name": "袁正宇", "avatar": "/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png", "...": "（其余 ProfileVO 字段）" }
}
```

- **错误**：`400` 地址不合法 / 超长；`404` `个人信息未初始化`（profile 表无记录）；`401` 未带 token 或 token 失效。
- **实现**：`AdminProfileController#updateAvatar` → `ProfileService#updateAvatar` → `ProfileServiceImpl#normalizeAvatar`（归一化白名单）+ `updateTime` 同步刷新。

---

## 二、Project 模块（项目展示）

### 2.1 项目列表（前台）

- **GET** `/api/projects`
- **Query 参数**：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| current | int | 否 | 页码，默认 1 |
| size | int | 否 | 每页大小，默认 12 |
| category | string | 否 | 分类：Web / AI / MiniProgram / Tool |
| highlight | int | 否 | 1 = 只看首页推荐 |

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "AI 聊天助手",
        "subtitle": "Vue3 + Flask + LangChain",
        "cover": "https://...",
        "category": "AI",
        "techStack": {
          "frontend": ["Vue3", "TypeScript"],
          "backend": ["Flask"],
          "ai": ["LangChain", "OpenAI API"]
        },
        "highlight": 1,
        "createTime": "2026-08-18 10:00:00"
      }
    ],
    "total": 5,
    "current": 1,
    "size": 12
  }
}
```

### 2.2 项目详情（前台）

- **GET** `/api/projects/{id}`
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "AI 聊天助手",
    "subtitle": "Vue3 + Flask + LangChain",
    "description": "## 简介\n实现多轮对话、TTS、AI 角色...",
    "cover": "https://...",
    "category": "AI",
    "techStack": {
      "frontend": ["Vue3", "TypeScript"],
      "backend": ["Flask"],
      "ai": ["LangChain", "OpenAI API"]
    },
    "gallery": ["https://.../1.png", "https://.../2.png"],
    "links": {
      "github": "https://github.com/xxx",
      "demo": "https://xxx.com",
      "blog": "/blog/1"
    },
    "createTime": "2026-08-18 10:00:00",
    "updateTime": "2026-08-18 10:00:00"
  }
}
```

### 2.3 新增项目（管理端）

- **POST** `/api/admin/projects`
- **Header**：`Authorization: Bearer <token>`
- **请求体**：

```json
{
  "title": "AI 社交小程序",
  "subtitle": "微信云开发 + AI 回复",
  "description": "## 简介\n...",
  "category": "MiniProgram",
  "techStack": {
    "frontend": ["微信小程序", "云开发"],
    "backend": ["云函数"],
    "ai": ["大模型 API"]
  },
  "gallery": ["https://..."],
  "links": { "github": "..." },
  "highlight": 1,
  "sort": 10,
  "status": 1
}
```

### 2.4 编辑项目（管理端）

- **PUT** `/api/admin/projects/{id}`
- **请求体**：同新增

### 2.5 删除项目（管理端）

- **DELETE** `/api/admin/projects/{id}`

---

## 三、Article 模块（博客）

### 3.1 文章列表（前台）

- **GET** `/api/articles`
- **Query 参数**：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| current | int | 否 | 页码，默认 1 |
| size | int | 否 | 每页大小，默认 10 |
| category | string | 否 | Frontend / Backend / AI / MiniProgram |
| tag | string | 否 | 标签筛选 |
| keyword | string | 否 | 关键词（标题 / 摘要 / 标签） |

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "Vue3 组合式 API 实践",
        "slug": "vue3-composition-api",
        "summary": "...",
        "cover": "https://...",
        "category": "Frontend",
        "tags": ["Vue3", "TypeScript"],
        "viewCount": 1024,
        "readingTime": 8,
        "createTime": "2026-08-18 10:00:00"
      }
    ],
    "total": 20,
    "current": 1,
    "size": 10
  }
}
```

### 3.2 文章详情（前台）

- **GET** `/api/articles/{idOrSlug}`
- **路径参数**：`idOrSlug` 支持数字 ID 或 `slug`
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "id": 1,
    "title": "Vue3 组合式 API 实践",
    "slug": "vue3-composition-api",
    "summary": "...",
    "content": "# 正文 Markdown ...",
    "cover": "https://...",
    "category": "Frontend",
    "tags": ["Vue3", "TypeScript"],
    "viewCount": 1024,
    "readingTime": 8,
    "aiSummary": "本文讲解了...",
    "createTime": "2026-08-18 10:00:00",
    "updateTime": "2026-08-18 10:00:00"
  }
}
```

> 详情接口会 +1 浏览量（Redis 计数，定时持久化）。

### 3.3 发布文章（管理端）

- **POST** `/api/admin/articles`
- **请求体**：

```json
{
  "title": "Vue3 组合式 API 实践",
  "slug": "vue3-composition-api",
  "summary": "...",
  "content": "# Markdown 正文",
  "cover": "https://...",
  "category": "Frontend",
  "tags": ["Vue3", "TypeScript"],
  "top": 0,
  "sort": 0,
  "status": 1
}
```

### 3.4 编辑 / 删除文章（管理端）

- **PUT** `/api/admin/articles/{id}`
- **DELETE** `/api/admin/articles/{id}`

---

## 四、AI 模块（核心差异化 · 访问者可用）

> **P2 范围内只有「AI 个人助手」这一个接口。**
> 原 4.2「AI 文章摘要」、4.3「AI 自动标签」已随 `Task-D016` **取消**，接口不再实现（见本章 4.2 / 4.3）。
> `POST /api/ai/chat` 是**公开接口**：访问者无需登录、无需注册、不带 `Authorization` 即可调用，防滥用完全依赖 IP 限流与额度控制。

### 4.0 AI 模块公共约定

| 项 | 约定 |
| --- | --- |
| 鉴权 | **无**。`/api/ai/**` 不在 `AuthInterceptor` 拦截范围（拦截器只覆盖 `/api/admin/**`） |
| 错误返回 | HTTP 一律 **200**，错误码放 body（与全站一致）；**但成功响应是 SSE 流，不是 JSON** |
| 成功响应类型 | `Content-Type: text/event-stream;charset=UTF-8` |
| 前置校验 | 限流 / 长度 / 额度校验全部在**开流之前**完成，失败直接返回 JSON，不进 SSE |
| LLM 故障 | 不返回错误码，改为在 SSE 内输出兜底话术 + `[DONE]`（访客侧永远有内容） |
| 语料范围 | 只检索 `profile` / `project(status=1)` / `article(status=1)`；`message` / `admin` / `ai_chat_log` 永不进入 Prompt |

### 4.1 AI 个人助手对话（SSE 流式 · 公开）

- **POST** `/api/ai/chat`
- **权限**：公开（无需登录；带 IP 频次 + 日配额 + 全站日预算三重限制）
- **请求头**：

```
Content-Type: application/json
Accept: text/event-stream
（无需 Authorization）
```

- **请求体**：

```json
{
  "question": "他做过哪些 AI 项目？",
  "sessionId": "3f2a1c8e-6b1d-4f2a-9c33-2b7d5e8a1f04"
}
```

| 字段 | 类型 | 必填 | 约束 | 说明 |
| --- | --- | --- | --- | --- |
| `question` | string | 是 | 去空格后 **1~200 字**，剥离控制字符 | 访客问题 |
| `sessionId` | string | 否 | 正则 `^[0-9a-fA-F-]{16,64}$` | 匿名会话 ID；缺失 / 非法时服务端重新生成并在**首帧**回传 |

- **成功响应头**：

```
Content-Type: text/event-stream;charset=UTF-8
Cache-Control: no-cache
Connection: keep-alive
X-Accel-Buffering: no
```

- **SSE 帧序列**（严格按序）：

```
data: {"sessionId":"3f2a1c8e-6b1d-4f2a-9c33-2b7d5e8a1f04"}

data: {"content":"我做过的 AI"}

data: {"content":" 项目主要有"}

data: {"content":" AI 聊天助手、AI 社交小程序..."}

data: {"references":[{"type":"project","id":1,"title":"AI 聊天助手"},{"type":"article","id":7,"title":"RAG 落地实践"}]}

data: [DONE]
```

- **帧说明**：

| 帧 | 出现次数 | 载荷 | 说明 |
| --- | --- | --- | --- |
| `sessionId` | 1（首帧，可选） | `{"sessionId":"..."}` | 仅在服务端新建或纠正会话时下发 |
| `content` | 0~N | `{"content":"增量文本"}` | **纯文本增量**，非完整句子；可能为空字符串（跳过即可） |
| `references` | 0~1 | `{"references":[...]}` | 在正文输出**结束后**下发；无命中资料时不下发 |
| `[DONE]` | 1（末帧） | 字面量 `[DONE]` | 结束标记，收到后关闭连接 |

- **`references` 子结构**：

```json
{
  "type": "project",     // project | article
  "id": 1,               // project 用 id，article 用 id
  "slug": "rag-llm-in-practice",  // 仅 article 返回，前端优先用 slug 跳转
  "title": "AI 聊天助手"
}
```

> 前端跳转规则：`type=project` → `/projects/{id}`；`type=article` → `/blog/{slug}`（`slug` 缺失时退化为 `/blog/{id}`）。

- **心跳**：连接空闲时每 **15 秒** 发送一行注释帧 `: ping`，防止代理层超时断连。客户端解析时**必须忽略**以 `:` 开头的帧。

- **错误响应**（HTTP 200 + JSON，不开 SSE）：

| code | 触发条件 | message 示例 | data |
| --- | --- | --- | --- |
| `400` | `question` 为空 / 超过 200 字 | `question: 问题不能为空` | `null` |
| `42902` | 同一 IP 5 秒内重复提问（Redis `ai:chat:lock:{ip}`） | `提问太快了，请 5 秒后再试` | `{"retryAfter":5}` |
| `42903` | 单 IP 当日 30 次用完（`ai:chat:quota:{ip}:{date}`）或全站当日 500 次用完（`ai:chat:budget:{date}`） | `今天的提问次数用完了` / `AI 助手今日额度已用完` | `null` |

```json
{ "code": 42902, "message": "提问太快了，请 5 秒后再试", "data": { "retryAfter": 5 } }
```

- **限流与额度设计**：

| 层级 | Redis Key | 规则 | 超限码 |
| --- | --- | --- | --- |
| L1 频次 | `ai:chat:lock:{ip}` | `SET NX EX 5`，5 秒 1 次 | `42902` |
| L2 单 IP 日配额 | `ai:chat:quota:{ip}:{date}` | `INCR`，上限 30，`EXPIREAT` 次日 0 点 | `42903` |
| L3 全站日预算 | `ai:chat:budget:{date}` | `INCR`，上限 500，`EXPIREAT` 次日 0 点 | `42903` |
| L4 入参长度 | — | `1 ≤ question ≤ 200` | `400` |

> **降级**：Redis 不可用时跳过 L1~L3 并打 `WARN` 日志，功能继续可用（限额失效优于整体不可用）。LLM 调用同时受单次成本约束：输入上下文 ≤ 2500 字、输出 ≤ 300 token。
>
> **可用性**（Task-E023）：Redis 已升级为 Sentinel 主从（1 主 2 从 + 2 哨兵），客户端切 Lettuce Sentinel 模式自动跟随 `+switch-master`，主节点故障时后端**无需重启**即可继续服务。故障转移判定 + 提升 + 拓扑刷新存在**秒级窗口**（判下线 5s，实测整体 ≤30s），该窗口内写类请求（会话上下文写入、限流计数）可能失败或退化为降级放行，读请求由从节点承接基本不受影响。

- **调用示例**：

```bash
curl -N -X POST http://localhost:8080/api/ai/chat \
  -H "Content-Type: application/json" \
  -H "Accept: text/event-stream" \
  -d '{"question":"他做过哪些 AI 项目？"}'
```

- **实现要点**：请求进入 → 前置校验（L1→L2→L3→长度）→ `RagService` 按关键词路由检索（profile 整篇 / project top5 / article top3，总预算 ≤ 2500 字）→ 零命中则不调 LLM 直接流式回「这个暂时没有提到」→ 否则拼 Prompt（System 硬规则 + 资料 + 最近 3 轮历史）→ LLM 流式输出 → `SseEmitter` 逐帧推送 → `references` → `[DONE]`。

- **前端消费注意**：

1. 用 `fetch` + `ReadableStream`，不要用 `EventSource`（本项目是 POST + JSON body，`EventSource` 只支持 GET）。
2. 按 `\n\n` 切帧 → 剥掉 `data: ` 前缀 → 跳过 `:` 开头的心跳帧 → `JSON.parse`。
3. `Content-Type` 分流：返回 `application/json` 说明是业务错误，按 `{code, message}` 处理（本项目其它接口的 `unwrap()` 习惯在此同样适用）。
4. 用 `AbortController` 支撑「停止生成」；中断后立即释放连接，服务端须同步中断上游 LLM 读取。
5. 输出渲染走 `markdown-it({ html: false })`，**禁止**把增量直接 `v-html`。

### 4.1.1 通用流式对话（SSE 流式 · 公开）

> **新增（2026-12-01）**。定位是**模型输出直通通道**：默认不套「小小袁」人设、不做 RAG 检索、不把零命中改写成兜底话术，供任何用户界面（不限于访客面板）直接接入；需要人设与资料的场景显式传 `useProfileContext: true`。实现类 `AiStreamController`。

- **POST** `/api/ai/stream`
- **认证**：无需 `Authorization`（`WebConfig` 仅拦截 `/api/admin/**`）
- **Content-Type**：`application/json`
- **响应**：成功 `text/event-stream;charset=UTF-8`；前置校验失败 HTTP 200 + `application/json` 业务码

**请求体**（三选一，`messages` 优先）：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `messages` | `{role, content}[]` | 否 | 推荐。完整对话，服务端无状态；`role` 只接受 `system` / `user` / `assistant`，其余丢弃；未带 `system` 时自动补默认人设 |
| `question` | string | 否 | 退化用法：只有一句提问时可直接传，等价于单条 `user` 消息 |
| `sessionId` | string | 否 | 会话标识；不传或非法（非 16–64 位十六进制）时服务端生成 UUID |
| `useProfileContext` | boolean | 否 | 默认 `false` = 纯直通。`true` 时用最近一条 `user` 提问做 RAG 检索，命中则以「小小袁」人设 + 站点资料作为 system，并在正文后补 `references` 帧；零命中仍照常回答（**不**改成「暂时没有提到」兜底话术）。站点内 AI 面板传 `true` |

**入参上限**：消息最多 20 条（超出部分丢弃）、单条正文超过 2000 字自动截断；归一化后没有任何有效消息（全为空、role 全部非法）才返回 `code:400`，即超长不会报错而是静默裁剪。

**SSE 帧序列**（与 `/api/ai/chat` 完全一致，前端可复用同一套解析器）：

```
data:{"sessionId":"<id>"}        首帧
data:{"content":"增量文本"}      按模型输出逐帧推送
data:{"references":[...]}        仅 useProfileContext=true 且检索命中时下发
data:{"error":"...","code":x}    流内异常
data:[DONE]                      结束
: ping                           每 15s 心跳（注释帧，前端忽略）
```

**与 `/api/ai/chat` 的差异**：

| 维度 | `/api/ai/chat` | `/api/ai/stream` |
| --- | --- | --- |
| 用途 | 站点访客的「小小袁」分身 | 通用模型输出通道 |
| Prompt | 固定人设 + RAG 资料 | 调用方自带 `messages` |
| 多轮上下文 | 服务端 Redis 归档（保留 3 轮） | 无状态，由调用方带全 |
| 零命中 | 不改写：`useProfileContext=true` 时不注入资料、照常调模型；`false` 时无检索环节 | 改写为固定兜底话术 |
| 模型故障 | 原样返回 `error` 帧，界面可区分「模型没答」与「链路断了」 | 同样返回 `error` 帧 |
| 限流 | L1 5 秒 / IP 日 200 / 全站日 500 | L1 2 秒 / IP 日 200 / 全站日 500（与前者共享全站预算） |

**错误码**（HTTP 200 + JSON，不开流）：

| code | 含义 |
| --- | --- |
| 400 | `messages` / `question` 为空、超长、消息条数超限 |
| 42902 | 提问太快（同一 IP 2 秒内重复请求） |
| 42903 | IP 日额度或全站日预算用尽 |
| 503 | 服务端未配置模型密钥，接口不可用 |

**流内错误帧**：`{"error":"模型响应超时，请稍后重试","code":50302}` 等；出现即终结，其后仍会补一个 `[DONE]`。

**调用示例**：

```bash
# 纯直通
curl -N -X POST http://localhost:8082/api/ai/stream \
  -H 'Content-Type: application/json' \
  -d '{"messages":[{"role":"user","content":"用一句话说明什么是 SSE"}]}'

# 站点面板用法：注入人设与资料，末帧带 references
curl -N -X POST http://localhost:8082/api/ai/stream \
  -H 'Content-Type: application/json' \
  -d '{"messages":[{"role":"user","content":"他做过哪些 AI 项目？"}],"useProfileContext":true}'
```

**前端消费**：`frontend/src/features/ai/api/ai.ts` 导出 `streamChatRaw({ messages, sessionId, useProfileContext, signal, onSessionId, onDelta, onReferences, onError, onDone })`；`AiChatPanel.vue` 已切到该通道，并由 `historyBefore()` 组装最近 3 轮上下文；`sse.ts` 的 `StreamChatHandlers` 新增 `onError` 回调解析 `error` / `code` 帧。

**Nginx**：`location ~ ^/api/ai/(chat|stream)$` 统一关闭 `proxy_buffering` / `proxy_cache`，`proxy_read_timeout 300s`，并加 `X-Accel-Buffering: no`——否则流式会被缓冲成「整段一次性出现」。

### 4.2 ~~AI 文章摘要生成~~（❌ 已取消）

> **状态：取消（2026-11-04）**。原设计 `POST /api/admin/ai/summary` + `AiService.summarize()` + 发布/编辑时自动调用，**均不再实现**。
> 替代方案：`article.ai_summary` 字段保留，由作者在后台编辑器手填；留空则前台文章详情页不展示 AI 摘要区块。

### 4.3 ~~AI 自动标签~~（❌ 已取消）

> **状态：取消（2026-11-04）**。原设计 `POST /api/admin/ai/tags` + `AiService.tag()` + 自动写回 `article.tags`，**均不再实现**。
> 替代方案：`article.tags` 字段保留，由作者在后台编辑器手填（逗号分隔），博客标签筛选逻辑不受影响。

---

## 五、Message 模块（留言）

> **Task-C010 已实现**（2026-10-30）。`message` 表沿用 `db/migration/V1__baseline.sql` 既有建表，无需改 DDL。

### 5.1 提交留言（公开）

- **POST** `/api/messages`
- **请求体**：

```json
{
  "nickname": "访客",
  "email": "可选",
  "content": "留言内容",
  "targetType": "home",
  "targetId": null
}
```

- **字段约束**：
  - `nickname`：必填，最长 30 字符
  - `content`：必填，最长 500 字符
  - `email`：可选，**需符合邮箱格式**，最长 100 字符
  - `targetType`：必填，只能是 `home` / `article`
  - `targetId`：`targetType=article` 时**必填**（文章 ID）；`home` 时忽略

- **限制**：同一 IP 60 秒内最多 1 条（Redis ZSET 滑动窗口，key = `message:rate:{ip}`）。超限返回业务码 `429`，Redis 不可用时降级放行。

- **响应**（返回完整留言实体，便于前端乐观更新时直接使用服务端权威 `createTime`）：

```json
{
  "code": 200,
  "message": "留言成功",
  "data": {
    "id": 1,
    "nickname": "访客",
    "email": null,
    "content": "留言内容",
    "targetType": "home",
    "targetId": null,
    "ip": null,
    "status": 1,
    "createTime": "2026-10-30 10:54:27"
  }
}
```

### 5.2 留言列表（前台展示已通过的）

- **GET** `/api/messages`
- **Query**：`targetType` / `targetId` / `current` / `size`
- **返回**：只含 `status=1` 的留言；**`email` / `ip` 一律为 null**（反垃圾信息不对外暴露）

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "records": [
      {
        "id": 1,
        "nickname": "访客",
        "content": "留言内容",
        "targetType": "home",
        "targetId": null,
        "status": 1,
        "createTime": "2026-10-30 10:54:27"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 20
  }
}
```

### 5.3 留言管理（管理端）

- **GET** `/api/admin/messages`：全部留言（含隐藏）
  - **Query**：`targetType` / `targetId` / `status`（0隐藏 / 1显示）/ `keyword`（昵称或内容模糊匹配）/ `current` / `size`
  - **返回**：含 `email` / `ip`（管理端可见）
- **PUT** `/api/admin/messages/{id}/status?status=0|1`：显示 / 隐藏
  - `status=0` 隐藏、`status=1` 显示；传其它值返回业务码 `400`
  - 留言不存在返回业务码 `404`

> **遗留 R5**：`DELETE /api/admin/messages/{id}`（物理删除）尚未实现，垃圾留言目前只能「隐藏」。见 [FUNCTION_REQUIREMENTS.md](file:///d:/项目/AI-Tech-Community/docs/FUNCTION_REQUIREMENTS.md) Task-C010 遗留表。

> ⚠️ **业务错误约定**：本项目所有业务错误都返回 **HTTP 200**，错误码在 body 的 `code` 字段（如 `400` / `401` / `404` / `429`）。前端新增 API 调用时**必须**检查 `code !== 200` 并转 reject，否则业务错误会被静默当成成功。参考 [message.ts](file:///d:/项目/AI-Tech-Community/frontend/src/shared/api/message.ts) 的 `unwrap()`。

---

## 五-A、Stats 模块（访问统计）

> **Task-C011 已实现**（2026-10-30）。纯 Redis 方案，无需新增数据表。

### 5-A.1 上报页面访问（公开）

- **POST** `/api/stats/pv`
- **请求体**：

```json
{ "path": "/blog/vue3-composition-api" }
```

- **字段约束**：
  - `path`：必填，最长 200 字符

- **服务端归一化规则**（写入统计前自动处理）：
  - 剥离 query string 与 hash（`/blog?page=2` → `/blog`）
  - 去掉末尾斜杠（`/blog/` → `/blog`，根路径保留 `/`）
  - `/admin/**` 路径**直接忽略**，不计入前台统计（作者自己的后台浏览不算访客）
  - 超长路径截断至 200 字符

- **计数逻辑**：
  - **PV**：`pv:counter:{date}` INCR，每次上报 +1
  - **UV**：按 IP 去重 —— 每 IP 一个标记 key `pv:uv:{date}:{ip}`（TTL 86400），首次访问时 SADD 进当日集合 `pv:uvset:{date}`
  - **页面维度**：`pv:page:{date}:{path}` INCR + `pv:page:uvset:{date}:{path}` 集合

- **响应**（返回上报后的当日累计值，便于自测）：

```json
{
  "code": 200,
  "message": "ok",
  "data": { "date": "2026-10-30", "pv": 12, "uv": 5 }
}
```

> Redis 不可用时降级：记录日志并返回 `pv=0 / uv=0`，不影响前台页面渲染。

### 5-A.2 访问统计概览（管理端）

- **GET** `/api/admin/stats/overview`
- **权限**：管理端（`Authorization: Bearer <token>`），未登录返回业务码 `401`
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "date": "2026-10-30",
    "todayPv": 66,
    "todayUv": 8,
    "yesterdayPv": 0,
    "yesterdayUv": 0,
    "trend": [
      { "date": "2026-10-24", "pv": 0, "uv": 0 },
      { "date": "2026-10-30", "pv": 66, "uv": 8 }
    ],
    "topPages": [
      { "path": "/", "pv": 16, "uv": 2 },
      { "path": "/blog", "pv": 15, "uv": 3 }
    ]
  }
}
```

- `trend`：固定返回**近 7 日**（从早到晚），供 Dashboard 画柱状图
- `topPages`：当日页面访问分布，按 PV 倒序，最多 10 条

---

## 六、Admin 模块（管理端认证）

> 前台访客无需登录，此模块只用于作者本人维护内容。

### 6.1 登录

- **POST** `/api/auth/login`
- **请求体**：

```json
{ "username": "admin", "password": "admin123" }
```

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "admin": { "id": 1, "username": "admin", "nickname": "袁正宇" }
  }
}
```

### 6.2 退出

- **POST** `/api/auth/logout`
- **Header**：`Authorization: Bearer <token>`

### 6.3 修改管理端密码

- **PUT** `/api/admin/auth/password`
- **请求体**：

```json
{ "oldPassword": "admin123", "newPassword": "newStrongPwd!" }
```

### 6.4 LLM 配置读取（管理端）

- **GET** `/api/admin/llm/config`
- **Header**：`Authorization: Bearer <token>`
- **响应**（key 永远脱敏，不回显明文）：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "enabled": true,
    "apiKeyConfigured": true,
    "apiKeyMasked": "sk-***",
    "apiKeySource": "db",
    "baseUrl": "https://dashscope.aliyuncs.com/compatible-mode/v1",
    "model": "qwen-plus",
    "temperature": 0.5,
    "connectTimeout": 5,
    "firstTokenTimeout": 30,
    "timeout": 60,
    "updatedAt": "2026-11-07 10:40:00",
    "available": true
  }
}
```

- `apiKeySource`：`db`（管理端注入）/ `env`（环境变量兜底）/ `none`（未配置）
- `available`：`enabled && 有 key`，为 `false` 时 AI 助手走兜底话术

### 6.5 LLM 配置保存（管理端）

- **PUT** `/api/admin/llm/config`
- **Header**：`Authorization: Bearer <token>`
- **请求体**（全部可选，只提交存在字段）：

```json
{
  "enabled": true,
  "apiKey": "sk-xxxxxxxx",
  "clearApiKey": false,
  "baseUrl": "https://dashscope.aliyuncs.com/compatible-mode/v1",
  "model": "qwen-plus",
  "temperature": 0.5
}
```

- `apiKey` 留空 = 不修改；`clearApiKey: true` = 清空已存 key
- key 落库前 AES-256-GCM 加密（`enc:v1:` 前缀），保存后立即 reload，**无需重启**
- 校验：`temperature` ∈ [0, 2]；key 为 8~200 位可见 ASCII
- 响应体同 6.4

### 6.6 LLM 连通性自测（管理端）

- **POST** `/api/admin/llm/test`
- **Header**：`Authorization: Bearer <token>`
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": { "ok": true, "model": "qwen-plus", "baseUrl": "https://...", "elapsedMs": 1320, "message": "上游返回正常" }
}
```

---

## 七、Upload 模块（图片本地磁盘存储 · 已实现）

> 设计原则：**不使用任何云 OSS**。图片存在服务器本地磁盘的项目根 `./uploads` 目录，
> 通过 docker compose bind mount 进容器（`backend` 的**每个副本**读写 `/app/uploads`（N 个副本共用同一份宿主机目录，数据结构天然一致）、
> `tc-frontend` 只读 `/usr/share/nginx/uploads`），容器重建不丢图。
> 数据库只存 `/uploads/yyyy/MM/{uuid}.{ext}` 这个**相对路径**，不存绝对路径、不存带域名的完整 URL。
> 图片读取不经过后端：生产由 Nginx `location /uploads/` 静态直出，本地 dev 由 Vite 代理到后端 8080。

### 7.1 上传图片（管理端）

- **POST** `/api/admin/upload/image`
- **鉴权**：`Authorization: Bearer <token>`（`/api/admin/**` 由 `AuthInterceptor` 拦截）
- **请求**：`multipart/form-data`，字段名 `file`
- **限制**：
  - 扩展名白名单 `jpg / jpeg / png / webp / gif`，**禁止 svg**（可内嵌脚本，直出即存储型 XSS）
  - 文件魔数校验，且必须与扩展名同族（`.png` 里塞 jpeg/html 会被拒绝）
  - 单文件 ≤ 5MB
- **落盘**：`{UPLOAD_DIR}/yyyy/MM/{uuid32}.{ext}`，文件名用 UUID，不保留原始文件名
- **响应**：

```json
{
  "code": 200,
  "message": "上传成功",
  "data": {
    "url": "/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png",
    "path": "/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png",
    "name": "b978732b85b44604b5c12a6f991411aa.png",
    "originalName": "hero.png",
    "size": 13057,
    "sizeText": "12.8 KB",
    "detectedType": "png"
  },
  "ts": 1794506413884
}
```

- **失败示例**：

| 场景 | code | message |
| --- | --- | --- |
| 空文件 | 400 | 上传文件为空 |
| 5MB 以上（≤6MB 进得来） | 400 | 图片大小不能超过 5.00 MB |
| 超过 multipart 上限（>6MB） | 400 | 图片大小超过限制（单文件最大 5MB） |
| 传 svg / 非白名单扩展名 | 400 | 不支持的图片格式 .svg，仅支持 jpg/jpeg/png/webp/gif（svg 已禁用） |
| 内容与扩展名不符 | 400 | 扩展名 .png 与真实内容（jpeg）不一致，已拒绝保存 |
| 内容不是图片 | 400 | 文件内容不是受支持的图片格式（魔数校验未通过） |
| 未带 token | 401 | 未登录或登录已过期 |

### 7.2 图片列表（管理端）

- **GET** `/api/admin/upload/list`
- **鉴权**：同上
- **说明**：**直接扫描磁盘**，不查库，因此用户手工拷进 `uploads` 目录的文件也会被列出
- **参数**：

| 参数 | 必填 | 默认 | 说明 |
| --- | --- | --- | --- |
| `current` | 否 | 1 | 页码 |
| `size` | 否 | 20 | 每页条数，上限 200 |
| `dir` | 否 | 空（根目录） | 子目录，如 `2026/11` |
| `recursive` | 否 | `true` | 是否递归子目录；只列某一层时传 `false` |
| `keyword` | 否 | 空 | 文件名关键词，不区分大小写 |

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": {
    "records": [
      {
        "name": "b978732b85b44604b5c12a6f991411aa.png",
        "path": "/uploads/2026/11/b978732b85b44604b5c12a6f991411aa.png",
        "dir": "2026/11",
        "size": 13057,
        "sizeText": "12.8 KB",
        "lastModified": "2026-11-13 02:00:14"
      }
    ],
    "total": 2,
    "size": 10,
    "current": 1,
    "pages": 1
  },
  "ts": 1794504827045
}
```

- 按 `lastModified` 倒序，刚手工拷入的文件直接出现在第一页；隐藏文件与非白名单扩展名不返回
- `dir` 不存在返回 `404`：`目录不存在：2099/01`

### 7.3 删除图片（管理端）

- **DELETE** `/api/admin/upload/file?path={相对路径}`
- **鉴权**：同上
- **`path` 取值**：`/uploads/2026/11/x.png` 或 `2026/11/x.png` 均可（带不带 `/uploads/` 前缀都接受）
- **引用检查**：删除前检查 `profile.avatar`、`project.cover`、`project.gallery`（JSON 数组）、`article.cover`，
  命中任一即拒绝，需先在管理端解除引用
- **响应**：

```json
{ "code": 200, "message": "已删除", "data": null, "ts": 1794506437395 }
```

- **失败示例**：

| 场景 | code | message |
| --- | --- | --- |
| 仍被引用 | 409 | 该图片仍被引用，无法删除：项目封面/截图 project.cover 或 project.gallery；请先在管理端解除引用 |
| 文件不存在 | 404 | 文件不存在：/uploads/2026/11/nope.png |
| 含 `..` 片段 | 400 | 非法路径片段：/uploads/../../etc/passwd |
| 传绝对路径 | 400 | 只接受相对路径，不接受绝对路径：D:/x.png |
| 传完整 URL | 400 | 只接受相对路径，不接受完整 URL：http://evil.com/a.png |

> 所有接收路径的接口（7.2 的 `dir`、7.3 的 `path`）都会把最终绝对路径 `normalize` 后校验是否仍在
> `UPLOAD_DIR` 内，防止目录穿越；并且显式拒绝 `..` / `.` 片段、盘符与 scheme，不依赖 `startsWith` 兜底。

### 7.4 图片访问（不分权限）

- **GET** `/uploads/yyyy/MM/{uuid}.{ext}`
- 生产：Nginx `location /uploads/` 静态直出，`alias /usr/share/nginx/uploads/`，
  带 `Cache-Control: public, max-age=2592000` 与 `X-Content-Type-Options: nosniff`，`try_files $uri =404`
- 本地 dev：`vite.config.ts` 把 `/uploads` 代理到 `http://127.0.0.1:8080`，由后端静态映射直出

### 7.5 前端接入（管理页 · 2026-11-13，路径已随 P1-⑧ 目录语义化更新为 2026-11-18 结构）

| 层 | 文件 | 职责 |
| --- | --- | --- |
| api 封装 | `frontend/src/admin/api/upload.ts` | `uploadImage(file)` → 7.1；`fetchUploadFiles(query)` → 7.2；`deleteUploadFile(path)` → 7.3 |
| 选图弹窗 | `frontend/src/admin/components/MediaLibraryDialog.vue` | 浏览 / 搜索 / 分页 / 多选 / 当场上传 / 删除；被引用时原样展示 409 中文原因；空状态提示可当场上传或把图片拷入 `uploads/` |
| 单图字段 | `frontend/src/admin/components/ImageField.vue` | 预览 + 「从媒体库选择」+ 手填 URL（兼容外链）+ 清除 |
| 多图字段 | `frontend/src/admin/components/GalleryField.vue` | 缩略图顺序展示、上移 / 下移 / 移除、手填 URL 追加、多选去重 |
| 前台图片 | `frontend/src/shared/components/AppImage.vue` | src 归一化 + 空值占位 + `@error` 兜底 + 「可在管理后台上传」提示 |

| 入口 | 页面 | 写入字段 | 接口 |
| --- | --- | --- | --- |
| 个人资料头像 | `/admin/profile`（`AdminProfileView.vue`） | `profile.avatar` | `PUT /api/admin/profile/avatar`（§1.3） |
| 项目封面 | `/admin/projects/new`、`/admin/projects/:id/edit` | `project.cover` | `POST/PUT /api/admin/projects`（§2.3 / §2.4） |
| 项目 Gallery | 同上 | `project.gallery: string[]` | 同上（表单内 `gallery` 由字符串改为数组） |
| 文章封面 | `/admin/articles/new`、`/admin/articles/:id/edit` | `article.cover` | `POST/PUT /api/admin/articles`（§3.3 / §3.4） |

> 图片路径一律以 `/uploads/yyyy/MM/{uuid}.{ext}` 相对路径入库；手填 URL 输入框保留，外链图仅在 `http://` / `https://` 前缀下才归一化放行。

---

## 八、错误码定义

| 状态码 | 含义 |
| --- | --- |
| 200 | 成功 |
| 400 | 参数错误 |
| 401 | 未登录 / Token 失效 |
| 403 | 无权限 |
| 404 | 资源不存在 |
| 429 | 频次超限（留言 / AI 聊天） |
| 500 | 服务器内部错误 |

| 业务码 | 含义 |
| --- | --- |
| 40001 | 用户名或密码错误 |
| 40101 | Token 无效 |
| 40301 | 无权操作 |
| 40401 | 项目不存在 |
| 40402 | 文章不存在 |
| 42901 | 留言过于频繁 |
| 42902 | AI 助手提问过于频繁（同一 IP 5 秒内 1 次） |
| 42903 | AI 助手额度用完（单 IP 当日 30 次 / 全站当日 500 次） |
| 50001 | 系统异常 |

> 说明：`429` 及 `4290x` 业务码均为**防滥用限制**，全部返回 HTTP 200 + body 业务码。AI 模块的 LLM 侧故障（缺 Key / 上游 401 / 429 / 5xx / 超时）**不产生错误码**，改为在 SSE 流内输出兜底话术，避免访客看到报错。

---

## 九、附录：完整接口清单

| 模块 | 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| Profile | GET | /api/profile | 公开 | 获取个人信息 |
| Profile | PUT | /api/admin/profile | 管理端 | 🚧 **未实现**（见 § 1.2） |
| Project | GET | /api/projects | 公开 | 项目列表 |
| Project | GET | /api/projects/{id} | 公开 | 项目详情 |
| Project | POST | /api/admin/projects | 管理端 | 新增项目 |
| Project | PUT | /api/admin/projects/{id} | 管理端 | 编辑项目 |
| Project | DELETE | /api/admin/projects/{id} | 管理端 | 删除项目 |
| Article | GET | /api/articles | 公开 | 文章列表 |
| Article | GET | /api/articles/{idOrSlug} | 公开 | 文章详情 |
| Article | POST | /api/admin/articles | 管理端 | 发布文章 |
| Article | PUT | /api/admin/articles/{id} | 管理端 | 编辑文章 |
| Article | DELETE | /api/admin/articles/{id} | 管理端 | 删除文章 |
| AI | POST | /api/ai/chat | **公开（无需登录）/ SSE** | AI 个人助手（P2 唯一交付项） |
| AI | POST | /api/ai/stream | **公开（无需登录）/ SSE** | 通用流式对话：模型输出直通，供任意界面接入（§ 4.1.1） |
| Message | POST | /api/messages | 公开 | 提交留言 |
| Message | GET | /api/messages | 公开 | 留言列表（仅 status=1） |
| Message | GET | /api/admin/messages | 管理端 | 全部留言 |
| Message | PUT | /api/admin/messages/{id}/status | 管理端 | 显示 / 隐藏 |
| Message | DELETE | /api/admin/messages/{id} | 管理端 | 🚧 **未实现**（遗留 R5，见 § 5.3） |
| Stats | POST | /api/stats/pv | 公开 | 上报页面访问（PV +1 / UV 按 IP 去重） |
| Stats | GET | /api/admin/stats/overview | 管理端 | 访问统计概览（当日 / 昨日、7 日趋势、页面分布） |
| Auth | POST | /api/auth/login | 公开 | 登录 |
| Auth | POST | /api/auth/logout | 管理端 | 退出 |
| Auth | PUT | /api/admin/auth/password | 管理端 | 改密码 |
| Upload | POST | /api/admin/upload/image | 管理端 | 上传单图（本地磁盘，返回 `/uploads/yyyy/MM/{uuid}.{ext}`） |
| Upload | GET | /api/admin/upload/list | 管理端 | 图片列表（扫盘，含手工拷入文件，支持子目录与分页） |
| Upload | DELETE | /api/admin/upload/file | 管理端 | 删除图片（被 avatar/cover/gallery 引用时 409 拒绝） |

> 标注 🚧 的为**设计稿、尚未实现**的接口，调用会返回 404。
>
> **已移除（取消实现）**：`POST /api/admin/ai/summary`、`POST /api/admin/ai/tags` —— 随 `Task-D016` 取消，接口不再存在，调用会返回 404；`article.ai_summary` / `article.tags` 字段保留但改由作者在后台编辑器手填。
> 完整的「已实现 / 未实现」对照以 [CURRENT_STATUS.md](file:///d:/项目/AI-Tech-Community/docs/CURRENT_STATUS.md) 为准。
*（内容由AI生成，仅供参考）*
