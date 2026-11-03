# 开发计划（AI 增强型个人开发者主页）

> **核心原则**：**先把「个人作品集」做完整，再加 AI 差异化**。
> **预期节奏**：P0（1-2 周）→ P1（1 周）→ P2（1 周）即可上线演示。

---

## 一、阶段总览

| 阶段 | 目标 | 周期 | 完成标志 |
| --- | --- | --- | --- |
| **P0** | 完整可演示版本 | 第 1-7 天 | 首页 + 项目 + 博客能展示给面试官 |
| **P1** | 完善与体验增强 | 第 8-10 天 | 简历页、留言板、博客编辑器 |
| **P2** | AI 差异化 | 第 11-14 天 | AI 个人助手可用 |
| **发布** | 部署上线 | 第 15 天 | Docker 一键启动 + 简历描述 |

---

## 二、P0：第一阶段（必做，7 天）

### Day 1-2：前端骨架与首页

**目标**：Vue3 工程跑起来 + 首页能展示个人介绍

- [x] 初始化 `frontend/`：`npm create vite@latest frontend -- --template vue-ts`
- [x] 安装依赖：`vue-router pinia axios tailwindcss @vueuse/core markdown-it shiki front-matter`
- [x] 初始化目录结构：`views/`、`components/`、`api/`、`stores/`、`router/`、`utils/`
- [ ] 搭建 `AppHeader` / `AppFooter`（当前各页自带导航，尚未抽公共组件）
- [x] **Home.vue**：Hero 区 + 个人信息 + 技术能力展示 + 「我的项目」「最新文章」入口
- [x] 调用 `GET /api/profile` 渲染
- [x] **About.vue**：「关于我」长文（Markdown 渲染）

**产出**：`http://localhost:5173` 首页能看

### Day 3：项目展示 · ✅ 已完成

**目标**：项目列表 + 项目详情

- [x] `Projects.vue`：项目卡片网格（按 category 筛选）
- [x] `ProjectCard.vue`：项目封面 + 标题 + 技术栈标签
- [x] `ProjectDetail.vue`：完整介绍（description Markdown 渲染）+ 技术栈 + Gallery + 链接
- [x] 调用 `GET /api/projects` 和 `GET /api/projects/{id}`

**产出**：项目可浏览、可点开详情

### Day 4-5：博客系统 · ✅ 已完成（2026-08-28）

**目标**：博客列表 + 博客详情 + Markdown 体验

- [x] `ArticlesView.vue`：文章列表（分类筛选 + 标签筛选 + 关键字搜索 + 分页器）
- [x] `ArticleCard.vue`：封面 + 标题 + 摘要 + 标签
- [x] `ArticleDetailView.vue`：
  - `MarkdownViewer.vue` 组件：markdown-it + GFM + front-matter + 标题锚点
  - `ArticleTOC.vue` 自动生成目录（H2/H3）+ 滚动联动 + 点击跳转
  - 阅读进度条（VueUse `useScroll`）
- [x] 后端 Article 模块 + 浏览量 Redis 计数（详情接口 INCR，DB 兜底；定时落库作为后续 P1 优化）

**产出**：博客列表/详情/TOC/阅读进度条/浏览量 +1 全部跑通；详情接口实测 viewCount 210 → 211 → 212。

### Day 6：后端骨架 + Profile / Project

**目标**：Spring Boot 跑起来 + Profile / Project 模块

- [x] 初始化 `backend/`：Spring Boot 3 + MyBatis Plus + SQLite + Redis
- [x] 项目结构：`controller / service / mapper / entity / dto / config / utils / common`
- [x] 配置 SQLite / Redis / MyBatis Plus 分页插件（`DbType.SQLITE`）
- [x] `profile` / `project` 表 + 实体 + Mapper + Service + Controller
- [x] `Result` 统一响应 + 全局异常拦截器

**产出**：`GET /api/profile`、`GET /api/projects` 返回正确数据

### Day 7：后端文章 + 管理端登录 · ✅ 已完成

**目标**：Article 模块跑通 + 后台能登录

- [x] `article` 表 + 实体 + Mapper + Service + Controller
- [x] `admin` 表 + JWT 登录 (`POST /api/auth/login`)
- [x] 拦截器：管理端接口统一鉴权
- [x] 前端 `Pinia useAdminStore`（token 持久化）
- [x] 前端路由守卫：管理端路由未登录拦截

**产出**：作者本人能登录后台

---

## 三、P1：第二阶段（增强，3 天）

### Day 8：简历页 + 博客编辑器 · ✅ 已完成

**目标**：在线简历 + PDF 导出 + 后台编辑器

- [x] `Resume.vue`：在线简历（教育 / 技能 / 项目 / 经历）
- [x] `html2pdf.js` 实现「导出 PDF」按钮（动态 import，失败降级 `window.print()`）
- [x] `@media print` 兜底样式（独立非 scoped `<style>` 块）
- [x] 管理端 `ArticleEditor.vue`：基础 Markdown 编辑 + 实时预览
- [x] 管理端 `ProjectEditor.vue`：项目信息维护

### Day 9：留言板 + 访问统计 · ✅ 已完成

- [x] `message` 表 + 提交 / 列表接口（Task-C010）
- [x] IP 滑动窗口限流（Redis ZSET，60s / 1 次）
- [x] 前端 `MessageBoard` 组件（首页 Section 04 + 文章详情页底部）
- [x] 管理端留言管理（显隐切换）
- [x] 首页 / 博客页 PV 计数（Redis）—— Task-C011 访问统计
  - Redis：`pv:counter:{date}` INCR + `pv:uv:{date}:{ip}` SETEX 86400 + 页面维度 key
  - 前端：`router.afterEach` 钩子调 `POST /api/stats/pv`
  - Dashboard：当日 / 昨日 PV-UV + 近 7 日趋势 + 今日页面访问分布

### Day 10：体验优化

- [x] 暗色模式切换（= Task-C014 主题切换，M12）—— `darkMode: 'class'` + `stores/theme.ts`（light/dark/system）+ `ThemeToggle` + 全站 `dark:` 变体
- [ ] 首页 Hero 动画（@vueuse/motion）
- [x] 路由懒加载
- [x] 图片懒加载（`loading="lazy"`）
- [x] 搜索功能（Task-C013 / M7）：`SearchBar` 300ms 防抖 + 关键字高亮 + 结果分组（项目 / 文章）
- [x] 全站导航栏（`SiteNav` + `SiteLayout`）：顶部导航 + logo 回首页 + 移动端抽屉，404 页纳入
- [ ] SEO（动态 title / description）

**P1 完结标准**：作品集所有内容展示完整，作者可维护，访客体验流畅。

---

## 四、P2：第三阶段（差异化，4 天）

### Day 11：LLM 接入

- [ ] 选模型：DeepSeek / GPT-4o / 通义千问（OpenAI 兼容协议）
- [ ] 后端 `LLMClient`：调用 `/v1/chat/completions`
- [ ] `application.yml` 配置 `llm.api-key`、`llm.base-url`
- [ ] 失败兜底（超时 / 限流）

### Day 12：AI 文章摘要 + 自动标签

- [ ] `AiSummaryService`：调用 LLM 生成摘要
- [ ] `AiTagService`：基于内容生成 3-5 个标签
- [ ] 管理端：`POST /api/admin/ai/summary` / `/api/admin/ai/tags`
- [ ] 文章发布时自动调一次

### Day 13-14：AI 个人助手（RAG + SSE）

- [ ] `RagService`：按问题路由到 profile / project / article
  - 关键词命中 → 拼装到 Prompt
- [ ] `AiChatController`：SSE 流式输出（`SseEmitter`）
- [ ] Prompt 模板（限定「仅基于资料回答」「第一人称」）
- [ ] 前端 `AI.vue` 聊天 UI（打字机效果）
- [ ] 限流：1 IP / 5 秒 1 次

**P2 完结标准**：打开 `/ai` 能问出「他做过哪些 AI 项目？」并流式得到答案。

---

## 五、发布阶段（1 天）

- [ ] 前端 `npm run build` 产出 `dist/`
- [ ] 后端 `mvn clean package` 产出 JAR
- [ ] 编写 `Dockerfile`（前端 / 后端各一份）
- [ ] `docker-compose.yml`：Redis / backend / frontend(Nginx)（SQLite 文件库随 backend 自动初始化）
- [ ] Nginx 配置：`/api/` 反向代理
- [ ] 启动并测试全链路
- [ ] 撰写 README + 面试讲解稿

---

## 六、每周复盘清单

每天 / 每阶段结束时检查：

- [ ] 本阶段任务全部勾选完成
- [ ] 关键功能录屏 / 截图存档（1-2 分钟核心演示）
- [ ] Git 提交记录清晰（Conventional Commits）
- [ ] 更新 README 的「已完成功能」列表

---

## 七、风险与应对

| 风险 | 应对策略 |
| --- | --- |
| 时间不够 | **砍掉 P2 的 AI 摘要 / 标签**，先做 P0 + AI 聊天最小版 |
| AI 接口不稳定 | 用本地 Ollama / DeepSeek 兜底；失败有降级 |
| Markdown 编辑器复杂 | P1 用 `<textarea>` + 实时预览即可，不引入 Editor.md |
| shadcn-vue 配置繁琐 | 跳过 CLI，手动复制组件源码 |
| 简历 PDF 导出效果差 | 先用 `window.print()` + CSS 媒体查询替代 `html2pdf` |
| Tailwind 暗色模式刷不掉 | 严格用 `dark:` 前缀，避免写死颜色 |

---

## 八、面试准备 Checklist

### 项目能讲清楚

- [ ] 1 分钟项目介绍
- [ ] 5 分钟讲解（架构 + 亮点 + 难点）
- [ ] 15 分钟深挖（任选 2-3 个模块）

### 技术点能答上来

- [ ] Vue 3 Composition API vs Options API
- [ ] Pinia 与 Vuex 的区别
- [ ] Vite 为什么快
- [ ] Tailwind 原子化的优缺点
- [ ] JWT 鉴权流程
- [ ] MyBatis Plus 分页插件原理
- [ ] Redis 缓存击穿 / 雪崩 / 穿透
- [ ] SSE 流式输出原理

### AI 部分加分项

- [ ] Prompt 工程与上下文管理
- [ ] RAG 的简易实现与向量检索升级路径
- [ ] 如何避免 AI 幻觉（Prompt 限定 + 资料外告知）
- [ ] 打字机效果前端如何接收

### 核心差异化问答

- 「为什么不做社区做个人主页？」
  - 求职场景 → 展示个人能力 > 商业产品功能
  - 完整作品 > 半成品社区
- 「AI 助手如何避免幻觉？」
  - Prompt 限定「仅基于已知资料」
  - 资料外问题明确告知
  - 引用追溯（标出引用来源）

---

## 九、提交规范（Conventional Commits）

```
feat: 新功能
fix: 修复
docs: 文档
style: 格式（无逻辑变更）
refactor: 重构
test: 测试
chore: 构建 / 工具
```

示例：

```bash
git commit -m "feat: 实现个人信息展示页"
git commit -m "feat: 接入 AI 个人助手（RAG + SSE）"
git commit -m "docs: 补充数据库设计文档"
```

---

## 十、文件初始化顺序建议

```bash
# 1. 进入项目根目录
cd AI-Tech-Community

# 2. 初始化 git
# ✅ 已完成（2026-10-30 复查确认）：仓库已存在，origin = GitHub Fuljack/AI-Tech-Community，分支 main
git init
echo "node_modules/" > .gitignore
echo "target/" >> .gitignore
echo "dist/" >> .gitignore
echo ".env" >> .gitignore

# 3. 写文档（你已完成）
mkdir docs
# 把 5 份 md 放入 docs/

# 4. 准备初始内容（个人资料 / 项目 / 博客 Markdown）
mkdir content
# content/profile.md
# content/projects/*.md
# content/blog/*.md

# 5. 初始化前端
npm create vite@latest frontend -- --template vue-ts

# 6. 初始化后端
mkdir backend

# 7. 写 docker-compose
touch docker-compose.yml
```

---

## 十一、初始内容建议

在动手写代码前，先把以下内容准备好（Markdown 文件即可）：

```bash
content/
├── profile.md              # 关于我长文
├── projects/
│   ├── ai-chat-assistant.md
│   ├── ai-miniprogram.md
│   ├── ai-comic.md
│   └── other-projects.md
└── blog/
    ├── vue3-practice.md
    ├── spring-boot-notes.md
    ├── ai-agent-explore.md
    └── miniprogram-tips.md
```

> 这些内容既可作为初始数据库 seed 数据，也是 AI 助手的 RAG 知识源。
> **内容准备好了，项目就完成一半了。**
