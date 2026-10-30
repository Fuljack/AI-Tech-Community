# 项目设计文档（AI 增强型个人开发者主页）

> 本文档对项目进行 **详细设计**，覆盖功能拆解、模块设计、接口设计、性能优化、工程化与开发节奏。

---

## 一、项目定位

**AI 增强型个人开发者主页** —— 一个面向求职面试场景的「开发者作品集」平台。

### 项目目标

- 展示 **Vue3 + TypeScript + Spring Boot** 前后端分离开发能力
- 通过 **AI 个人助手（RAG）** 形成差异化
- 把个人所有经历（AI 漫画 / TTS / LangChain / 微信小程序 / 云开发）串联为可讲解的作品
- 输出一个 **完整可上线、可面试讲解** 的项目

### 面向场景

| 角色 | 场景 |
| --- | --- |
| 面试官 | 浏览主页、了解技术栈、点开项目、问 AI 助手 |
| 访客 | 阅读博客、查看项目、AI 提问 |
| 作者自己（管理端） | 维护项目信息、发布博客 |

---

## 二、页面规划与信息架构

```
src/views
├── Home.vue         首页（个人简介 + 技术能力 + 亮点项目 + 入口）
├── About.vue        关于我（详细介绍 + 技术标签云）
├── Projects.vue     项目展示（卡片网格 + 标签筛选）
├── ProjectDetail.vue  项目详情（架构 / 截图 / 链接）
├── Blog.vue         博客列表（分类 + 标签）
├── BlogDetail.vue   博客详情（Markdown 渲染 + 代码高亮 + 目录）
├── Resume.vue       在线简历 + 导出 PDF
└── AI.vue           AI 个人助手（对话式）
```

可选：管理端

```
src/views/admin
├── Login.vue
├── Dashboard.vue
├── ProjectEditor.vue
└── ArticleEditor.vue
```

---

## 三、功能分级与里程碑

> 严格按 **P0 → P1 → P2** 推进，**优先做出可上线版本**。

### P0 - 第一阶段（必做、可上线，1-2 周）

| 模块 | 功能 |
| --- | --- |
| 首页 | 个人简介、技术能力、亮点项目卡片 |
| 项目展示 | 项目列表、项目详情（技术栈、功能、Git 链接、截图） |
| 博客 | Markdown 文章列表、详情、代码高亮、目录 |
| 管理端登录 | JWT 单点登录 |

### P1 - 第二阶段（增强，1 周）

| 模块 | 功能 |
| --- | --- |
| 简历页 | 在线简历 + 导出 PDF |
| 博客编辑器 | Markdown 编辑 + 实时预览 |
| 留言板 | 访客留言（轻量） |
| 访问统计 | 页面 PV / UV |

### P2 - 第三阶段（差异化，1 周）

| 模块 | 功能 |
| --- | --- |
| AI 个人助手 | 基于「个人资料 + 项目 + 博客」的 RAG 问答（SSE 流式） |
| AI 文章摘要 | 自动生成博客摘要 |
| AI 自动标签 | 博客发布时自动生成标签 |

---

## 四、前端设计

### 4.1 技术选型

| 模块 | 技术 | 说明 |
| --- | --- | --- |
| 框架 | Vue 3 (Composition API + `<script setup>`) | 主框架 |
| 语言 | TypeScript | 必备 |
| 构建 | Vite 5 | 启动快、配置简洁 |
| 路由 | Vue Router 4 | 路由懒加载 |
| 状态 | Pinia | 组合式 store（AI 会话态） |
| UI | shadcn-vue | 可拷贝源码定制 |
| 样式 | Tailwind CSS | 原子化 CSS |
| 内容渲染 | markdown-it + Shiki + front-matter | Markdown 渲染 |
| 工具 | VueUse | 工具函数集 |
| 请求 | Axios | 拦截器 / 取消 |
| 动画 | @vueuse/motion | 入场动效 |

### 4.2 组件结构

```
components/
├── base/                      # 基础组件（shadcn-vue 提供）
│   ├── BaseButton.vue
│   ├── BaseCard.vue
│   ├── BaseInput.vue
│   └── BaseModal.vue
├── business/                  # 业务组件
│   ├── Hero.vue               # 首页 Hero 区
│   ├── SkillCloud.vue         # 技术标签云
│   ├── ProjectCard.vue        # 项目卡片
│   ├── ProjectTechStack.vue   # 项目技术栈可视化
│   ├── Timeline.vue           # 项目经历时间线
│   ├── ArticleCard.vue        # 文章卡片
│   ├── MarkdownViewer.vue     # Markdown 渲染
│   ├── ArticleTOC.vue         # 文章目录
│   ├── ChatBubble.vue         # AI 对话气泡
│   └── ChatInput.vue          # AI 对话输入
└── layout/
    ├── AppHeader.vue
    ├── AppFooter.vue
    └── PageContainer.vue
```

### 4.3 状态管理（Pinia）

| Store | 职责 |
| --- | --- |
| `useAdminStore` | 管理端登录态、Token |
| `useProjectStore` | 项目列表、详情缓存 |
| `useArticleStore` | 文章列表、详情缓存 |
| `useChatStore` | AI 会话消息列表（SSE 流式拼接） |

### 4.4 路由设计

```
/                          首页
/about                     关于我
/projects                  项目列表
/projects/:id              项目详情
/blog                      博客列表
/blog/:id                  博客详情
/resume                    在线简历
/ai                        AI 个人助手

# 管理端（可选）
/admin/login               管理端登录
/admin/dashboard           仪表盘
/admin/projects/:id/edit   编辑项目
/admin/articles/:id/edit   编辑文章
```

#### 路由守卫

- 管理端路由统一守卫：未登录跳转 `/admin/login`
- 前台路由全公开

### 4.5 接口封装（api 层）

```
api/
├── request.ts            # axios 实例 + 拦截器
├── profile.ts            # 个人信息 / 技术能力
├── project.ts            # 项目相关
├── article.ts            # 文章相关
├── ai.ts                 # AI 助手（SSE）
└── admin.ts              # 管理端接口
```

### 4.6 Markdown 渲染方案

**输入**：Markdown 源文件 / 内容字符串

**处理流程**：

```
Markdown 源文件
   │
   ▼ front-matter 解析（标题 / 标签 / 摘要）
   │
   ▼ markdown-it 解析为 HTML
   │
   ▼ Shiki 代码高亮（VSCode 同款主题）
   │
   ▼ 自定义插件：生成 TOC 标题锚点
   │
   ▼ 输出到 MarkdownViewer.vue
```

**支持能力**：

- Markdown 基础语法 + GFM（表格 / 任务列表 / 删除线）
- 代码块语法高亮（Shiki）+ 一键复制
- 自动生成文章目录（TOC）
- 阅读进度条（VueUse `useScroll`）
- 暗色模式切换

---

## 五、后端设计

### 5.1 技术选型

| 模块 | 技术 | 说明 |
| --- | --- | --- |
| 框架 | Spring Boot 3 | 主框架 |
| ORM | MyBatis Plus | 简化 CRUD，`DbType.SQLITE` 方言 |
| 数据库 | SQLite 3 | 单文件零运维主存储 |
| 缓存 | Redis | 热点数据 / 浏览计数 / 限流 |
| 认证 | JWT (jjwt) | 管理端登录态 |
| AI | LLM API + 简易 RAG | AI 助手 |
| 文档 | springdoc-openapi | Swagger UI |
| 工具 | Lombok / MapStruct | 简化代码 |

### 5.2 分层结构

```
controller/    # 控制层
service/       # 业务层
mapper/        # 数据访问层
entity/        # 实体类
dto/           # 数据传输对象
vo/            # 视图对象
config/        # 配置类（Web / Redis / MybatisPlus）
utils/         # 工具类（JWT / RedisUtil）
common/        # 公共类（Result / BizException）
interceptor/   # 拦截器（管理端登录校验）
```

### 5.3 核心模块设计

#### Profile 模块（个人信息）

```
GET  /api/profile         获取个人信息 / 技术能力 / 联系方式
```

数据存储于 `profile` 表，`tech_stack` / `focus` 等用 JSON 字段。

#### Project 模块（项目展示）

```
GET    /api/projects                   项目列表（分页 + 标签筛选）
GET    /api/projects/{id}              项目详情
POST   /api/admin/projects             新增（管理端）
PUT    /api/admin/projects/{id}        编辑
DELETE /api/admin/projects/{id}        删除
```

**实现要点**：

- `tech_stack` 存 JSON：前端 / 后端 / 数据库 / AI
- `gallery` 存 JSON 数组：项目截图 URL
- `links` 存 JSON：GitHub / Demo / 博客

#### Article 模块（博客）

```
GET    /api/articles                   文章列表（分页 + 标签 / 分类）
GET    /api/articles/{id}              文章详情
POST   /api/admin/articles             发布（管理端）
PUT    /api/admin/articles/{id}        编辑
DELETE /api/admin/articles/{id}        删除
```

**实现要点**：

- 文章状态：草稿(0) / 已发布(1) / 已删除(2)
- 浏览量写入 Redis（防刷），定时落库
- `ai_summary` / `tags` 字段保存 AI 生成结果

#### AI 模块（P2，差异化）

```
POST   /api/ai/chat                    AI 个人助手对话（SSE 流式）
POST   /api/ai/summary                 文章摘要生成
POST   /api/ai/tags                    自动标签生成
```

#### Auth 模块（管理端单点登录）

```
POST   /api/auth/login                 管理端登录（JWT）
POST   /api/auth/logout                退出
```

> **访客无需登录**，仅管理作者本人在后台维护内容时需要登录。

---

## 六、AI 模块设计（P2，核心差异化）

### 6.1 简易 RAG 设计

不引入向量数据库的极简实现：

```
                  ┌───────────────────────────┐
                  │  知识源（SQLite 已存）       │
                  │                           │
                  │  - profile（个人介绍）     │
                  │  - project（项目详情）     │
                  │  - article（博客正文）     │
                  └─────────────┬─────────────┘
                                │
                                ▼  按需检索
                  ┌───────────────────────────┐
                  │  RAG 拼装（按问题路由）     │
                  │                           │
                  │  - 个人类问题 → profile    │
                  │  - 项目类问题 → project    │
                  │  - 技术类问题 → article 标题│
                  └─────────────┬─────────────┘
                                │
                                ▼
                  ┌───────────────────────────┐
                  │  LLM（DeepSeek / GPT）     │
                  │  Prompt：基于以上资料回答  │
                  └─────────────┬─────────────┘
                                │
                                ▼  SSE 流式
                              前端
```

### 6.2 知识切片策略

- **profile**：整篇喂入 Prompt（短）
- **project**：按 `id` 检索对应项目详情
- **article**：先用关键词 / 标题匹配 topN 文章，再把摘要 / 段落喂入 Prompt

### 6.3 Prompt 模板（参考）

```
你是袁正宇的个人 AI 助手，仅基于以下「已知资料」回答访客问题。
如果资料中没有，请明确告知「这个暂时没有提到」。

已知资料：
{context}

访客问题：{question}

要求：
1. 用第一人称回答（"我做过…"）
2. 控制在 200 字以内
3. 必要时附带 Markdown 链接
```

### 6.4 流式输出

- 后端 `SseEmitter` 推送 `data: {content:"..."}`
- 前端 EventSource / `fetch` + ReadableStream 逐段渲染
- 打字机效果

---

## 七、性能优化

### 前端

| 优化点 | 实现 |
| --- | --- |
| 路由懒加载 | `() => import('@/views/...')` |
| 图片懒加载 | `loading="lazy"` + IntersectionObserver |
| Markdown 预渲染 | 构建期 Shiki（可选） |
| 请求封装 | 拦截器统一错误处理 |
| 暗色模式 | Tailwind `dark:` |
| SEO | 动态 `<title>`、`<meta description>` |

### 后端

| 优化点 | 实现 |
| --- | --- |
| Redis 缓存 | 首页 Profile、热门项目、文章阅读数 |
| 数据库索引 | `category` / `tag` / `status` |
| 分页查询 | MyBatis Plus `Page` |
| SSE 流式 | AI 回答流式输出 |

---

## 八、工程化

| 项目 | 工具 |
| --- | --- |
| 代码规范 | ESLint + Prettier |
| Git Hooks | Husky + lint-staged |
| 测试 | Vitest（关键函数） |
| 提交规范 | Conventional Commits |
| 部署 | Docker + docker-compose |

### docker-compose 服务

```yaml
services:
  frontend:    # Nginx + 静态文件
  backend:     # Spring Boot JAR（自带 SQLite 文件库）
  redis:       # Redis 7（可选）
```

---

## 九、安全设计

| 风险 | 措施 |
| --- | --- |
| XSS | 后端 Markdown 渲染前过滤 / Vue 默认转义 |
| SQL 注入 | MyBatis Plus 参数绑定 |
| 管理端越权 | JWT + 拦截器 |
| 密码安全 | BCrypt 哈希 |
| AI 注入 | Prompt 限定「仅基于资料回答」 |

---

## 十、面试讲解思路

### 一句话项目介绍

> 一个面向求职面试的个人开发者作品集，整合 Vue3 + Spring Boot 全栈能力，加上 RAG AI 助手让访客可以向 AI 询问关于我本人的问题。

### 5 分钟讲解主线

1. **为什么做这个项目**：求职场景 + 整合所有经历
2. **架构**：前后端分离 + SQLite + AI 服务
3. **亮点**：Markdown 内容体系 + RAG AI 助手
4. **技术栈**：Vue3 / Spring Boot / LLM
5. **可扩展**：评论、点赞、留言

### 可深挖技术点

- Pinia 与 Vuex 区别
- Vite vs Webpack
- Spring Boot 自动配置原理
- JWT 与 Session 取舍
- LLM 流式输出（SSE）原理
- RAG 与 Prompt 工程
- Markdown 渲染管线
- Docker 部署

### 核心差异化问答准备

- 「为什么不做社区，做个人主页？」
  - 求职场景下展示个人能力比做商业产品更重要
  - 一个完整作品比半个社区价值更高
- 「AI 助手怎么避免幻觉？」
  - Prompt 限定「仅基于已知资料」
  - 资料没有时明确告知
  - 引用追溯（标出用了哪条资料）
