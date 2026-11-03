# 功能需求文档（AI 增强型个人开发者主页）

> **本文目的**：把"我要做一个网站"拆成 **模块 → 功能 → 任务 → 验收标准**，作为 AI coding 的任务清单。
>
> **阅读对象**：开发者本人 + Trae（AI 编程助手）。
>
> **协作方式**：对 Trae 说「执行 `FUNCTION_REQUIREMENTS.md` 中的 Task-xxx」，即可一次性领取任务。

---

## 一、文档定位

### 1.1 与其他文档关系

```
PROJECT_DESIGN.md           ← 整体设计（做什么 / 整体怎么设计）
FUNCTION_REQUIREMENTS.md ⭐  ← 本文档（拆功能 / 排任务）
  ├── DATABASE_DESIGN.md    ← 数据怎么存
  ├── API_DOCUMENT.md       ← 接口怎么定
  ├── TECH_STACK.md         ← 用什么技术
  └── PROBLEM_RESOLUTION.md ← 遇到问题怎么解决

开发顺序：
  PROJECT_DESIGN → FUNCTION_REQUIREMENTS → DATABASE → API → 开发 → PROBLEM_RESOLUTION
```

### 1.2 使用说明

- 每个 Task 都对应 **一次可执行的开发动作**，不应超过 1-2 小时。
- Task 状态用复选框 `[ ]` / `[x]`。
- **依赖关系**写在 Task 内部：「依赖 Task-xxx」。
- 完成一个 Task 后立即勾选，再向 Trae 领取下一个。

---

## 二、功能模块总览

| 编号 | 模块 | 优先级 | 说明 |
| --- | --- | --- | --- |
| M1 | 首页展示 | P0 | 个人介绍 + 技术能力 + 入口 |
| M2 | 个人介绍 | P0 | 关于我长文（Markdown） |
| M3 | 项目展示 | P0 | 项目列表 + 详情 + 筛选 |
| M4 | 博客文章 | P0 | 文章列表 + 详情 + Markdown 渲染 |
| M5 | 管理端认证 | P0 | JWT 登录 |
| M6 | AI 个人助手 | P2 | 基于 RAG 的对话式问答（SSE） |
| M7 | 搜索功能 | P1 | 项目 / 文章搜索 |
| M8 | 简历页 | P1 | 在线简历 + PDF 导出 |
| M9 | 留言板 | P1 | 访客留言 + IP 限流 |
| M10 | 访问统计 | P1 | PV/UV 计数 |
| M11 | 后台编辑器 | P1 | 文章 / 项目编辑 |
| M12 | 主题切换 | P2 | 暗色模式 |
| M13 | 性能优化 | P2 | 懒加载 / 路由分割 |
| M14 | 部署上线 | 发布 | Docker 一键启动 |

---

## 三、功能优先级

### 3.1 P0（必做 · 目标 = 完整可演示版本）

**完成标志**：打开网站 → 看到首页 → 点进项目 / 文章 → 管理端登录能进后台。

```
[x] Task-001  初始化前端工程
[x] Task-002  初始化后端工程
[x] Task-003  数据库初始化与种子数据
[x] Task-004  实现首页（M1）
[x] Task-005  实现个人介绍页（M2）
[x] Task-006  实现项目展示（M3）
[x] Task-007  实现博客模块（M4）
[x] Task-008  实现管理端登录（M5）
```

### 3.2 P1（增强 · 目标 = 体验完整）

```
[x] Task-009  简历页 + PDF 导出（M8）
[x] Task-010  留言板（M9）
[x] Task-011  访问统计（M10）
[x] Task-012  后台文章 / 项目编辑器（M11）
[x] Task-013  搜索功能（M7）
[x] Task-014  主题切换（M12）
```

### 3.3 P2（差异化 · 目标 = AI 亮点）

```
[ ] Task-015  LLM 接入
[ ] Task-016  AI 文章摘要 / 自动标签
[ ] Task-017  AI 个人助手 RAG + SSE（M6）
```

### 3.4 发布阶段

```
[ ] Task-018  Docker 一键部署（M14）
[ ] Task-019  写 README / 面试讲解稿
```

---

## 四、单个功能详细设计

> 每个功能都遵循同一模板：**功能描述 / 页面组成 / 数据来源 / 接口 / 验收标准 / 依赖**。

---

### F01 · 首页展示（M1 · P0）

#### 功能描述

访客打开网站第一眼看到的页面，承担「个人名片 + 全站入口」职责。

#### 页面组成

```
Home
├── Hero 区域           姓名 / 头衔 / 一句话简介 / 头像
├── 技术能力           前端 / 后端 / AI 三组技能标签
├── 亮点项目           后端 highlight=1 的项目卡片（最多 6 个）
├── 最新文章           后端按时间倒序文章（最多 4 个）
└── 联系方式           Email / GitHub / 站内留言板入口
```

#### 数据来源

| 数据 | 接口 |
| --- | --- |
| 个人信息 | `GET /api/profile` |
| 亮点项目 | `GET /api/projects?highlight=1&size=6` |
| 最新文章 | `GET /api/articles?size=4` |

> 数据可后续替换为后端读取，本期前端用 `useFetch` 拉取。

#### 接口

参见 `API_DOCUMENT.md` § 一、Profile、§ 二、Project、§ 三、Article。

#### 验收标准

- [ ] Hero 区显示姓名 / 头衔 / 简介
- [ ] 三组技能标签正确渲染
- [ ] 亮点项目卡片可点击跳详情
- [ ] 最新文章可点击跳文章详情
- [ ] 响应式：PC / 平板 / 手机均正常
- [ ] 浏览器控制台无 error / warning

#### 依赖

- Task-001（前端骨架）
- Task-003（数据库 + Profile 种子数据）

---

### F02 · 个人介绍页（M2 · P0）

#### 功能描述

`/about` 页面，渲染 `profile.about` Markdown 长文 + 技术能力卡片。

#### 页面组成

```
About
├── 头像 / 姓名 / 简介
├── 关注方向（focus 字段）
├── 三段式技能栈
│   ├── frontend_stack
│   ├── backend_stack
│   └── ai_stack
└── 关于我（Markdown 长文，markdown-it 渲染）
```

#### 数据来源

`GET /api/profile`

#### 验收标准

- [ ] Markdown 长文正确渲染
- [ ] 代码块有 Shiki 高亮
- [ ] 三组技能标签可视觉区分（颜色 / 图标）
- [ ] Markdown 渲染 XSS 安全（不执行 `<script>`）

#### 依赖

- Task-001（Markdown 渲染依赖）

---

### F03 · 项目展示（M3 · P0）

#### 功能描述

`/projects` + `/projects/:id`，列表页 + 详情页。

#### 页面组成

```
Projects（列表）
├── 顶部 Banner（标题 + 简介）
├── 分类筛选（Web / AI / MiniProgram / Tool / 全部）
└── 项目卡片网格

ProjectCard
├── 封面图
├── 标题
├── 副标题
├── 技术栈标签
└── hover 动效

ProjectDetail
├── 封面 / 标题 / 副标题
├── 技术栈可视化
├── 项目介绍（Markdown）
├── 截图 Gallery
└── 链接（GitHub / Demo / 博客）
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 加载列表 | `GET /api/projects?category=&page=&size=` |
| 加载详情 | `GET /api/projects/{id}` |

#### 验收标准

- [ ] 列表分页正常（滚动 / 分页器）
- [ ] 分类筛选生效
- [ ] 卡片点击跳详情
- [ ] 详情页 Markdown 介绍正确渲染
- [ ] 截图 Gallery 支持点击放大（可选）
- [ ] 链接可点击跳转新窗口

#### 依赖

- Task-002（后端 Project 接口）
- Task-001（前端路由）

---

### F04 · 博客模块（M4 · P0）

#### 功能描述

`/blog` + `/blog/:idOrSlug`。本项目最核心的内容模块。

#### 页面组成

```
Blog（列表）
├── 搜索框（关键字）
├── 分类筛选
├── 标签筛选
└── 文章卡片列表

ArticleCard
├── 封面
├── 标题
├── 摘要
├── 分类 / 标签
├── 发布时间 / 阅读时长
└── 浏览量

BlogDetail
├── 阅读进度条（顶部 fixed）
├── 文章头：封面 / 标题 / 元信息
├── 两栏布局
│   ├── 左侧：Markdown 正文（Shiki 高亮）
│   └── 右侧：TOC 目录（滚动联动高亮）
└── 文章尾部：上一篇 / 下一篇
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 列表 | `GET /api/articles?category=&tag=&keyword=&page=&size=` |
| 详情 | `GET /api/articles/{idOrSlug}` |
| 浏览量 +1 | 详情接口内部触发（Redis） |

#### Markdown 渲染管线

```
源内容 (article.content)
  ↓ front-matter 解析
  ↓ markdown-it 解析为 HTML
  ↓ Shiki 代码高亮
  ↓ 自定义插件：标题锚点 + TOC 生成
  ↓ Vue 渲染（v-html + DOMPurify 过滤）
```

#### 验收标准

- [ ] 列表筛选 / 搜索可用
- [ ] 详情页 Markdown 渲染正确（含表格 / 任务列表 / 代码块）
- [ ] 代码高亮（Shiki）
- [ ] TOC 自动生成，点击平滑滚动
- [ ] 阅读进度条 100% 触底
- [ ] 详情页 +1 浏览量（Redis）
- [ ] Markdown XSS 安全过滤

#### 依赖

- Task-001（markdown-it + Shiki 依赖）
- Task-002（Article 接口）

---

### F05 · 管理端登录（M5 · P0）

#### 功能描述

`/admin/login`。作者本人在后台维护内容时使用，访客不登录。

#### 页面组成

```
AdminLogin
├── Logo
├── 用户名输入
├── 密码输入
├── 登录按钮
└── 错误提示
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 登录 | `POST /api/auth/login` |
| 退出 | `POST /api/auth/logout` |

#### 验收标准

- [ ] 错误密码提示「用户名或密码错误」
- [ ] 成功后跳 `/admin/dashboard`
- [ ] Token 写入 Pinia `useAdminStore` + localStorage
- [ ] 路由守卫：未登录访问 `/admin/*` 拦截
- [ ] 拦截器：axios 请求带 `Authorization: Bearer <token>`
- [ ] 密码 BCrypt 校验

#### 依赖

- Task-002（Auth 模块 + JWT）
- Task-003（admin 表种子数据）

---

### F06 · AI 个人助手（M6 · P2 · 差异化）

#### 功能描述

`/ai` 对话式 AI 助手，基于「个人介绍 / 项目 / 博客」的简易 RAG，SSE 流式输出。

#### 页面组成

```
AIChat
├── 推荐问题（4-6 条快捷入口）
├── 历史消息列表
│   ├── 用户消息气泡
│   ├── AI 回答气泡（打字机效果）
│   └── 引用来源（卡片）
└── 输入框 + 发送按钮
```

#### 数据流程

```
用户提问
   ↓
后端按问题路由
  ├─ 个人类（"你 / 开发者"）→ profile 整篇
  ├─ 项目类（"做过 / 项目"）→ project 关键词检索 top5
  └─ 技术类（其他）→ article 关键词检索 top3
   ↓
拼装 Prompt + LLM 调用
   ↓
SSE 流式输出
   ↓
前端逐字渲染 + 引用展示
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 对话 | `POST /api/ai/chat`（SSE，text/event-stream） |

请求示例：

```json
{ "question": "他做过哪些 AI 项目？", "sessionId": "可选" }
```

流式片段示例：

```
data: {"content":"我做过的 AI "}
data: {"content":"项目主要有"}
data: {"content":" AI 聊天助手、AI 社交小程序..."}
data: {"references":[{"type":"project","id":1,"title":"AI 聊天助手"}]}
data: [DONE]
```

#### 验收标准

- [ ] 流式打字机效果正确
- [ ] 引用资料卡片可点击跳转
- [ ] Prompt 限定「仅基于资料回答」
- [ ] 资料外问题明确告知「暂时没有提到」
- [ ] 限流：1 IP / 5 秒 1 次（Redis）
- [ ] 对话日志写入 `ai_chat_log`（可选）

#### 依赖

- Task-015（LLM 接入）
- Task-002（ai_chat_log 表）

---

### F07 · 简历页（M8 · P1）

#### 功能描述

`/resume` 一页式简历 + PDF 导出。

#### 页面组成

```
Resume
├── 头部：姓名 / 头衔 / 联系方式
├── 教育背景
├── 技能（引用 profile.stack）
├── 项目经历（引用 project top6）
└── 「导出 PDF」按钮
```

#### 数据来源 / 接口

| 数据 | 接口 |
| --- | --- |
| Profile | `GET /api/profile` |
| 项目 | `GET /api/projects?size=6&highlight=1` |

#### PDF 导出方案

**优先方案**：`html2pdf.js`（html2canvas + jsPDF 合成）

**兜底方案**：`window.print()` + `@media print` 样式

#### 验收标准

- [x] 信息完整（个人 + 技能 + 项目 + 教育 + 经历）
- [x] PDF 导出按钮可用
- [x] 导出 PDF 排版正常（A4）
- [x] 响应式 + 打印友好样式

#### 依赖

- M1 / M3（已实现）

---

### F08 · 留言板（M9 · P1）

#### 功能描述

`/` + `/blog/:id` 底部留言板。访客无须登录。

#### 页面组成

```
MessageBoard
├── 留言列表（已通过）
└── 留言表单（昵称 / 内容 / 可选邮箱）

AdminMessageManager（后台）
├── 全部留言
└── 显示 / 隐藏切换
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 提交 | `POST /api/messages` |
| 列表 | `GET /api/messages?targetType=&targetId=&current=&size=` |
| 后台管理 | `GET /api/admin/messages` / `PUT /api/admin/messages/{id}/status` |

#### 验收标准

- [x] 提交留言 IP 限流 60s / 1 次（Redis ZSET 滑动窗口）
- [x] 后台可切换状态
- [x] 前台只展示 `status=1`

#### 依赖

- Task-002（message 表 + Redis 限流）

---

### F09 · 后台编辑器（M11 · P1）

#### 功能描述

`/admin/projects/:id/edit` + `/admin/articles/:id/edit`。

#### 页面组成

```
Editor
├── 左侧：Markdown 编辑区（textarea / Monaco）
├── 右侧：实时预览
└── 顶栏：保存 / 发布 / 取消
```

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 保存项目 | `PUT /api/admin/projects/{id}` |
| 保存文章 | `PUT /api/admin/articles/{id}` |
| 新建 | `POST /api/admin/projects` / `.../articles` |

#### 验收标准

- [x] 实时预览（输入 500ms 后刷新预览）
- [x] 保存成功 toast 提示
- [x] 校验：标题 / slug 必填
- [x] 发布状态切换可用

#### 依赖

- M5（已登录）

---

### F10 · 搜索功能（M7 · P1）

#### 功能描述

顶栏全局搜索框，搜索项目 / 文章。

#### 数据来源 / 接口

| 行为 | 接口 |
| --- | --- |
| 搜索 | `GET /api/projects?keyword=&page=&size=` + `GET /api/articles?keyword=` |

#### 验收标准

- [ ] 输入防抖 300ms
- [ ] 结果分组（项目 / 文章）
- [ ] 关键字高亮（前端 span 包裹）

---

### F11 · 访问统计（M10 · P1）· ✅ 已完成

#### 功能描述

页面 PV/UV 计数（Redis 自增）。

#### 数据来源

- PV：每次访问页面 +1
- UV：基于 IP 去重（Redis `pv:uv:{date}:{ip}`，TTL 1 天）

#### 验收标准

- [x] 后端 Redis 计数
- [x] 管理端 Dashboard 展示当日 PV/UV

---

### F12 · 主题切换（M12 · P2）

```
[x] 实现亮色 / 暗色切换
[x] 用户偏好保存到 localStorage
[x] Tailwind dark: 模式
```

### F13 · 性能优化（M13 · P2）

```
[ ] 路由懒加载 const Home = () => import('@/views/Home.vue')
[ ] 图片懒加载 loading="lazy"
[ ] 首页 Profile 缓存（Redis profile:home 30min）
[ ] 项目列表缓存
[ ] 构建期 Shiki 预渲染（如不卡构建可后续接）
```

---

## 五、开发任务拆分（AI Coding 任务清单）

> 每一个 Task 都是一次可执行的开发动作，对应一次对话「执行 Task-xxx」。
>
> 命名规范：`Task-{阶段}-{编号}`，阶段号：A=基础设施 / B=P0 / C=P1 / D=P2 / E=发布。

---

### ✅ Task-A001 · 初始化前端工程

**目标**：Vue3 + Vite + TS 工程跑起来。

**步骤**：

```
[ ] cd AI-Tech-Community
[ ] npm create vite@latest frontend -- --template vue-ts
[ ] cd frontend && npm install
[ ] npm install vue-router@4 pinia axios @vueuse/core
      markdown-it front-matter shiki
      tailwindcss postcss autoprefixer
      @vueuse/motion
[ ] 初始化 Tailwind（npx tailwindcss init -p）
[ ] 配置 tailwind.config.js / postcss.config.js
[ ] 创建目录结构
    src/{views,components/{base,business,layout},
         api,stores,router,utils,types,assets}
[ ] 配置 path alias @ → src
[ ] npm run dev 验证启动
```

**验收**：

- [ ] `http://localhost:5173` 看到 Vite 欢迎页
- [ ] `npm run build` 无 TS 错误

---

### ✅ Task-A002 · 初始化后端工程（已完成）

**目标**：Spring Boot 3 工程跑起来。

**步骤**：

```
[ ] cd AI-Tech-Community
[ ] mkdir backend && cd backend
[ ] 用 Spring Initializr 生成：
      Spring Boot 3.2+
      Java 17
      Deps: Web / MyBatis Plus / SQLite / Redis / Lombok
            JJWT / springdoc-openapi / Validation
[ ] mvn spring-boot:run 验证启动
[ ] 调整 application.yml：端口 8080 / SQLite / Redis 配置
[ ] 建立分层包结构
    com.example.techcommunity
      ├── controller
      ├── service / service.impl
      ├── mapper
      ├── entity
      ├── dto / vo
      ├── config
      ├── utils
      ├── common
      └── interceptor
[ ] 实现 Result<T> 统一响应 + 全局异常拦截器
```

**验收**：

- [ ] `GET /api/test/hello` 返回 200 + `{code:200, message:"ok"}`
- [ ] Swagger UI 可见 `/swagger-ui.html`

---

### ✅ Task-A003 · 数据库初始化与种子数据

**目标**：`docs/DATABASE_DESIGN.md` 的表与种子数据落地（**SQLite**）。

**步骤**：

```
[ ] 引入 sqlite-jdbc 依赖（替换 mysql-connector-j）
[ ] application.yml 切换数据源：jdbc:sqlite:${user.dir}/data/tech_community.db
[ ] MybatisPlusConfig 分页方言改为 DbType.SQLITE
[ ] 重写 db/init.sql 为 SQLite 方言（INTEGER PRIMARY KEY AUTOINCREMENT / TEXT 存 JSON / datetime('now','localtime')）
[ ] 启动后端一次会自动建表 + 灌种子（或手工执行 init.sql）
[ ] 插入种子数据
    [ ] admin（username=admin, password=admin123 BCrypt）
    [ ] profile（一行）
    [ ] project（2-3 个示例项目）
    [ ] article（2-3 篇示例 Markdown）
    [ ] 全部 status=1
[ ] 配置 MyBatis Plus 分页插件
[ ] 写一个 GET /api/test/db 测试接口验证 6 张表都连通
```

**验收**：

- [ ] `backend/data/tech_community.db` 文件自动生成
- [ ] 6 张表创建成功（profile / project / article / message / admin / ai_chat_log）
- [ ] admin 可用 `admin/admin123` 登录验证（在本任务末期做基本可达性测试）
- [ ] Profile / Project / Article 各有至少 1 条种子数据

---

### ✅ Task-B004 · 实现首页（M1 / F01）

**目标**：`/` 显示 Hero + 技术能力 + 亮点项目 + 最新文章。

**步骤**：

```
[ ] src/router/index.ts 注册路由 /
[ ] src/views/Home.vue：组合 Hero / SkillCloud / ProjectCard 列表 / ArticleCard 列表
[ ] src/components/business/Hero.vue
[ ] src/components/business/SkillCloud.vue
    - 接收 props: stacks: {frontend, backend, ai}
    - 三段式渲染（不同颜色）
[ ] src/api/profile.ts + project.ts + article.ts（axios 封装）
[ ] src/utils/request.ts（axios 实例 + 拦截器）
[ ] useHomeData.ts 组合数据（并行请求）
[ ] Tailwind 排版：响应式 grid
```

**验收**：

- [ ] `GET /api/profile` 拉到种子数据并正确显示
- [ ] 亮点项目（highlight=1）正常显示
- [ ] 最新文章倒序显示
- [ ] 移动端（≤640px）正常

**依赖**：Task-A001 / Task-A002 / Task-A003

---

### ✅ Task-B005 · 实现个人介绍页（M2 / F02）

```
[ ] /about 路由
[ ] About.vue：头像 + 技能标签 + about Markdown
[ ] 复用 SkillCloud
[ ] MarkdownViewer.vue 组件封装（markdown-it + front-matter）
[ ] 注入 Tailwind typography 样式
```

**验收**：长文 Markdown 正确渲染；代码块高亮。

**依赖**：Task-B004

---

### ✅ Task-B006 · 实现项目展示（M3 / F03）

```
[ ] /projects + /projects/:id 路由
[ ] Projects.vue：分类筛选 + 卡片网格 + 分页
[ ] ProjectCard.vue
[ ] ProjectDetail.vue：Markdown 介绍 + 技术栈 + Gallery + 链接
[ ] /api/projects + /api/projects/{id} 后端实现
    Service + Mapper + Controller + DTO
    MyBatis Plus 分页 + LambdaQueryWrapper
```

**验收**：列表筛选 / 详情跳转 / Markdown 渲染 / 链接打开正常。

**依赖**：Task-A002 / Task-A003

---

### ✅ Task-B007 · 实现博客模块（M4 / F04）· 已完成（2026-08-28）

```
[x] /blog + /blog/:idOrSlug 路由
[x] ArticlesView.vue：搜索框 + 分类 / 标签筛选 + 列表 + 分页器
[x] ArticleDetailView.vue：阅读进度条 + Markdown 正文 + TOC + AI 摘要
[x] ArticleTOC.vue：从 H2/H3 自动生成目录，点击平滑滚动 + 滚动联动高亮
[x] MarkdownViewer.vue 完整功能
    - markdown-it 渲染（GFM）
    - front-matter 剥离
    - 标题锚点（h2/h3 自动加 id + 同名去重）
    - 链接 target=_blank rel=noreferrer
    - XSS：默认关闭 html 渲染
[x] 后端 Article 模块：列表 + 详情 + 浏览量
    Redis article:view:{id} INCR（详情接口触发，DB 兜底）
[x] 前端：阅读进度条（@vueuse/core useScroll，固定顶部 3px 绿色）
[x] MarkdownViewer 通过 defineEmits('update:headings') 与父组件通信
[x] 前端兼容后端 content 中可能出现的字面量 "\n"（normalize 处理）
```

**验收**：列表筛选、详情渲染、TOC、阅读进度条、+1 浏览量全部正常；`npm run build` 183 modules 通过；接口实测列表/详情/slug/category 筛选均 200。

**关键文件**：
- 后端 [ArticleController.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/controller/ArticleController.java) / [ArticleServiceImpl.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/service/impl/ArticleServiceImpl.java)（浏览量 Redis 计数 + tags 反序列化）
- 前端 [ArticlesView.vue](file:///d:/项目/AI-Tech-Community/frontend/src/views/ArticlesView.vue) / [ArticleDetailView.vue](file:///d:/项目/AI-Tech-Community/frontend/src/views/ArticleDetailView.vue)（TOC + 阅读进度条）
- 组件 [ArticleTOC.vue](file:///d:/项目/AI-Tech-Community/frontend/src/components/business/ArticleTOC.vue) / [MarkdownViewer.vue](file:///d:/项目/AI-Tech-Community/frontend/src/components/business/MarkdownViewer.vue)（headings 收集 + normalize）
- 数据 [init.sql](file:///d:/项目/AI-Tech-Community/backend/src/main/resources/db/init.sql) 3 条种子文章

**依赖**：Task-A001 / Task-A002 / Task-A003

**本次发现并已修复的 Bug**（详见 [PROBLEM_RESOLUTION.md](./PROBLEM_RESOLUTION.md)）：
1. DB 存储的 Markdown 把 `\n` 当成字面量两个字符，导致所有 `## H2` 被解析进 `<h1>`
2. `defineExpose` 跨组件传 ref 在异步挂载场景下不可靠
3. `md.parse()` 不触发 `renderer.rules`，heading 收集必须手动遍历 tokens

---

### ✅ Task-B008 · 实现管理端登录（M5 / F05）

```
[x] 后端
    [ ] Admin 实体 + Mapper + Service + Controller
    [ ] /api/auth/login 实现
        - BCrypt 校验
        - jjwt 签发 token（有效期 7 天）
    [ ] JwtUtils
    [ ] AuthInterceptor（拦截 /api/admin/**）
    [ ] WebMvcConfig 注册拦截器
[ ] 前端
    [ ] /admin/login 路由 + AdminLogin.vue
    [ ] stores/admin.ts：state { token, admin }, actions { login, logout }
    [ ] 路由守卫：beforeEach 检查 token
    [ ] axios 拦截器：自动注入 Bearer token
    [ ] 401 → 清 token + 跳登录
```

**验收**：

- [ ] `admin/admin123` 登录成功拿 token
- [ ] 错误密码提示 40001
- [ ] `/api/admin/**` 未登录返 401
- [ ] 刷新页面 token 持久化（localStorage）

**依赖**：Task-A002 / Task-A003

---

### ✅ Task-C009 · 简历页 + PDF 导出（M8 / F07）

```
[ ] /resume 路由
[ ] Resume.vue：profile + 亮点项目
[ ] 安装 html2pdf.js
[ ] 「导出 PDF」按钮
[ ] @media print 样式兜底
```

---

### ✅ Task-C010 · 留言板（M9 / F08）· 已完成

```
[x] 后端 Message 模块
    [x] Entity + Mapper + Service + Controller
    [x] Redis 滑动窗口限流（message:rate:{ip} 60s）
    [x] targetType 支持 home / article
[x] 前端 MessageBoard.vue 组件
    [x] 列表 + 表单
    [x] 提交 +1 乐观更新
[x] Admin MessageManager.vue
    [x] 全部列表
    [x] 显示/隐藏切换
```

**验收**：`mvn package` + `npm run build`（410 modules）通过；接口实测：提交 200 / 二次提交 429 / 缺字段 400 / 非法 targetType 400 / 管理端无 token 401 / 显隐切换后前台列表同步增减；浏览器实测：首页与文章页留言板渲染 + 提交 + 隔离（文章页只显示本文章留言）全部通过，管理端显隐切换联动前台通过，控制台无报错。

**关键文件**：
- 后端 [MessageServiceImpl.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/service/impl/MessageServiceImpl.java)（ZSET 滑动窗口限流 + email/ip 隔离）
- 后端 [MessageController.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/controller/MessageController.java) / [AdminMessageController.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/controller/AdminMessageController.java)
- 前端 [MessageBoard.vue](file:///d:/项目/AI-Tech-Community/frontend/src/components/business/MessageBoard.vue)
- 前端 [AdminMessageListView.vue](file:///d:/项目/AI-Tech-Community/frontend/src/views/admin/AdminMessageListView.vue)
- 前端 [message.ts](file:///d:/项目/AI-Tech-Community/frontend/src/api/message.ts)（含 `unwrap()` 业务码守卫，**新增 API 必须照做**）

#### ⚠️ 本任务遗留（暂缓实现 · 不阻塞验收）

| # | 遗留项 | 现状 | 补齐时需要动的地方 |
| --- | --- | --- | --- |
| R5 | **管理端无法删除留言** | `AdminMessageController` 只有 `GET` 和 `PUT /{id}/status`，没有 `DELETE` 接口；垃圾留言只能「隐藏」不能物理删除 | ① 后端：`MessageService.deleteMessage(id)` + `AdminMessageController` 加 `@DeleteMapping("/{id}")`<br>② 前端：`api/admin.ts` 加 `deleteAdminMessage()` + `AdminMessageListView.vue` 加删除按钮（带二次确认）<br>③ 注意：`status=0` 已隐藏的留言可批量清理，别漏了 `email` / `ip` 的脱敏 |

> **影响范围提示**：R5 不影响留言板功能本身的可用性，只是垃圾留言的清理手段受限。


---

### ✅ Task-C011 · 访问统计（M10 / F11）· 已完成

```
[x] 后端：pv:counter:{date} INCR + pv:uv:{date}:{ip} SETEX 86400
[x] 前端：进入页面调 POST /api/stats/pv（页面路径）
[x] Admin Dashboard：当日 PV/UV
```

**验收**：`mvn package` + `npm run build` 通过；接口实测 PV 逐次 +1、同 IP UV 不变 / 换 IP UV +1、`/admin/**` 不计数、路径归一化正确、无 token 返 401；浏览器实测 5 个前台页面均上报且 Dashboard 四张卡 + 7 日趋势 + 页面分布全部渲染正常。

**扩展（超出原始需求）**：
- Dashboard 除当日 PV/UV 外，增加昨日 PV/UV 对比、近 7 日趋势柱状图、今日页面访问分布（按路径分组）
- 页面维度统计支持每页独立 PV / UV
- 服务端路径归一化：剥离 query / hash、去末尾斜杠、`/admin/**` 排除、超长截断

**遗留**：无。纯 Redis 方案，不新增数据表；若后续需要长期留存再做 `visit_log` 落库（见 DATABASE_DESIGN § 八）。

---

### ✅ Task-C012 · 后台编辑器（M11 / F09）· 已完成

```
[x] /admin/projects/:id/edit 路由
[x] /admin/articles/:id/edit 路由
[x] ProjectEditor.vue：表单 + Markdown 实时预览
    - Gallery / Links / techStack 三段式逗号分隔编辑（暂用 URL 文本，未接上传接口）
[x] ArticleEditor.vue：textarea + 实时预览（复用 MarkdownViewer）
[x] AdminLayout.vue：可折叠侧边栏 + 顶部用户条
[x] AdminArticleListView / AdminProjectListView：搜索 + 状态筛选 + 分页 + 编辑删除
[ ] 上传图片接口 POST /api/admin/upload/image
    降级方案：Gallery 暂以逗号分隔 URL 文本维护，API_DOCUMENT 中该接口仍标记为可选
```

**验收**：`mvn package` + `npm run build` 通过；文章 / 项目 CRUD 接口实测全通（创建 → 读取 → 更新 → 删除）；无 token / 错 token 均被 AuthInterceptor 拦截返 401。

---

### ✅ Task-C009 · 简历页 + PDF 导出（M8 / F07）· 已完成

```
[x] /resume 路由
[x] Resume.vue：头部 / 技能三段 / 工作经历 / 教育背景 / 亮点项目
[x] profile 表补 education / experience 字段 + init.sql 种子
[x] 安装 html2pdf.js（动态 import，单独 chunk）
[x] 「导出 PDF」按钮（失败降级 window.print）
[x] @media print 兜底样式（非 scoped 块）
[x] 首页 Hero 加「查看简历」入口
```

**验收**：`mvn package` + `npm run build` 通过；`GET /api/profile` 实测返回 `education` / `experience` 各 1 条；浏览器实测简历页 4 个 Section + 5 条条目全部渲染，无控制台报错。

**关键文件**：
- 后端 [ProfileServiceImpl.java](file:///d:/项目/AI-Tech-Community/backend/src/main/java/com/example/techcommunity/service/impl/ProfileServiceImpl.java)（parseEducation / parseExperience）
- 前端 [ResumeView.vue](file:///d:/项目/AI-Tech-Community/frontend/src/views/ResumeView.vue)
- 数据 [init.sql](file:///d:/项目/AI-Tech-Community/backend/src/main/resources/db/init.sql) profile 表 education / experience 种子

**本次发现并已修复的 Bug**：
1. `@media print` 写在 `<style scoped>` 内 → scoped 给选择器加属性限定，`body` / `@page` 等全局选择器失效，打印兜底形同虚设。已拆为独立的非 scoped `<style>` 块。
2. **【严重 · 数据丢失】后端重启清空管理端数据**：`init.sql` 用 `DROP TABLE` + 每次启动执行 → 管理端写的文章 / 项目全被删。已改全幂等写法 + 新增 `SchemaMigration` 做增量加列。详见 [CURRENT_STATUS.md](file:///d:/项目/AI-Tech-Community/docs/CURRENT_STATUS.md)。
3. **【500】缺必填字段时抛 SQL 异常**：`article.category` / `project.category` / `project.description` 是 NOT NULL 但 DTO 没校验。已补 `@NotBlank`，现在返回 400 + 中文提示。

#### ⚠️ 本任务遗留（暂缓实现 · 不阻塞验收）

以下两项**本轮明确不补**，但会影响简历内容的后续可维护性。记在这里便于后续排期。

| # | 遗留项 | 现状 | 补齐时需要动的地方 |
| --- | --- | --- | --- |
| R1 | **管理端无法编辑个人信息** | `PUT /api/admin/profile` 在 [API_DOCUMENT.md](file:///d:/项目/AI-Tech-Community/docs/API_DOCUMENT.md) § 1.2 有定义，但**后端没实现**（`ProfileService` 只有 `getProfile()`，没有 `ProfileController` 的 PUT 接口，也没有 `ProfileSaveDTO`）；前端也没有个人信息编辑页 | ① 后端：`ProfileService.updateProfile()` + `ProfileSaveDTO` + `AdminProfileController`（`PUT /api/admin/profile`）<br>② 前端：`api/admin.ts` 加 `updateAdminProfile()` + 管理端「个人信息」编辑页<br>③ **注意**：`Profile` 实体的 `focus` / `frontendStack` / `backendStack` / `aiStack` / `education` / `experience` 都是 JSON 字符串，保存时要序列化、读取时反序列化，不能直接塞 List |
| R2 | **简历只展示「首页推荐」项目** | `ResumeView.vue` 调的是 `fetchProjects({ highlight: 1, size: 6 })`，即只取 `highlight=1` 的项目。当前种子数据 3 个项目恰好都是 `highlight=1`，所以看不出差别；一旦某项目取消推荐，它就从简历里消失了 | 确认产品预期：<br>• 保持现状 → 简历只列代表作（合理）<br>• 改为全部 → 改成 `fetchProjects({ size: 6 })` 并按 `sort` 排序<br>• 折中 → 简历单独维护一份「简历精选项目」列表 |

> **影响范围提示**：R1 意味着目前简历里的教育背景 / 工作经历**只能改数据库**（`UPDATE profile SET education = '...'`），没有界面入口。
> 这不影响 Task-C009 的验收结论 —— 简历页功能本身完整可用，只是内容维护需要直接操作 DB。

---

### ✅ Task-C013 · 搜索功能（M7 / F10）

```
[x] 顶栏 SearchBar.vue（全局组件）
[x] 防抖 300ms（VueUse useDebounceFn）
[x] 搜索页 /search?q=
[x] 调用 /api/projects?keyword= + /api/articles?keyword=
[x] 关键字高亮组件
```

**实现说明**：新增 `SearchBar.vue` / `HighlightText.vue` / `useSearchData.ts` / `SearchView.vue`；入口放在首页 Hero、项目页、博客页三处（非固定顶栏，避免改动公共布局）。

---

### ✅ Task-C014 · 主题切换（M12 / F12）

```
[x] useThemeStore（Pinia）
[x] localStorage 持久化
[x] 顶栏切换按钮（挂在 SiteNav 上）
[x] Tailwind dark: 全量适配
```

**实现说明**：分 4 批完成 —— ①基础设施（`tailwind.config.js` 加 `darkMode: 'class'`；新增 `stores/theme.ts`，三档偏好 `light` / `dark` / `system`，`system` 跟随操作系统；`index.html` 内联同步脚本在 Vue 加载前挂 `.dark` 防首屏白闪；`main.ts` 挂载后 `initTheme()`；新增 `components/business/ThemeToggle.vue`）②布局与导航（`SiteNav` / `SiteLayout`）③前台页面 + 业务组件 ④管理端全部视图。

**暗色配色基准**（对齐 `UI_DESIGN.md` 三档背景）：页面底 `slate-900` / 交替区 `slate-950` / 卡片 `slate-800`；主文 `slate-100`、次文 `slate-300`·`slate-400`、弱文 `slate-500`；边框 `slate-700`·`slate-800`；emerald 强调色降饱和提亮（`emerald-600` → `emerald-400`，`emerald-50` → `emerald-500/15`）。

**两个特殊处理**：
- `MarkdownViewer` 正文是 `v-html` 注入，Tailwind 的 `dark:` 变体作用不到 → 用 `:global(html.dark) .markdown-body :deep(...)` 覆盖硬编码 hex。
- 简历 PDF 导出 / 浏览器打印必须保持亮色「白纸」→ `stores/theme.ts` 的 `withoutDark(fn)` 临时摘掉 `<html>` 上的 `.dark` 类名，执行完恢复。

**踩坑**：管理端 22 个表单控件只写了 `border` 没写 `bg`，暗色下落到浏览器 UA 默认灰底（`rgb(59,59,59)`）且文字仍是默认黑。**加暗色变体时要同时扫「压根没写颜色的控件」**。另：`mvn package` 会覆盖运行中的后端 jar，Windows 下会报 `Unable to rename ... .jar.original`，需先停后端。

**验收**：`npm run build` 通过；58 个 `dark:` 工具类全部生成进产物 CSS；浏览器实测切换 / 刷新持久化 / system 跟随 / 前台 8 页 + 管理端 5 视图配色均正确，控制台无 error。详见 `CURRENT_STATUS.md` → 最近更新。

---

### ✅ Task-D015 · LLM 接入

```
[ ] application.yml 配置 llm.{api-key, base-url, model}
[ ] LLMClient：调用 /v1/chat/completions
    - RestTemplate / WebClient
    - 超时 / 重试 / 失败兜底
[ ] PromptTemplate：抽常量
[ ] 单元测试连通性
```

---

### ✅ Task-D016 · AI 文章摘要 + 自动标签

```
[ ] AiService
    [ ] summarize(articleId)
    [ ] tag(articleId)
[ ] /api/admin/ai/summary + /api/admin/ai/tags
[ ] 文章发布 / 编辑时自动调用（写入 ai_summary / tags 字段）
[ ] 管理端按钮可手动触发
```

---

### ✅ Task-D017 · AI 个人助手 RAG + SSE（M6 / F06）

```
[ ] 后端
    [ ] RagService：按问题路由
        - 个人类关键词（"你 / 开发者"）→ profile
        - 项目类关键词（"做 / 项目"）→ project 关键词匹配 top5
        - 其他 → article 关键词匹配 top3
    [ ] AiChatController：SSE (SseEmitter)
        - 流式推送 data: {content:"..."}
        - 推送 references + [DONE]
    [ ] Redis 限流：ai:chat:lock:{ip} 5s
    [ ] （可选）落库 ai_chat_log
[ ] 前端
    [ ] /ai 路由 + AIChat.vue
    [ ] 推荐问题快捷入口
    [ ] MessageList + ChatInput
    [ ] fetch + ReadableStream 接收 SSE
    [ ] 打字机渲染
    [ ] 引用卡片可点击跳转
```

**验收**：

- [ ] 「他做过哪些 AI 项目？」可流式得到答案
- [ ] 引用至少 1 条项目资料
- [ ] 1 IP 5 秒内不能连发
- [ ] 资料外问题答「暂时没有提到」

---

### ✅ Task-E018 · Docker 一键部署

```
[ ] 前端 Dockerfile：nginx + dist/
    nginx.conf：/api/ 反向代理 backend:8080
[ ] 后端 Dockerfile：eclipse-temurin:17-jre + jar
[ ] docker-compose.yml
    services: redis / backend / frontend （SQLite 文件库随 backend 启动自动初始化）
[ ] 启动方式：docker compose up -d
[ ] README 写部署步骤
```

---

### ✅ Task-E019 · 写 README / 面试讲解稿

```
[ ] README.md
    [ ] 项目介绍（一句话 + 亮点）
    [ ] 技术栈
    [ ] 本地启动步骤
    [ ] Docker 部署步骤
    [ ] 功能截图（首页 / 项目 / 博客 / AI 各 1 张）
[ ] docs/INTERVIEW.md（面试讲解稿）
    [ ] 1 分钟项目介绍
    [ ] 5 分钟讲解主线
    [ ] 可深挖技术点清单（参考 PROJECT_DESIGN.md § 十）
```

---

## 六、依赖关系图

```
A001（前端） ─┐
             ├─→ B004（首页） ─→ B005（关于）
A002（后端） ─┤                    └─→ C009（简历）
             ├─→ B006（项目）
A003（DB）  ─┘
                ├─→ B007（博客）
                ├─→ B008（管理端登录） ─→ C010（留言）
                │                          └─→ C012（后台编辑器）
                │
                ├─→ C013（搜索）
                ├─→ C014（暗色）
                │
                └─→ D015（LLM）─→ D016（摘要）─→ D017（AI 助手）

所有 → E018（部署） → E019（README）
```

---

## 七、每周复盘清单

每完成一个 Task / 每个阶段结束：

```
[ ] 本阶段任务全部勾选
[ ] 关键功能截图归档（docs/screenshots/）
[ ] Git 提交记录规范（Conventional Commits）
[ ] 更新 README 「已完成功能」
[ ] 更新 PROBLEM_RESOLUTION.md
```

---

## 八、对 Trae 的指令模板

最小可用指令（直接复制给 Trae）：

```
请执行 d:\项目\AI-Tech-Community\docs\FUNCTION_REQUIREMENTS.md 中的 Task-B006。

完成后报告：
1. 完成的自检项
2. 改动文件清单
3. 验收标准是否全部满足
4. 是否需要后续任务（如建表 / seed 数据）
```

---

## 九、相关文档

- [PROJECT_DESIGN.md](./PROJECT_DESIGN.md)：整体设计
- [TECH_STACK.md](./TECH_STACK.md)：技术栈详解
- [DATABASE_DESIGN.md](./DATABASE_DESIGN.md)：数据库设计
- [API_DOCUMENT.md](./API_DOCUMENT.md)：接口文档
- [DEVELOPMENT_PLAN.md](./DEVELOPMENT_PLAN.md)：按天排的开发计划
- [PROBLEM_RESOLUTION.md](./PROBLEM_RESOLUTION.md)：问题复盘（待新建）
