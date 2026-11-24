-- ============================================================
-- V1 · 基线（baseline）—— AI 增强型个人开发者主页
-- 数据库：MySQL 8.0（InnoDB · utf8mb4 · utf8mb4_0900_ai_ci）
-- ============================================================
-- 本文件来源：SQLite 版 V1__baseline.sql（Task-P1 · 由原 db/init.sql 转写）。
-- 随「水平扩展第一步：持久层 SQLite → MySQL」整段改写为 MySQL 方言。
--
-- 为什么沿用 V1 + baseline 配置：
--   MySQL 侧是全新空库，V1 就是它的真正基线，版本号沿用可让
--   docs/ 与迁移目录的版本叙事保持一致（V1 = 初始结构，V2+ = 增量演进）。
--   存量 SQLite 库不执行本脚本，而是「先导数据、再打基线」，
--   见 db/migration/README.md 的「存量数据迁移路径」章节。
--
-- ⚠️ 这是一份**非幂等**脚本：
--   * 不使用 CREATE TABLE IF NOT EXISTS —— 库一旦不是空的，执行必须失败而不是静默跳过，
--     否则「表结构实际与预期不一致」会被悄悄放过。
--   * 种子数据用普通 INSERT（不是 INSERT IGNORE）—— 重复执行会主键/唯一键冲突，
--     这样重复执行的问题会在启动期立刻暴露。
--
-- MySQL 方言改写要点（逐条都可回溯到技术约定）：
--   1) 引擎与字符集：每表显式 ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
--      COLLATE=utf8mb4_0900_ai_ci，不依赖 server 默认值（8.0 默认虽是 utf8mb4，
--      但排序规则在不同安装/镜像间可能被改，显式声明才能保证唯一键大小写语义一致）。
--   2) 主键：SQLite 的 INTEGER PRIMARY KEY AUTOINCREMENT → BIGINT NOT NULL AUTO_INCREMENT，
--      并显式声明 PRIMARY KEY (id)；BIGINT 对齐 Java Long。
--   3) 时间：SQLite 的 TEXT 文本时间 → DATETIME（秒精度，与 Java 侧
--      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss") 完全对齐）。
--      时间**仍由应用层写值**；这里保留 DEFAULT CURRENT_TIMESTAMP 只作 INSERT 缺省兜底，
--      刻意**不写 ON UPDATE CURRENT_TIMESTAMP**——更新时间由业务代码显式赋值，
--      否则任何一条 UPDATE（哪怕是改浏览量）都会篡改 update_time。
--   4) 布尔/状态：原 INTEGER 0/1 语义不变，改用 INT（不用 TINYINT(1)，避免驱动把它映射成 Boolean）。
--   5) 存 JSON 的字段：仍是 TEXT（MySQL 的 JSON 类型会重排键、去空格、去重复键，
--      与「应用层用 Jackson 序列化、原样读回」的约定冲突），序列化仍在应用层。
--      TEXT 列在 MySQL 旧版本不能有常量默认值，8.0.13+ 支持**表达式默认值**，
--      故写作 DEFAULT ('[]') / DEFAULT ('{}')（括号不能省）。
--   6) 索引：原 CREATE INDEX 拆成表内 UNIQUE KEY / KEY。
--      索引名沿用原命名（MySQL 索引名只需表内唯一，不存在 SQLite 的全局唯一限制）。
--   7) 文本列长度：SQLite 无长度约束，MySQL 必须给上限。取值按「业务上限 + 余量」设定：
--      slug 收到 191 —— 唯一索引在 utf8mb4 下单字符占 4 字节，191*4=764B，
--      远低于 InnoDB 3072B 的索引键上限（256 会踩线，1024 会直接报错）。
--      正文字段用 MEDIUMTEXT（16MB）：Markdown 长文不会被 TEXT 的 64KB 悄悄截断。
--
-- 适用范围（Flyway 语义）：
--   * 全新空库（正常部署）：Flyway 检测到 schema 为空 → 直接执行本脚本 →
--     建 7 表 + 12 索引 + 种子数据，随后在 flyway_schema_history 写入 (version=1, success=1, type=SQL)。
--   * 已导入存量 SQLite 数据、尚无 flyway_schema_history 的库：
--     由 spring.flyway.baseline-on-migrate=true + baseline-version=1 打基线，
--     只写 (version=1, type=BASELINE)，**不执行本脚本**，不会重复建表、不会覆盖数据。
--
-- 约定：本脚本一旦发布（进入任何环境）即冻结，禁止回头修改；
--      后续变更一律新增 V2__xxx.sql、V3__xxx.sql。
-- ============================================================

-- ============================================================
-- 1. profile 个人信息表（仅一行）
-- ============================================================
CREATE TABLE profile (
  id              BIGINT   NOT NULL AUTO_INCREMENT           COMMENT '主键',
  name            VARCHAR(64)  NOT NULL                      COMMENT '姓名',
  title           VARCHAR(128) NOT NULL                      COMMENT '头衔',
  avatar          VARCHAR(1024)          DEFAULT NULL        COMMENT '头像URL',
  intro           VARCHAR(1024) NOT NULL                     COMMENT '一句话简介',
  about           MEDIUMTEXT    NOT NULL                     COMMENT '关于我（Markdown）',
  location        VARCHAR(128)           DEFAULT NULL        COMMENT '所在地',
  email           VARCHAR(255)           DEFAULT NULL        COMMENT '邮箱',
  github          VARCHAR(512)           DEFAULT NULL        COMMENT 'GitHub 主页',
  focus           TEXT     NOT NULL DEFAULT ('[]')           COMMENT '关注方向（JSON 数组）',
  frontend_stack  TEXT     NOT NULL DEFAULT ('[]')           COMMENT '前端技术栈（JSON 数组）',
  backend_stack   TEXT     NOT NULL DEFAULT ('[]')           COMMENT '后端技术栈（JSON 数组）',
  ai_stack        TEXT     NOT NULL DEFAULT ('[]')           COMMENT 'AI 技术栈（JSON 数组）',
  education       TEXT     NOT NULL DEFAULT ('[]')           COMMENT '教育经历（JSON 数组）',
  experience      TEXT     NOT NULL DEFAULT ('[]')           COMMENT '工作经历（JSON 数组）',
  update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_profile_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='个人信息表（单行）';

-- ============================================================
-- 2. project 项目展示表
-- ============================================================
CREATE TABLE project (
  id          BIGINT   NOT NULL AUTO_INCREMENT               COMMENT '主键',
  title       VARCHAR(255) NOT NULL                          COMMENT '项目名称',
  subtitle    VARCHAR(512)          DEFAULT NULL             COMMENT '副标题',
  description MEDIUMTEXT        NOT NULL                     COMMENT '项目介绍（Markdown）',
  cover       VARCHAR(1024)         DEFAULT NULL             COMMENT '封面URL',
  category    VARCHAR(64) NOT NULL                           COMMENT '分类',
  tech_stack  TEXT     NOT NULL DEFAULT ('{}')               COMMENT '技术栈（JSON 对象）',
  gallery     TEXT              DEFAULT ('[]')               COMMENT '图集（JSON 数组）',
  links       TEXT              DEFAULT ('{}')               COMMENT '相关链接（JSON 对象）',
  highlight   INT      NOT NULL DEFAULT 0                    COMMENT '是否精选 0否 1是',
  sort        INT      NOT NULL DEFAULT 0                    COMMENT '排序值（越大越前）',
  status      INT      NOT NULL DEFAULT 1                    COMMENT '状态 0下架 1上架',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP    COMMENT '创建时间（应用层维护）',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP    COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_title (title),
  KEY idx_project_category_status (category, status),
  KEY idx_project_status_sort (status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目展示表';

-- ============================================================
-- 3. article 博客文章表
-- ============================================================
CREATE TABLE article (
  id           BIGINT   NOT NULL AUTO_INCREMENT              COMMENT '主键',
  title        VARCHAR(255) NOT NULL                         COMMENT '标题',
  slug         VARCHAR(191) NOT NULL                         COMMENT 'URL 短标识（唯一）',
  summary      VARCHAR(1024)        DEFAULT NULL             COMMENT '摘要',
  content      MEDIUMTEXT        NOT NULL                    COMMENT '正文（Markdown）',
  cover        VARCHAR(1024)        DEFAULT NULL             COMMENT '封面URL',
  category     VARCHAR(64) NOT NULL                          COMMENT '分类',
  tags         VARCHAR(512) NOT NULL DEFAULT ''              COMMENT '标签（逗号分隔）',
  view_count   INT      NOT NULL DEFAULT 0                   COMMENT '浏览量',
  reading_time INT      NOT NULL DEFAULT 0                   COMMENT '预计阅读分钟数',
  status       INT      NOT NULL DEFAULT 0                   COMMENT '状态 0草稿 1发布',
  ai_summary   TEXT              DEFAULT NULL                COMMENT 'AI 摘要',
  top          INT      NOT NULL DEFAULT 0                   COMMENT '是否置顶 0否 1是',
  sort         INT      NOT NULL DEFAULT 0                   COMMENT '排序值',
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间（应用层维护）',
  update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_article_slug (slug),
  KEY idx_article_category_status (category, status),
  KEY idx_article_status_create_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='博客文章表';

-- ============================================================
-- 4. message 留言表
-- ============================================================
CREATE TABLE message (
  id          BIGINT   NOT NULL AUTO_INCREMENT               COMMENT '主键',
  nickname    VARCHAR(64) NOT NULL                           COMMENT '昵称',
  email       VARCHAR(255)         DEFAULT NULL              COMMENT '邮箱（不公开）',
  content     TEXT     NOT NULL                              COMMENT '留言内容',
  target_type VARCHAR(32) NOT NULL                           COMMENT '对象类型 home / article',
  target_id   BIGINT               DEFAULT NULL              COMMENT '对象ID',
  ip          VARCHAR(64)          DEFAULT NULL              COMMENT '访客IP',
  status      INT      NOT NULL DEFAULT 1                    COMMENT '状态 0隐藏 1显示',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP    COMMENT '创建时间（应用层维护）',
  PRIMARY KEY (id),
  KEY idx_message_target (target_type, target_id),
  KEY idx_message_status_create_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='访客留言表';

-- ============================================================
-- 5. admin 管理端账号表
-- ============================================================
CREATE TABLE admin (
  id              BIGINT   NOT NULL AUTO_INCREMENT           COMMENT '主键',
  username        VARCHAR(64)  NOT NULL                      COMMENT '账号（唯一）',
  password        VARCHAR(128) NOT NULL                      COMMENT '密码（BCrypt 哈希）',
  nickname        VARCHAR(64)           DEFAULT NULL         COMMENT '昵称',
  last_login_time DATETIME              DEFAULT NULL         COMMENT '上次登录时间（应用层维护）',
  last_login_ip   VARCHAR(64)           DEFAULT NULL         COMMENT '上次登录IP',
  status          INT      NOT NULL DEFAULT 1                COMMENT '状态 0禁用 1正常',
  create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（应用层维护）',
  update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理端账号表';

-- ============================================================
-- 6. ai_chat_log AI 对话日志表
--    无对应实体/Mapper（RAG 禁止检索本表），保留表结构以兼容历史数据与后续埋点。
-- ============================================================
CREATE TABLE ai_chat_log (
  id           BIGINT   NOT NULL AUTO_INCREMENT              COMMENT '主键',
  session_id   VARCHAR(128) NOT NULL                         COMMENT '会话ID',
  question     TEXT     NOT NULL                             COMMENT '用户问题',
  answer       MEDIUMTEXT NOT NULL                           COMMENT 'AI回答',
  context_used TEXT              DEFAULT NULL                COMMENT '引用资料（JSON 数组）',
  ip           VARCHAR(64)          DEFAULT NULL             COMMENT '访客IP',
  create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间（应用层维护）',
  PRIMARY KEY (id),
  KEY idx_ai_session (session_id),
  KEY idx_ai_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 对话日志表';

-- ============================================================
-- 7. sys_config 运行期配置表（Task-D018 · 管理端注入 LLM Key）
--    敏感值（llm.api_key）落库前用 AES-256-GCM 加密，库内只存 enc:v1: 前缀密文。
--    不灌种子数据：未配置时 LLMClient 走兜底话术，配置由管理端 /admin/settings 写入。
-- ============================================================
CREATE TABLE sys_config (
  config_key   VARCHAR(128) NOT NULL                         COMMENT '配置键，如 llm.api_key',
  config_value TEXT             DEFAULT NULL                 COMMENT '配置值（敏感项为密文）',
  updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运行期配置表';

-- ============================================================
-- 8. 种子数据（仅随基线执行一次；后续一律由管理端维护，脚本不再插入）
-- ============================================================

-- 8.1 admin（密码 admin123，BCrypt cost=10）
-- 哈希由 Hutool BCrypt.hashpw("admin123", 10) 生成
INSERT INTO admin (username, password, nickname) VALUES
('admin', '$2a$10$Ll5ttLugTETwjCF0iwHeAOyy0sq4OLOInbNTI76Dxp1y08JK1FYKe', '袁正宇');

-- 8.2 profile（1 行）
INSERT INTO profile
  (name, title, avatar, intro, about, location, email, github,
   focus, frontend_stack, backend_stack, ai_stack, education, experience)
VALUES
(
  '袁正宇',
  'Software Engineer · 全栈 / AI 应用',
  '',
  '热爱用 Vue3 + Spring Boot 构建完整的全栈作品，专注 AI 应用落地。',
  '# 关于我\n\n## 我是谁\n\n一名 **全栈 / AI 应用开发者**，热爱把零散的想法变成可演示的产品。\n\n## 我在做什么\n\n- 把 Vue3 + TypeScript 用到极致，做体验流畅的前端\n- 用 Spring Boot + MySQL/Redis 搭可靠的后端\n- 用 LLM + RAG 给作品集加上 AI 差异化\n\n## 我的工作流\n\n1. 拿到需求先拆任务\n2. 前端 / 后端 **同步推进**\n3. 用 Docker Compose 一键拉起\n4. 录制 GIF 写进 README，方便面试讲解\n\n## 联系方式\n\n- Email: <me@example.com>\n- GitHub: <https://github.com/yourname>\n',
  '上海',
  'me@example.com',
  'https://github.com/yourname',
  '["Vue3","AI 应用","全栈开发","RAG"]',
  '["Vue3","TypeScript","Vite","Tailwind","Pinia","Vue Router"]',
  '["Spring Boot","MyBatis Plus","MySQL","Redis","JWT"]',
  '["LLM","Prompt Engineering","RAG","LangChain","向量检索"]',
  '[{"school":"某某大学","degree":"软件工程","period":"2018.09 - 2022.06","desc":"主修数据结构与计算机网络，校级 ACM 竞赛二等奖"}]',
  '[{"company":"某某科技有限公司","role":"前端开发工程师","period":"2022.07 - 至今","desc":"负责中后台管理系统前端架构，推动 Vue3 + TypeScript 技术栈落地"}]'
);

-- 8.3 project（3 条）
INSERT INTO project
  (title, subtitle, description, cover, category, tech_stack, gallery, links, highlight, sort, status)
VALUES
(
  'AI 个人主页助手',
  'Vue3 + Spring Boot + LLM 流式对话',
  '## 项目简介\n\n基于 **个人资料 + 项目 + 博客** 的极简 RAG 助手，用 SSE 流式回答访客提问。\n\n## 核心亮点\n\n- 关键词路由：个人类 → profile，项目类 → project，技术类 → article\n- Prompt 限定「仅基于资料回答」，避免幻觉\n- SSE 流式输出 + 前端打字机渲染\n',
  '',
  'AI',
  '{"frontend":["Vue3","TypeScript","Vite"],"backend":["Spring Boot","MyBatis Plus","Redis"],"ai":["DeepSeek","RAG","SSE"]}',
  '[]',
  '{"github":"https://github.com/yourname/ai-assistant","demo":"#","blog":"/blog/ai-assistant"}',
  1, 100, 1
),
(
  'AI 社交小程序',
  '微信云开发 + AI 角色回复',
  '## 项目简介\n\n微信小程序端的多角色 AI 社交应用，借助微信云开发快速上线。\n\n## 核心亮点\n\n- 多 AI 角色（傲娇 / 温柔 / 学长）人格化回复\n- 云函数聚合 LLM / 存储 / 数据库\n- 一键部署 / 一键上线',
  '',
  'MiniProgram',
  '{"frontend":["微信小程序","云开发"],"backend":["云函数","云数据库"],"ai":["OpenAI","Prompt"]}',
  '[]',
  '{"github":"https://github.com/yourname/ai-mp","demo":"#"}',
  1, 90, 1
),
(
  'AI 漫画生成器',
  'Stable Diffusion + ComfyUI 工作流',
  '## 项目简介\n\n基于 ComfyUI 工作流搭建的 AI 漫画生成工具，支持自定义角色一致性。\n\n## 核心亮点\n\n- LoRA 角色一致性控制\n- 漫画分镜自动排版\n- 作品导出 PDF',
  '',
  'AI',
  '{"frontend":["Vue3","Pinia"],"backend":["FastAPI"],"ai":["Stable Diffusion","ComfyUI","LoRA"]}',
  '[]',
  '{"github":"https://github.com/yourname/ai-comic"}',
  1, 80, 1
);

-- 8.4 article（3 篇正式种子）
INSERT INTO article
  (title, slug, summary, content, cover, category, tags,
   view_count, reading_time, status, top, sort)
VALUES
(
  'Vue3 组合式 API 实战笔记',
  'vue3-composition-api-practice',
  '记录我在项目中大量使用 Composition API 后的常见模式与反模式。',
  '# Vue3 组合式 API 实战笔记\n\n## 为什么用 Composition API\n\n- 逻辑复用更优雅（替代 mixin）\n- 与 TypeScript 配合更顺滑\n- 更好的代码组织\n\n## 常用模式\n\n```ts\nimport { ref, computed } from "vue"\n\nconst count = ref(0)\nconst double = computed(() => count.value * 2)\n```\n\n## 注意事项\n\n- `reactive` 解构会丢失响应式，必要时用 `toRefs`\n- 避免在 `setup` 中滥用副作用',
  '',
  'Frontend',
  'Vue3,TypeScript,组合式API',
  128, 6, 1, 1, 100
),
(
  'Spring Boot 3 项目分层实践',
  'spring-boot-3-layers',
  '把 Spring Boot 3 + MyBatis Plus 工程拆成 controller / service / mapper 三层。',
  '# Spring Boot 3 项目分层实践\n\n## 三层结构\n\n- **controller**：对外暴露 RESTful 接口\n- **service**：业务编排\n- **mapper**：MyBatis Plus 数据访问\n\n## Result 统一响应\n\n```java\npublic class Result<T> {\n    private Integer code;\n    private String message;\n    private T data;\n}\n```\n\n## 全局异常拦截\n\n`@RestControllerAdvice` + `@ExceptionHandler` 一把抓。',
  '',
  'Backend',
  'Spring Boot,MyBatis Plus,JWT',
  96, 8, 1, 0, 90
),
(
  '用 RAG 让 LLM 回答更靠谱',
  'rag-llm-in-practice',
  '从 Prompt 限定到简易向量检索，分享我做 AI 助手时的 RAG 实践经验。',
  '# 用 RAG 让 LLM 回答更靠谱\n\n## 为什么需要 RAG\n\nLLM 会一本正经地胡说八道，限定知识边界能极大降低幻觉。\n\n## 极简 RAG 实现\n\n1. 关键词路由\n2. 拼装 Prompt + 引用资料\n3. LLM 流式输出\n\n## 提示词模板\n\n```\n你是 AI 助手，仅基于以下资料回答。\n资料：{context}\n问题：{question}\n```',
  '',
  'AI',
  'LLM,RAG,Prompt',
  210, 10, 1, 0, 95
);
