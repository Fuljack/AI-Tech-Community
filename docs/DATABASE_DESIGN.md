# 数据库设计文档（AI 增强型个人开发者主页）

> 数据库：**SQLite 3**（单文件库 `backend/data/tech_community.db`）
> 字符集：UTF-8
> 命名规范：表名小写 + 下划线，字段小写 + 下划线
> 选型理由：个人作品集场景下数据量小、无并发写压力，SQLite 零运维、单文件易备份易演示，省去 MySQL 安装与服务；JSON 字段以 `TEXT` 存 JSON 字符串（应用层序列化），足够覆盖「技术栈列表 / 项目截图 / 链接组」等灵活结构。

---

## 一、ER 总览

```
┌────────────┐         ┌────────────┐         ┌────────────┐
│   profile  │         │  project   │         │  article   │
│  (个人)    │         │  (项目)    │         │  (博客)    │
└────────────┘         └────────────┘         └──────┬─────┘
                                                     │1
                                              ┌──────▼──────┐
                                              │  message    │1      N ┌────────────┐
                                              │  (留言)     ├───────►│   tag      │
                                              └────────────┘        │  (标签)    │
                                                                    └────────────┘

└─ admin (管理端登录账号，访客无需注册)
```

> **简化原则**：访客无需账号，只有管理端 1 个 / 少量管理员账号。

---

## 二、SQLite 与 MySQL 关键差异（迁移须知）

| 维度 | MySQL 8 | SQLite 3 |
| --- | --- | --- |
| 字段类型 | `BIGINT / JSON / TEXT / DATETIME` | `INTEGER / TEXT`，无原生 JSON / BOOLEAN / DATETIME |
| 主键自增 | `BIGINT AUTO_INCREMENT` | `INTEGER PRIMARY KEY AUTOINCREMENT` |
| 时间默认值 | `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` | `DEFAULT (datetime('now','localtime'))`，**无 ON UPDATE**，由应用层维护 |
| 列注释 | `COMMENT 'xxx'` | 不支持，写在 SQL 注释里 |
| 引擎 / 字符集 | `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4` | 不支持，UTF-8 内建 |
| JSON 字段 | 原生 `JSON` 类型 | 用 `TEXT` 存 JSON 字符串，应用层 `JSON.parse` / `JSON.stringify` |
| 事务 / 并发 | 强事务、行级锁、MVCC | 串行写、文件级锁；**单进程写并发足够**，多进程需加锁或迁回 PG/MySQL |
| `LIKE` | `%kw%` 全文检索弱 | `%kw%` 同 MySQL，可后续接 FTS5 虚拟表 |
| 大文件 | 单表数亿行 | 单库 < 几十 GB；本作品集 < 100 MB |

> 项目内 MyBatis Plus 已切到 `DbType.SQLITE`，分页插件自动生成 `LIMIT ? OFFSET ?`。

---

## 三、表设计

### 3.1 profile（个人信息表）

> **全站只有 1 行**：单一管理员自身的个人信息。无 id 设计冗余。

> ✅ **迁移已由 Flyway 接管（2026-11-17，P1-⑦）**：DDL 与种子统一写在 `db/migration/V1__baseline.sql`，
> 由 Flyway 按版本号执行**且只执行一次**，执行记录落在 `flyway_schema_history` 表；
> `spring.sql.init.mode` 已置 `never`，旧的 `db/init.sql` 与手写的 `config/SchemaMigration.java` 一并删除。
> 后续结构变更一律新增 `V<版本>__<说明>.sql`（**非幂等**写法：`CREATE TABLE` / `ALTER TABLE ADD COLUMN` / `INSERT`），
> **已发布脚本冻结，禁止回头修改**；也不再手写启动期加列代码。
> 既有库（存在业务表但无 `flyway_schema_history`）首次启动按 `baseline-on-migrate=true` + `baseline-version=1` 打基线，
> **V1 不会重跑、数据不丢**；空库则正常执行 V1 建表 + 灌种子。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTOINCREMENT | 主键（实际只取 1） |
| name | TEXT | NOT NULL | 姓名 |
| title | TEXT | NOT NULL | 头衔（如 Software Engineer） |
| avatar | TEXT | DEFAULT NULL | 头像 URL |
| intro | TEXT | NOT NULL | 一句话简介 |
| about | TEXT | NOT NULL | 关于我（Markdown） |
| location | TEXT | DEFAULT NULL | 所在地 |
| email | TEXT | DEFAULT NULL | 邮箱 |
| github | TEXT | DEFAULT NULL | GitHub 地址 |
| focus | TEXT | NOT NULL DEFAULT '[]' | 关注方向（JSON 数组） |
| frontend_stack | TEXT | NOT NULL DEFAULT '[]' | 前端技能（JSON 数组） |
| backend_stack | TEXT | NOT NULL DEFAULT '[]' | 后端技能（JSON 数组） |
| ai_stack | TEXT | NOT NULL DEFAULT '[]' | AI 技能（JSON 数组） |
| education | TEXT | NOT NULL DEFAULT '[]' | 教育背景（JSON 数组，Task-C009） |
| experience | TEXT | NOT NULL DEFAULT '[]' | 工作经历（JSON 数组，Task-C009） |
| update_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 更新时间（应用层维护） |

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS profile (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  name            TEXT    NOT NULL,
  title           TEXT    NOT NULL,
  avatar          TEXT,
  intro           TEXT    NOT NULL,
  about           TEXT    NOT NULL,
  location        TEXT,
  email           TEXT,
  github          TEXT,
  focus           TEXT    NOT NULL DEFAULT '[]',
  frontend_stack  TEXT    NOT NULL DEFAULT '[]',
  backend_stack   TEXT    NOT NULL DEFAULT '[]',
  ai_stack        TEXT    NOT NULL DEFAULT '[]',
  education       TEXT    NOT NULL DEFAULT '[]',
  experience      TEXT    NOT NULL DEFAULT '[]',
  update_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_profile_name ON profile(name);
```

**education / experience JSON 结构**（Task-C009 引入，Service 层反序列化为对象数组）：

```json
education: [
  { "school": "某某大学", "degree": "软件工程", "period": "2018.09 - 2022.06", "desc": "主修数据结构与计算机网络" }
]
experience: [
  { "company": "某某科技有限公司", "role": "前端开发工程师", "period": "2022.07 - 至今", "desc": "负责中后台管理系统前端架构" }
]
```

---

### 3.2 project（项目展示表）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTOINCREMENT | 主键 |
| title | TEXT | NOT NULL | 项目名 |
| subtitle | TEXT | DEFAULT NULL | 副标题 |
| description | TEXT | NOT NULL | 项目简介（Markdown） |
| cover | TEXT | DEFAULT NULL | 封面图 URL |
| category | TEXT | NOT NULL | 分类（Web / AI / MiniProgram / Tool） |
| tech_stack | TEXT | NOT NULL DEFAULT '{}' | 技术栈 JSON（前端/后端/AI） |
| gallery | TEXT | DEFAULT '[]' | 项目截图 URL 数组 JSON |
| links | TEXT | DEFAULT '{}' | 外部链接 JSON `{github, demo, blog}` |
| highlight | INTEGER | NOT NULL DEFAULT 0 | 是否首页推荐（0否 1是） |
| sort | INTEGER | NOT NULL DEFAULT 0 | 排序值，越大越靠前 |
| status | INTEGER | NOT NULL DEFAULT 1 | 状态：0 隐藏 / 1 显示 |
| create_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 创建时间 |
| update_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 更新时间 |

**索引**：

- `idx_project_category_status` (category, status)
- `idx_project_status_sort` (status, sort)

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS project (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  title       TEXT    NOT NULL,
  subtitle    TEXT,
  description TEXT    NOT NULL,
  cover       TEXT,
  category    TEXT    NOT NULL,
  tech_stack  TEXT    NOT NULL DEFAULT '{}',
  gallery     TEXT             DEFAULT '[]',
  links       TEXT             DEFAULT '{}',
  highlight   INTEGER NOT NULL DEFAULT 0,
  sort        INTEGER NOT NULL DEFAULT 0,
  status      INTEGER NOT NULL DEFAULT 1,
  create_time TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_project_title   ON project(title);
CREATE        INDEX IF NOT EXISTS idx_project_category_status ON project(category, status);
CREATE        INDEX IF NOT EXISTS idx_project_status_sort     ON project(status, sort);
```

**JSON 字段示例**：

```json
// tech_stack
{
  "frontend": ["Vue3", "TypeScript", "Vite"],
  "backend": ["Spring Boot", "SQLite"],
  "ai": ["LangChain", "OpenAI API"]
}

// links
{
  "github": "https://github.com/xxx",
  "demo": "https://xxx.com",
  "blog": "/blog/1"
}
```

---

### 3.3 article（文章表 / 博客）

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTOINCREMENT | 主键 |
| title | TEXT | NOT NULL | 标题 |
| slug | TEXT | NOT NULL, UNIQUE | 英文别名，URL 用 |
| summary | TEXT | DEFAULT NULL | 摘要 |
| content | TEXT | NOT NULL | Markdown 正文 |
| cover | TEXT | DEFAULT NULL | 封面图 |
| category | TEXT | NOT NULL | 分类（Frontend / Backend / AI / MiniProgram） |
| tags | TEXT | DEFAULT '' | 标签，逗号分隔 |
| view_count | INTEGER | NOT NULL DEFAULT 0 | 浏览数 |
| reading_time | INTEGER | NOT NULL DEFAULT 0 | 预估阅读时长（分钟） |
| status | INTEGER | NOT NULL DEFAULT 0 | 状态：0 草稿 / 1 已发布 / 2 已删除 |
| ai_summary | TEXT | DEFAULT NULL | AI 生成的摘要 |
| top | INTEGER | NOT NULL DEFAULT 0 | 是否置顶 |
| sort | INTEGER | NOT NULL DEFAULT 0 | 排序值 |
| create_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 创建时间 |
| update_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 更新时间 |

**索引**：

- `uk_article_slug` (slug) UNIQUE
- `idx_article_category_status` (category, status)
- `idx_article_status_create_time` (status, create_time)

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS article (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  title         TEXT    NOT NULL,
  slug          TEXT    NOT NULL,
  summary       TEXT,
  content       TEXT    NOT NULL,
  cover         TEXT,
  category      TEXT    NOT NULL,
  tags          TEXT             DEFAULT '',
  view_count    INTEGER NOT NULL DEFAULT 0,
  reading_time  INTEGER NOT NULL DEFAULT 0,
  status        INTEGER NOT NULL DEFAULT 0,
  ai_summary    TEXT,
  top           INTEGER NOT NULL DEFAULT 0,
  sort          INTEGER NOT NULL DEFAULT 0,
  create_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_article_slug                ON article(slug);
CREATE        INDEX IF NOT EXISTS idx_article_category_status    ON article(category, status);
CREATE        INDEX idx_article_status_create_time ON article(status, create_time);
```

---

### 3.4 message（留言表）

> 访客在主页 / 博客下留言。无须登录，仅留昵称与内容。
>
> **Task-C010 已实现**：表结构无需改动，`init.sql` 沿用既有建表。`email` / `ip` 仅管理端可见，前台接口一律抹掉。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTO_INCREMENT | 主键 |
| nickname | TEXT | NOT NULL | 访客昵称 |
| email | TEXT | DEFAULT NULL | 邮箱（可选，不公开） |
| content | TEXT | NOT NULL | 留言内容 |
| target_type | TEXT | NOT NULL | 留言对象：home / article |
| target_id | INTEGER | DEFAULT NULL | 留言对象 ID（文章 ID） |
| ip | TEXT | DEFAULT NULL | 访客 IP（用于反垃圾） |
| status | INTEGER | NOT NULL DEFAULT 1 | 状态：0 隐藏 / 1 显示 |
| create_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 创建时间 |

**索引**：

- `idx_message_target` (target_type, target_id)
- `idx_message_status_create_time` (status, create_time)

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS message (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  nickname    TEXT    NOT NULL,
  email       TEXT,
  content     TEXT    NOT NULL,
  target_type TEXT    NOT NULL,
  target_id   INTEGER,
  ip          TEXT,
  status      INTEGER NOT NULL DEFAULT 1,
  create_time TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE INDEX IF NOT EXISTS idx_message_target               ON message(target_type, target_id);
CREATE INDEX IF NOT EXISTS idx_message_status_create_time   ON message(status, create_time);
```

---

### 3.5 admin（管理端账号表）

> **全站只会有 1 个（或少数几个）管理员账号**，负责后台维护。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTOINCREMENT | 主键 |
| username | TEXT | NOT NULL, UNIQUE | 账号 |
| password | TEXT | NOT NULL | BCrypt 哈希后的密码 |
| nickname | TEXT | DEFAULT NULL | 昵称 |
| last_login_time | TEXT | DEFAULT NULL | 上次登录时间 |
| last_login_ip | TEXT | DEFAULT NULL | 上次登录 IP |
| status | INTEGER | NOT NULL DEFAULT 1 | 状态：0 禁用 / 1 正常 |
| create_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 创建时间 |
| update_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 更新时间 |

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS admin (
  id              INTEGER PRIMARY KEY AUTOINCREMENT,
  username        TEXT    NOT NULL,
  password        TEXT    NOT NULL,
  nickname        TEXT,
  last_login_time TEXT,
  last_login_ip   TEXT,
  status          INTEGER NOT NULL DEFAULT 1,
  create_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime')),
  update_time     TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_admin_username ON admin(username);
```

---

### 3.6 ai_chat_log（AI 对话日志表，可选）

> 记录访客与 AI 助手的对话日志，便于复盘与改进 Prompt。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | INTEGER | PK, AUTOINCREMENT | 主键 |
| session_id | TEXT | NOT NULL | 会话 ID |
| question | TEXT | NOT NULL | 用户问题 |
| answer | TEXT | NOT NULL | AI 回答 |
| context_used | TEXT | DEFAULT NULL | 引用的资料 ID（JSON 数组） |
| ip | TEXT | DEFAULT NULL | 访客 IP |
| create_time | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 时间 |

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS ai_chat_log (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  session_id    TEXT    NOT NULL,
  question      TEXT    NOT NULL,
  answer        TEXT    NOT NULL,
  context_used  TEXT,
  ip            TEXT,
  create_time   TEXT    NOT NULL DEFAULT (datetime('now','localtime'))
);
CREATE INDEX IF NOT EXISTS idx_ai_session     ON ai_chat_log(session_id);
CREATE INDEX IF NOT EXISTS idx_ai_create_time ON ai_chat_log(create_time);
```

### 3.7 sys_config（系统配置表，Task-D018）

> 键值对形式的运行期配置，目前存放 LLM 接入参数（api-key / base-url / model / temperature / enabled）。
> 敏感值（api-key）落库前用 **AES-256-GCM** 加密，密文形如 `enc:v1:Base64(IV||密文+tag)`，
> 主密钥来自环境变量 `CONFIG_SECRET`（缺省回退由 JWT secret 派生并打 WARN）。
> 读取优先级：**sys_config > application.yml / 环境变量**，保存后立即热生效。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| config_key | TEXT | PK | 配置键，如 `llm.api_key` |
| config_value | TEXT | DEFAULT NULL | 配置值（敏感值加密存储） |
| updated_at | TEXT | NOT NULL DEFAULT (datetime('now','localtime')) | 更新时间 |

**建表 SQL**：

```sql
CREATE TABLE IF NOT EXISTS sys_config (
  config_key    TEXT PRIMARY KEY,
  config_value  TEXT,
  updated_at    TEXT NOT NULL DEFAULT (datetime('now','localtime'))
);
```

> 不灌种子数据；首次启动为空，全部取 yml / 环境变量默认值。

---

## 四、初始化数据

> 完整脚本见 `backend/src/main/resources/db/migration/V1__baseline.sql`（Flyway 基线，2026-11-17 起）。

```sql
-- 管理端账号（密码 admin123 -> BCrypt 加密后）
INSERT INTO admin (username, password, nickname) VALUES
('admin', '$2a$10$...BCrypt 哈希...', '袁正宇');

-- 个人信息（仅一行）
INSERT INTO profile (name, title, intro, about, focus, frontend_stack, backend_stack, ai_stack)
VALUES (
  '袁正宇',
  'Software Engineer',
  '关注 Vue3 / AI 应用 / 全栈开发',
  '# 关于我\n...（Markdown）',
  '["Vue3","AI应用","全栈开发"]',
  '["Vue3","TypeScript","Tailwind","Vite"]',
  '["Spring Boot","SQLite","Redis"]',
  '["LLM","Prompt","RAG","LangChain"]'
);
```

---

## 五、关键 SQL 示例（SQLite 方言）

### 5.1 首页推荐项目

```sql
SELECT id, title, subtitle, cover, category, tech_stack
FROM project
WHERE status = 1 AND highlight = 1
ORDER BY sort DESC, create_time DESC
LIMIT 6;
```

### 5.2 文章列表分页（按分类）

```sql
SELECT id, title, slug, summary, cover, category, tags,
       view_count, create_time
FROM article
WHERE status = 1
  AND category = ?            -- #{category}
ORDER BY top DESC, create_time DESC
LIMIT ? OFFSET ?;             -- #{size}, #{offset}
```

### 5.3 AI 助手：项目检索（关键词）

```sql
SELECT id, title, description, tech_stack
FROM project
WHERE status = 1
  AND (title LIKE '%' || ? || '%'          -- #{keyword}
       OR description LIKE '%' || ? || '%')
ORDER BY highlight DESC, create_time DESC
LIMIT 5;
```

> SQLite 字符串拼接用 `||`，参数占位符用 `?`（MyBatis Plus 会自动转）。

### 5.4 AI 助手：文章检索（关键词）

```sql
SELECT id, title, summary, content
FROM article
WHERE status = 1
  AND (title   LIKE '%' || ? || '%'
       OR summary LIKE '%' || ? || '%'
       OR tags    LIKE '%' || ? || '%')
ORDER BY view_count DESC
LIMIT 3;
```

### 5.5 JSON 字段读取示例（应用层）

```java
// tech_stack: TEXT 列，值形如 {"frontend":["Vue3"],...}
TechStackVO stack = objectMapper.readValue(project.getTechStack(), TechStackVO.class);

// 写回
project.setTechStack(objectMapper.writeValueAsString(stack));
```

---

## 六、Redis 缓存设计

| Key | Value | 用途 | 过期 |
| --- | --- | --- | --- |
| `profile:home` | JSON Profile | 首页 Profile（高读低写） | 30 min |
| `project:highlight` | JSON 推荐项目列表 | 首页推荐项目 | 30 min |
| `article:view:{id}` | 浏览量计数器 | 防刷计数 | 永久 + 定时落库 |
| `message:rate:{ip}` | ZSET（member=随机串，score=时间戳） | 留言滑动窗口限流，60s 内 1 条 | 60 s |
| `ai:chat:lock:{ip}` | null | AI 接口防刷 | 5 s |
| `pv:counter:{date}` | String（整数） | 当日 PV 计数器（INCR） | 永久 |
| `pv:uv:{date}:{ip}` | String `"1"` | 访客去重标记（SETNX），标记存在即当日已计过该 IP 的 UV | 1 天 |
| `pv:uvset:{date}` | Set（member=IP） | 当日 UV 访客集合（SADD/SCARD），支撑 O(1) 取 UV 与 7 日趋势 | 8 天 |
| `pv:page:{date}:{path}` | String（整数） | 当日单页面 PV（INCR） | 永久 |
| `pv:page:uvset:{date}:{path}` | Set（member=IP） | 当日单页面 UV 集合 | 8 天 |
| `pv:page:uv:{date}:{path}:{ip}` | String `"1"` | 单页面访客去重标记 | 1 天 |

> **为什么 UV 需要两套 key**：`pv:uv:{date}:{ip}` 用 TTL 实现「按天独立计 UV」语义（标记过期即视为新访客），但 `SCARD` 需要一个集合才能 O(1) 拿到当日 UV 数量。`pv:uvset:{date}` 补上了这个能力，TTL 设为 8 天，保证近 7 日趋势里前几天的 UV 仍可查。
>
> **为什么不用 KEYS 扫库**：生产环境 `KEYS *` 会阻塞 Redis 主线程。页面维度分布用 `SCAN` 游标遍历当日计数器（`pv:page:{date}:*`），UV 数量直接读已维护好的 Set。

---

## 七、备份与迁移

```bash
# 备份（直接拷贝 db 文件即可）
cp backend/data/tech_community.db backend/data/tech_community.db.bak

# 导出 SQL
sqlite3 backend/data/tech_community.db .dump > dump.sql

# 从 SQL 恢复
sqlite3 backend/data/tech_community.db < dump.sql

# 跨机迁移：拷贝整个 backend/data/ 目录
```

> SQLite 单文件即整库，备份/迁移最简单。若日后升级到 Postgres / MySQL，可用 [`sqlx`](https://github.com/launchbadge/sqlx) 或 `pgloader` 工具做 schema 转换。

---

## 八、后续扩展（可选）

- **project_tag**：项目与标签多对多（当前用 `category` 简化）
- **article_view_log**：浏览日志（详细分析）
- **comment**：文章评论（如需自建，否则用 Giscus）
- **访问统计表**：PV / UV 落地（Task-C011 已用纯 Redis 实现；若后续需要长期留存 / 复杂报表，再落库到 `visit_log` 表）
- **FTS5 全文检索**：当文章量 > 1000 时，将 `article.title + content` 同步到 FTS5 虚拟表
