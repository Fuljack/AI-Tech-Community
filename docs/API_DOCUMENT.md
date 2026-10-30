# 接口文档（AI 增强型个人开发者主页）

> **Base URL**：`http://localhost:8080`
> **统一前缀**：`/api`
> **认证方式**：`/api/admin/**` 与 `/api/ai/chat` 写操作需 Header 携带 `Authorization: Bearer <token>`，前台接口全部公开。
> **数据格式**：`application/json; charset=utf-8`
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
    "backendStack": ["Spring Boot", "SQLite", "Redis"],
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

## 四、AI 模块（核心差异化）

### 4.1 AI 个人助手对话（SSE 流式）

- **POST** `/api/ai/chat`
- **权限**：公开（带 IP 频次限制）
- **请求体**：

```json
{
  "question": "他做过哪些 AI 项目？",
  "sessionId": "可选,用于多轮上下文"
}
```

- **响应**：`text/event-stream`，逐段返回：

```
data: {"content":"我做过的 AI"}
data: {"content":" 项目主要有"}
data: {"content":" AI 聊天助手、AI 社交小程序..."}
data: {"references":[{"type":"project","id":1,"title":"AI 聊天助手"}]}
data: [DONE]
```

> **实现要点**：后端按关键词路由 → 检索 profile / project / article → 拼装 Prompt → LLM 流式输出。

### 4.2 AI 文章摘要生成（管理端）

- **POST** `/api/admin/ai/summary`
- **Header**：`Authorization: Bearer <token>`
- **请求体**：

```json
{ "articleId": 1 }
```

- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": { "summary": "本文讲解..." }
}
```

> 调用后写入 `article.ai_summary` 字段。

### 4.3 AI 自动标签（管理端）

- **POST** `/api/admin/ai/tags`
- **请求体**：`{ "articleId": 1 }`
- **响应**：

```json
{ "code": 200, "message": "ok", "data": ["Vue3", "TypeScript", "响应式"] }
```

---

## 五、Message 模块（留言）

> **Task-C010 已实现**（2026-10-30）。`message` 表沿用 init.sql 既有建表，无需改 DDL。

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

> ⚠️ **业务错误约定**：本项目所有业务错误都返回 **HTTP 200**，错误码在 body 的 `code` 字段（如 `400` / `401` / `404` / `429`）。前端新增 API 调用时**必须**检查 `code !== 200` 并转 reject，否则业务错误会被静默当成成功。参考 [message.ts](file:///d:/项目/AI-Tech-Community/frontend/src/api/message.ts) 的 `unwrap()`。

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

---

## 七、Upload 模块（可选）

### 7.1 上传图片（管理端）

- **POST** `/api/admin/upload/image`
- **请求**：`multipart/form-data`，字段名 `file`
- **响应**：

```json
{
  "code": 200,
  "message": "ok",
  "data": { "url": "https://cdn.example.com/xxx.png", "size": 102400 }
}
```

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
| 42902 | AI 接口频次超限 |
| 50001 | 系统异常 |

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
| AI | POST | /api/ai/chat | 公开（SSE） | AI 个人助手 |
| AI | POST | /api/admin/ai/summary | 管理端 | 文章摘要 |
| AI | POST | /api/admin/ai/tags | 管理端 | 文章标签 |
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
| Upload | POST | /api/admin/upload/image | 管理端 | 上传图片（🚧 未实现，后台编辑器暂用 URL 文本代替） |

> 标注 🚧 的为**设计稿、尚未实现**的接口，调用会返回 404。
> 完整的「已实现 / 未实现」对照以 [CURRENT_STATUS.md](file:///d:/项目/AI-Tech-Community/docs/CURRENT_STATUS.md) 为准。
