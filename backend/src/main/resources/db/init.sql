-- ============================================================
-- AI 增强型个人开发者主页 · 数据库初始化脚本
-- 数据库：SQLite 3
-- 引用文档：docs/DATABASE_DESIGN.md
-- 说明：
--   * 本脚本既可被 Spring Boot 启动期执行（spring.sql.init.schema-locations），
--     也可手工执行：sqlite3 tech_community.db < init.sql
--   * SQLite 没有 BOOLEAN/JSON 字段，状态用 INTEGER(0/1)，
--     JSON 列表/对象以 TEXT 存 JSON 字符串。
--   * SQLite 没有「ON UPDATE CURRENT_TIMESTAMP」，更新时间由应用层维护。
--   * SQLite 没有 COMMENT 语法，列含义写在本文件的注释里。
--
-- ⚠️ 幂等性约定（Task-C009 修复）：
--   建表一律用 CREATE TABLE IF NOT EXISTS，索引用 CREATE INDEX IF NOT EXISTS，
--   种子数据一律用 INSERT OR IGNORE + 唯一索引。
--   禁止使用 DROP TABLE —— 否则每次后端重启都会清空管理端写入的内容。
-- ============================================================

-- 打开外键 & WAL（提升并发与一致性）
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

-- ============================================================
-- 1. profile 个人信息表（仅一行）
-- ============================================================
CREATE TABLE IF NOT EXISTS profile (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  name            TEXT    NOT NULL,                       -- 姓名
  title           TEXT    NOT NULL,                       -- 头衔
  avatar          TEXT,                                   -- 头像URL
  intro           TEXT    NOT NULL,                       -- 一句话简介
  about           TEXT    NOT NULL,                       -- 关于我(Markdown)
  location        TEXT,                                   -- 所在地
  email           TEXT,                                   -- 邮箱
  github          TEXT,                                   -- GitHub
  focus           TEXT    NOT NULL DEFAULT '[]',          -- 关注方向 (JSON 数组)
  frontend_stack  TEXT    NOT NULL DEFAULT '[]',          -- 前端技能 (JSON 数组)
  backend_stack   TEXT    NOT NULL DEFAULT '[]',          -- 后端技能 (JSON 数组)
  ai_stack        TEXT    NOT NULL DEFAULT '[]',          -- AI技能 (JSON 数组)
  education       TEXT    NOT NULL DEFAULT '[]',          -- 教育背景 (JSON 数组, Task-C009)
  experience      TEXT    NOT NULL DEFAULT '[]',          -- 工作经历 (JSON 数组, Task-C009)
  update_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_profile_name ON profile(name);

-- ============================================================
-- 2. project 项目展示表
-- ============================================================
CREATE TABLE IF NOT EXISTS project (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  title       TEXT    NOT NULL,                                  -- 项目名
  subtitle    TEXT,                                              -- 副标题
  description TEXT    NOT NULL,                                  -- 简介(Markdown)
  cover       TEXT,                                              -- 封面图
  category    TEXT    NOT NULL,                                  -- 分类
  tech_stack  TEXT    NOT NULL DEFAULT '{}',                     -- 技术栈 (JSON 对象)
  gallery     TEXT    DEFAULT '[]',                              -- 截图 (JSON 数组)
  links       TEXT    DEFAULT '{}',                              -- 外部链接 (JSON 对象)
  highlight   INTEGER NOT NULL DEFAULT 0,                        -- 首页推荐 0否 1是
  sort        INTEGER NOT NULL DEFAULT 0,                        -- 排序
  status      INTEGER NOT NULL DEFAULT 1,                        -- 状态 0隐藏 1显示
  create_time TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_project_title   ON project(title);
CREATE        INDEX IF NOT EXISTS idx_project_category_status ON project(category, status);
CREATE        INDEX IF NOT EXISTS idx_project_status_sort     ON project(status, sort);

-- ============================================================
-- 3. article 博客文章表
-- ============================================================
CREATE TABLE IF NOT EXISTS article (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  title         TEXT    NOT NULL,                                -- 标题
  slug          TEXT    NOT NULL,                                -- URL别名(唯一)
  summary       TEXT,                                            -- 摘要
  content       TEXT    NOT NULL,                                -- Markdown正文
  cover         TEXT,                                            -- 封面图
  category      TEXT    NOT NULL,                                -- 分类
  tags          TEXT    DEFAULT '',                              -- 标签,逗号分隔
  view_count    INTEGER NOT NULL DEFAULT 0,                      -- 浏览数
  reading_time  INTEGER NOT NULL DEFAULT 0,                      -- 阅读时长(分钟)
  status        INTEGER NOT NULL DEFAULT 0,                      -- 状态 0草稿 1已发布 2删除
  ai_summary    TEXT,                                            -- AI摘要
  top           INTEGER NOT NULL DEFAULT 0,                      -- 置顶
  sort          INTEGER NOT NULL DEFAULT 0,                      -- 排序
  create_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_article_slug                ON article(slug);
CREATE        INDEX IF NOT EXISTS idx_article_category_status    ON article(category, status);
CREATE        INDEX IF NOT EXISTS idx_article_status_create_time ON article(status, create_time);

-- ============================================================
-- 4. message 留言表
-- ============================================================
CREATE TABLE IF NOT EXISTS message (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  nickname    TEXT    NOT NULL,                                  -- 昵称
  email       TEXT,                                              -- 邮箱(不公开)
  content     TEXT    NOT NULL,                                  -- 留言内容
  target_type TEXT    NOT NULL,                                  -- 对象类型 home / article
  target_id   INTEGER,                                           -- 对象ID
  ip          TEXT,                                              -- 访客IP
  status      INTEGER NOT NULL DEFAULT 1,                        -- 状态 0隐藏 1显示
  create_time TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE INDEX IF NOT EXISTS idx_message_target               ON message(target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_message_status_create_time   ON message(status, create_time);

-- ============================================================
-- 5. admin 管理端账号表
-- ============================================================
CREATE TABLE IF NOT EXISTS admin (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  username        TEXT    NOT NULL,                              -- 账号(唯一)
  password        TEXT    NOT NULL,                              -- 密码(BCrypt)
  nickname        TEXT,                                          -- 昵称
  last_login_time TEXT,                                          -- 上次登录时间
  last_login_ip   TEXT,                                          -- 上次登录IP
  status          INTEGER NOT NULL DEFAULT 1,                    -- 状态 0禁用 1正常
  create_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_admin_username ON admin(username);

-- ============================================================
-- 6. ai_chat_log AI 对话日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS ai_chat_log (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  session_id    TEXT    NOT NULL,                                -- 会话ID
  question      TEXT    NOT NULL,                                -- 用户问题
  answer        TEXT    NOT NULL,                                -- AI回答
  context_used  TEXT,                                            -- 引用资料 (JSON 数组)
  ip            TEXT,                                            -- 访客IP
  create_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE INDEX IF NOT EXISTS idx_ai_session     ON ai_chat_log(session_id);
CREATE INDEX IF NOT EXISTS idx_ai_create_time ON ai_chat_log(create_time);

-- ============================================================
-- 6.1 sys_config 运行期配置表（Task-D018 · 管理端注入 LLM Key）
--     敏感值（llm.api_key）落库前用 AES-256-GCM 加密，库内只存 enc:v1: 前缀密文。
--     不灌种子数据：未配置时 LLMClient 走兜底话术，配置由管理端 /admin/settings 写入。
-- ============================================================
CREATE TABLE IF NOT EXISTS sys_config (
  config_key   TEXT PRIMARY KEY,                                 -- 配置键，如 llm.api_key
  config_value TEXT,                                             -- 配置值(敏感项为密文)
  updated_at   TEXT    NOT NULL DEFAULT (datetime('now','localtime'))  -- 更新时间
);

-- ============================================================
-- 7. 种子数据
--    一律 INSERT OR IGNORE：表已存在且数据已存在时跳过，不会覆盖管理端修改。
-- ============================================================

-- 7.1 admin（密码 admin123，BCrypt cost=10）
-- 该哈希通过 Hutool BCrypt.hashpw("admin123", 10) 生成，密码原文为 admin123
INSERT OR IGNORE INTO admin (username, password, nickname) VALUES
('admin', '$2a$10$Ll5ttLugTETwjCF0iwHeAOyy0sq4OLOInbNTI76Dxp1y08JK1FYKe', '袁正宇');

-- 7.2 profile
INSERT OR IGNORE INTO profile
  (name, title, avatar, intro, about, location, email, github,
   focus, frontend_stack, backend_stack, ai_stack, education, experience)
VALUES
(
  '袁正宇',
  'Software Engineer · 全栈 / AI 应用',
  '/assets/hero.png',
  '热爱用 Vue3 + Spring Boot 构建完整的全栈作品，专注 AI 应用落地。',
  '# 关于我\n\n## 我是谁\n\n一名 **全栈 / AI 应用开发者**，热爱把零散的想法变成可演示的产品。\n\n## 我在做什么\n\n- 把 Vue3 + TypeScript 用到极致，做体验流畅的前端\n- 用 Spring Boot + SQLite/Redis 搭可靠的后端\n- 用 LLM + RAG 给作品集加上 AI 差异化\n\n## 我的工作流\n\n1. 拿到需求先拆任务\n2. 前端 / 后端 **同步推进**\n3. 用 Docker Compose 一键拉起\n4. 录制 GIF 写进 README，方便面试讲解\n\n## 联系方式\n\n- Email: <me@example.com>\n- GitHub: <https://github.com/yourname>\n',
  '上海',
  'me@example.com',
  'https://github.com/yourname',
  '["Vue3","AI 应用","全栈开发","RAG"]',
  '["Vue3","TypeScript","Vite","Tailwind","Pinia","Vue Router"]',
  '["Spring Boot","MyBatis Plus","SQLite","Redis","JWT"]',
  '["LLM","Prompt Engineering","RAG","LangChain","向量检索"]',
  '[{"school":"某某大学","degree":"软件工程","period":"2018.09 - 2022.06","desc":"主修数据结构与计算机网络，校级 ACM 竞赛二等奖"}]',
  '[{"company":"某某科技有限公司","role":"前端开发工程师","period":"2022.07 - 至今","desc":"负责中后台管理系统前端架构，推动 Vue3 + TypeScript 技术栈落地"}]'
);

-- 7.3 project（3 条）
INSERT OR IGNORE INTO project
  (title, subtitle, description, cover, category, tech_stack, gallery, links, highlight, sort, status)
VALUES
(
  'AI 个人主页助手',
  'Vue3 + Spring Boot + LLM 流式对话',
  '## 项目简介\n\n基于 **个人资料 + 项目 + 博客** 的极简 RAG 助手，用 SSE 流式回答访客提问。\n\n## 核心亮点\n\n- 关键词路由：个人类 → profile，项目类 → project，技术类 → article\n- Prompt 限定「仅基于资料回答」，避免幻觉\n- SSE 流式输出 + 前端打字机渲染\n',
  '/assets/projects/ai-assistant.png',
  'AI',
  '{"frontend":["Vue3","TypeScript","Vite"],"backend":["Spring Boot","MyBatis Plus","Redis"],"ai":["DeepSeek","RAG","SSE"]}',
  '["/assets/projects/ai-assistant-1.png","/assets/projects/ai-assistant-2.png"]',
  '{"github":"https://github.com/yourname/ai-assistant","demo":"#","blog":"/blog/ai-assistant"}',
  1, 100, 1
),
(
  'AI 社交小程序',
  '微信云开发 + AI 角色回复',
  '## 项目简介\n\n微信小程序端的多角色 AI 社交应用，借助微信云开发快速上线。\n\n## 核心亮点\n\n- 多 AI 角色（傲娇 / 温柔 / 学长）人格化回复\n- 云函数聚合 LLM / 存储 / 数据库\n- 一键部署 / 一键上线',
  '/assets/projects/ai-mp.png',
  'MiniProgram',
  '{"frontend":["微信小程序","云开发"],"backend":["云函数","云数据库"],"ai":["OpenAI","Prompt"]}',
  '["/assets/projects/ai-mp-1.png"]',
  '{"github":"https://github.com/yourname/ai-mp","demo":"#"}',
  1, 90, 1
),
(
  'AI 漫画生成器',
  'Stable Diffusion + ComfyUI 工作流',
  '## 项目简介\n\n基于 ComfyUI 工作流搭建的 AI 漫画生成工具，支持自定义角色一致性。\n\n## 核心亮点\n\n- LoRA 角色一致性控制\n- 漫画分镜自动排版\n- 作品导出 PDF',
  '/assets/projects/ai-comic.png',
  'AI',
  '{"frontend":["Vue3","Pinia"],"backend":["FastAPI"],"ai":["Stable Diffusion","ComfyUI","LoRA"]}',
  '[]',
  '{"github":"https://github.com/yourname/ai-comic"}',
  1, 80, 1
);

-- 7.4 article（3 篇）
INSERT OR IGNORE INTO article
  (title, slug, summary, content, cover, category, tags,
   view_count, reading_time, status, top, sort)
VALUES
(
  'Vue3 组合式 API 实战笔记',
  'vue3-composition-api-practice',
  '记录我在项目中大量使用 Composition API 后的常见模式与反模式。',
  '# Vue3 组合式 API 实战笔记\n\n## 为什么用 Composition API\n\n- 逻辑复用更优雅（替代 mixin）\n- 与 TypeScript 配合更顺滑\n- 更好的代码组织\n\n## 常用模式\n\n```ts\nimport { ref, computed } from "vue"\n\nconst count = ref(0)\nconst double = computed(() => count.value * 2)\n```\n\n## 注意事项\n\n- `reactive` 解构会丢失响应式，必要时用 `toRefs`\n- 避免在 `setup` 中滥用副作用',
  '/assets/articles/vue3.png',
  'Frontend',
  'Vue3,TypeScript,组合式API',
  128, 6, 1, 1, 100
),
(
  'Spring Boot 3 项目分层实践',
  'spring-boot-3-layers',
  '把 Spring Boot 3 + MyBatis Plus 工程拆成 controller / service / mapper 三层。',
  '# Spring Boot 3 项目分层实践\n\n## 三层结构\n\n- **controller**：对外暴露 RESTful 接口\n- **service**：业务编排\n- **mapper**：MyBatis Plus 数据访问\n\n## Result 统一响应\n\n```java\npublic class Result<T> {\n    private Integer code;\n    private String message;\n    private T data;\n}\n```\n\n## 全局异常拦截\n\n`@RestControllerAdvice` + `@ExceptionHandler` 一把抓。',
  '/assets/articles/spring-boot.png',
  'Backend',
  'Spring Boot,MyBatis Plus,JWT',
  96, 8, 1, 0, 90
),
(
  '用 RAG 让 LLM 回答更靠谱',
  'rag-llm-in-practice',
  '从 Prompt 限定到简易向量检索，分享我做 AI 助手时的 RAG 实践经验。',
  '# 用 RAG 让 LLM 回答更靠谱\n\n## 为什么需要 RAG\n\nLLM 会一本正经地胡说八道，限定知识边界能极大降低幻觉。\n\n## 极简 RAG 实现\n\n1. 关键词路由\n2. 拼装 Prompt + 引用资料\n3. LLM 流式输出\n\n## 提示词模板\n\n```\n你是 AI 助手，仅基于以下资料回答。\n资料：{context}\n问题：{question}\n```',
  '/assets/articles/rag.png',
  'AI',
  'LLM,RAG,Prompt',
  210, 10, 1, 0, 95
);
