---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_54fdbd0ce83111f1a20652540072b1e8
    ReservedCode1: QD+nEIWpYOvTp9XAD7pGdL3PfxfLMPyg7Z1rKSOGdRao7Q5872aCU8tahnpS3AlM285N6x+HJA0Zl+cxd5t/nQIyNY665V4TjzjsFBKaZcrjc8pG8KtGmlM1rS2slXxJB5iUGQPE1GljSsZzP0vwiwYZHLJmUc3Cf7neiPOC/8f04sxXfx47X0hA3YM=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_54fdbd0ce83111f1a20652540072b1e8
    ReservedCode2: QD+nEIWpYOvTp9XAD7pGdL3PfxfLMPyg7Z1rKSOGdRao7Q5872aCU8tahnpS3AlM285N6x+HJA0Zl+cxd5t/nQIyNY665V4TjzjsFBKaZcrjc8pG8KtGmlM1rS2slXxJB5iUGQPE1GljSsZzP0vwiwYZHLJmUc3Cf7neiPOC/8f04sxXfx47X0hA3YM=
---





# 开发计划（AI 增强型个人开发者主页）

> **核心原则**：**先把「个人作品集」做完整，再加 AI 差异化**。
> **预期节奏**：P0（1-2 周）→ P1（1 周）→ P2（1 周）即可上线演示。

---

## 一、阶段总览

| 阶段 | 目标 | 周期 | 完成标志 |
| --- | --- | --- | --- |
| **P0** | 完整可演示版本 | 第 1-7 天 | 首页 + 项目 + 博客能展示给面试官 |
| **P1** | 完善与体验增强 | 第 8-10 天 | 简历页、留言板、博客编辑器 |
| **P2** | AI 差异化 | 第 11-14 天 | AI 个人助手（**访问者无需登录即可用**） |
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
- [x] `ProjectDetailView.vue`：完整介绍（description Markdown 渲染）+ 技术栈 + Gallery + 链接
  - 勘误（2026-11-13）：此前详情页封面位渲染的是深色纯色块而非真实封面图，本轮已改为 `AppImage` 渲染 `project.cover`，并补加载失败兜底
- [x] 调用 `GET /api/projects` 和 `GET /api/projects/{id}`

**产出**：项目可浏览、可点开详情

### Day 4-5：博客系统 · ✅ 已完成（2026-08-28）

**目标**：博客列表 + 博客详情 + Markdown 体验

- [x] `ArticlesView.vue`：文章列表（分类筛选 + 标签筛选 + 关键字搜索 + 分页器）
- [x] `ArticleCard.vue`：标题 + 摘要 + 标签
  - 勘误（2026-11-13）：原标注为「封面 + 标题 + 摘要 + 标签」与事实不符——`ArticleCard.vue` 当时**并未渲染 `article.cover`**，本轮已补上 16:9 封面区（`AppImage`），`ArticleDetailView.vue` 同步补齐封面位与加载失败兜底
- [x] `ArticleDetailView.vue`：
  - `MarkdownViewer.vue` 组件：markdown-it + GFM + front-matter + 标题锚点
  - `ArticleTOC.vue` 自动生成目录（H2/H3）+ 滚动联动 + 点击跳转
  - 阅读进度条（VueUse `useScroll`）
- [x] 后端 Article 模块 + 浏览量 Redis 计数（详情接口 INCR，DB 兜底；定时落库作为后续 P1 优化）

**产出**：博客列表/详情/TOC/阅读进度条/浏览量 +1 全部跑通；详情接口实测 viewCount 210 → 211 → 212。

### Day 6：后端骨架 + Profile / Project

**目标**：Spring Boot 跑起来 + Profile / Project 模块

- [x] 初始化 `backend/`：Spring Boot 3 + MyBatis Plus + SQLite + Redis（持久层已于 2026-11-24 迁至 MySQL 8.0，见 Task-E021）
- [x] 项目结构：`controller / service / mapper / entity / dto / config / utils / common`
- [x] 配置 SQLite / Redis / MyBatis Plus 分页插件（`DbType.SQLITE`，2026-11-24 已改为 `DbType.MYSQL`）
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

### Day 10：体验优化 · ✅ 已完成

- [x] 暗色模式切换（= Task-C014 主题切换，M12）—— `darkMode: 'class'` + `stores/theme.ts`（light/dark/system）+ `ThemeToggle` + 全站 `dark:` 变体
- [x] 首页 Hero 动画（@vueuse/motion）—— 6 处 stagger 进场 + 三层滚动视差
- [x] 路由懒加载
- [x] 图片懒加载（`loading="lazy"`）
- [x] 搜索功能（Task-C013 / M7）：`SearchBar` 300ms 防抖 + 关键字高亮 + 结果分组（项目 / 文章）
- [x] 全站导航栏（`SiteNav` + `SiteLayout`）：顶部导航 + logo 回首页 + 移动端抽屉，404 页纳入（**Task-D019 已移除顶栏**，改为左上「返回首页」浮动入口 + 首页锚点叙事）
- [x] SEO（动态 title / description）—— `router.afterEach` + 详情页数据驱动覆盖 + `<meta description>`

**P1 完结标准**：作品集所有内容展示完整，作者可维护，访客体验流畅。

---

## 四、P2：第三阶段（差异化，4 天）

> **⚠️ P2 范围已于 2026-11-04 收缩：只做 AI 个人助手（M6），并且做成访问者可用（无需登录）的公开能力。** 原 Day 12「AI 文章摘要 + 自动标签」整体取消，腾出的时间用于把 AI 助手做扎实。详见 [PROJECT_DESIGN.md](./PROJECT_DESIGN.md) § 三 / § 六、[FUNCTION_REQUIREMENTS.md](./FUNCTION_REQUIREMENTS.md) § 三.3 / F06。

### Day 11：LLM 接入（Task-D015）· ✅ 已完成（2026-11-05）

- [x] 选模型：DeepSeek / GPT-4o / 通义千问（OpenAI 兼容协议）—— 默认 `deepseek-chat`（`LLM_BASE_URL` / `LLM_MODEL` 可换）
- [x] 后端 `LLMClient`：调用 `/v1/chat/completions`（`stream=true`）
- [x] Key 走**环境变量** `LLM_API_KEY`（`application.yml` 用 `${LLM_API_KEY:}` 占位，禁止硬编码）
- [x] `isAvailable()`：未配置 key 时返回 false，上层直接走兜底话术
- [x] 失败兜底（超时 / 401 / 429 / 5xx）+ 日志打码 `sk-***`（连接 5s / 首 token 20s / 整体 60s）

### Day 12：~~AI 文章摘要 + 自动标签~~ · ❌ 已取消

> **状态：取消（2026-11-04）**。`AiSummaryService` / `AiTagService`、`POST /api/admin/ai/summary`、`POST /api/admin/ai/tags`、文章发布时自动调用 —— **一律不实现**。
> 理由：调用发生在管理端，访客完全无感，不构成差异化；且自动标签不可控会污染博客标签体系。
> `article.ai_summary` / `article.tags` **字段保留**，改为作者在后台编辑器手填（`ai_summary` 留空则详情页不展示该区块）。
> 原 Day 12 的工时并入 Day 13-14。

### Day 12-14：AI 个人助手（RAG + SSE · 访问者可用）· ✅ 已完成（2026-11-05）

- [x] `RagService`：按问题路由到 profile（整篇）/ project（关键词 top5）/ article（关键词 top3）
  - 上下文总预算 ≤ 2500 字；零命中不调 LLM，直接回「这个暂时没有提到」
- [x] `AiChatController`：`POST /api/ai/chat` **公开无鉴权**（不在 `AuthInterceptor` 范围）+ `SseEmitter` 流式
  - 帧序：`sessionId` → `content` × N → `references` → `[DONE]`；每 15s 一次 `:ping` 心跳
- [x] 无账号会话：`crypto.randomUUID()` + `sessionStorage`，上下文存 Redis `ai:chat:ctx:{sessionId}`（最近 3 轮 / TTL 1800s），**不落库 `ai_chat_log`**
- [x] Prompt 模板（`<<< >>>` 包裹资料做结构隔离，限定「仅基于资料回答」「第一人称」「200 字内」）
- [x] 三级限流：`ai:chat:lock:{ip}` 5s（42902）→ 单 IP 日 30 次（42903）→ 全站日 500 次（42903）
- [x] 前端 `/ai` 页面（`AIChatView.vue`）：推荐问题 + 消息列表 + `fetch + ReadableStream` 解析 SSE + 打字机 + 引用卡片跳转 + 停止生成
- [x] 安全：`markdown-it({html:false})`、引用标题转义、API Key 不进前端
- [x] 联调与验收（Task-D017-4）：42903 两类额度 / 停 Redis 降级 / 无 token 全链路 / XSS 与渲染安全留证 + 性能优化（`AIChatView` 路由级懒加载、`MarkdownViewer` 与 `html2pdf` code-splitting，路由静态链路体积最多 -281 KB）

**P2 完结标准（已达成）**：**未登录**状态打开 `/ai`，能问出「他做过哪些 AI 项目？」并流式得到答案，引用卡片可点进项目详情；触发限流有友好提示；LLM 挂掉不白屏。

---

### Day 15：图片本地存储 + 管理页媒体库 · ✅ 已完成（2026-11-13）

**目标**：不租云 OSS，图片落在服务器本地磁盘，头像与各类封面全部由管理页控制

- [x] 后端图片存储：`POST /api/admin/upload/image`、`GET /api/admin/upload/list`、`DELETE /api/admin/upload/file`
  - 落盘路径 `/uploads/yyyy/MM/{uuid}.{ext}`；扩展名白名单 jpg/jpeg/png/webp/gif + 文件魔数校验，禁收 svg，单文件 ≤5MB
  - 路径参数一律校验落在 `UPLOAD_DIR` 内，防目录穿越；被 profile.avatar / project.cover / project.gallery / article.cover 引用时拒绝删除（409）
- [x] 头像保存接口 `PUT /api/admin/profile/avatar`（`/uploads/...` 相对路径、http(s) 外链、空串清空三种入参）
- [x] Nginx `/uploads/` 静态直出（HTTP + HTTPS 双实例），后端 `UploadStaticConfig` 覆盖本地 dev 场景
- [x] 前端 `api/upload.ts` 封装三个上传接口
- [x] 前端统一媒体库选图组件：`MediaLibraryDialog.vue`（浏览 `/uploads` 已有文件、当场上传、搜索分页、删除）
  - 包装组件 `ImageField.vue`（单图：媒体库 + 手填 URL 兼容外链）、`GalleryField.vue`（多图：增删 + 顺序调整 + 去重）
  - 空状态给出明确指引（说明可当场上传或由运维拷入 `uploads/` 目录）
- [x] 四个入口全部接入：管理端个人资料头像（新增 `/admin/profile` 页面 + 侧栏入口）、项目封面、项目 Gallery、文章封面；手填 URL 输入框保留
- [x] 前台渲染修复：`AppImage.vue` 统一图片组件（空值占位 + 加载失败兜底 +「可在管理后台上传」提示），`ArticleCard.vue` / `ArticleDetailView.vue` 补文章封面，`ProjectDetailView.vue` 深色纯色块改真实封面，`MarkdownViewer.vue` 正文图兜底
- [x] 清理种子数据：`init.sql` 与运行库中 10 个指向不存在 `/assets/*.png` 的字段（1 头像 / 3 项目封面 / 3 项目 Gallery / 3 文章封面）统一置空为 `''`、Gallery 置 `[]`，前台改为统一占位样式

**产出**：管理页可上传并选中图片、封面与头像即时生效；前台无图不再静默破图

---

## 五、发布阶段（1 天）

- [x] 前端 `npm run build` 产出 `dist/`
- [x] 后端 `mvn clean package` 产出 JAR
- [x] 编写 `Dockerfile`（前端 / 后端各一份）
- [x] `docker-compose.yml`：MySQL / Redis 主从哨兵 / backend / frontend(Nginx)（MySQL 空库由 Flyway 首次启动自动建表）
- [x] Nginx 配置：`/api/` 反向代理（含 `/api/ai/chat` SSE 关闭缓冲）
- [x] 持久层由 SQLite 迁回 MySQL 8.0（Task-E021，2026-11-24，水平扩展第一步）：Flyway 版本化迁移、`mysql` 服务入 compose（健康检查 + 数据卷 + `depends_on: service_healthy`）、backend 连接信息走 `MYSQL_*` 环境变量、MyBatis-Plus 方言改 `DbType.MYSQL`、契约测试改用 H2（`MODE=MySQL`）
- [x] 容器内 MySQL 真实读写验证（2026-11-25 实测）：`docker compose up -d` 后 backend 日志 `Successfully applied 1 migration`，容器内真实读写通过
- [x] 启动并测试全链路（2026-11-26 实测）：八组服务全部 `Up (healthy)`，`/api/profile`、`/api/test/redis`、`/api/ai/chat` SSE、限流 42902、uploads 跨副本共享均验证通过
- [ ] 撰写 README + 面试讲解稿

- [x] Redis 由单节点升级为 Sentinel 主从（Task-E023，2026-11-26，水平扩展第三步）：`redis`（主）+ `redis-replica-1/2` + `redis-sentinel-1/2`（`quorum=2`）、数据卷改命名卷、`application.yml` 增可选 `spring.data.redis.sentinel.{master,nodes}`（留空回退单机直连）、`.env.example` 补 `REDIS_SENTINEL_*` 与 `REDIS_HOST_PORT=6380`；`sentinel failover` 30 秒内完成切换，后端零重启自动跟随新主
- [ ] 编排切 Docker Swarm / K8s —— 第三步的可选分支，当前仍为单机 `docker compose`；切 K8s 前需先补探针、资源限额与配置中心

> Task-E018 部署说明见 [DEPLOYMENT.md](./DEPLOYMENT.md)；Task-E021（迁 MySQL）的脚本约定见 [backend/src/main/resources/db/migration/README.md](../backend/src/main/resources/db/migration/README.md)。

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
| 时间不够 | P2 已收缩为「仅 AI 助手」；若仍紧张，**先保单轮问答 + 流式输出**，多轮上下文与引用卡片后置 |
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
*（内容由AI生成，仅供参考）*
*（内容由AI生成，仅供参考）*
*（内容由AI生成，仅供参考）*
