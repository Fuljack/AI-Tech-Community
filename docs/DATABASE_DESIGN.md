---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_51de1349e83111f1961f525400f8a581
    ReservedCode1: vdy+GSWbWtmIPRaZzcI31Kk6JyWZlNJs25Sjls39VSyw+M6QDHcOirrej6mRXCE/RdAH3dEeyrUQPNcm3HOmmCNyA8f77orXDlsKuGQvxckcWrcOFGiViei1YO0zp9+QGOviE2qo39TKyYc5p7nDRaW74D/v5V7dVNpb5MbURnsBucvgsPxDwsgn3pY=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_51de1349e83111f1961f525400f8a581
    ReservedCode2: vdy+GSWbWtmIPRaZzcI31Kk6JyWZlNJs25Sjls39VSyw+M6QDHcOirrej6mRXCE/RdAH3dEeyrUQPNcm3HOmmCNyA8f77orXDlsKuGQvxckcWrcOFGiViei1YO0zp9+QGOviE2qo39TKyYc5p7nDRaW74D/v5V7dVNpb5MbURnsBucvgsPxDwsgn3pY=
---

# 数据库设计文档（AI 增强型个人开发者主页）

> 数据库：**MySQL 8.0**（库名 `tech_community`，容器服务名 `mysql`）
> 引擎 / 字符集：`InnoDB` / `utf8mb4` + `utf8mb4_0900_ai_ci`（每张表显式声明，不依赖 server 默认值）
> 命名规范：表名小写 + 下划线，字段小写 + 下划线
> 建表方式：Flyway 基线 `backend/src/main/resources/db/migration/V1__baseline.sql`（MySQL 非幂等 DDL），后端启动时自动执行
> 选型理由：**水平扩展第一步——持久层从 SQLite 单文件库迁到 MySQL 8.0**。SQLite 是「单文件 + 单进程写锁」，后端一旦横向复制多实例就会写冲突；数据库独立成服务（`mysql` 容器 + 数据卷）后，backend 变成无状态进程，可随时多副本。JSON 字段仍用 `TEXT` 存 JSON 字符串、由应用层（Jackson）序列化，实体 Java 类型零改动。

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

## 二、MySQL 8.0 方言约定（相对原 SQLite 实现的差异）

> 本节是本项目的**硬约定**。`V1__baseline.sql`、`db/migration/README.md`、`application.yml` 与本文件口径必须一致。

| 维度 | 本项目约定（MySQL 8.0） | 原 SQLite 实现（已废弃） |
| --- | --- | --- |
| 引擎 / 字符集 | 每表显式 `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci` | 内建，不可配 |
| 主键 | `BIGINT NOT NULL AUTO_INCREMENT` + 显式 `PRIMARY KEY (id)`，对齐 Java `Long` | `INTEGER PRIMARY KEY AUTOINCREMENT` |
| 时间字段 | `DATETIME`（秒精度，与 Java 侧 `yyyy-MM-dd HH:mm:ss` 对齐）；保留 `DEFAULT CURRENT_TIMESTAMP` **仅作 INSERT 缺省兜底** | `TEXT` 文本时间，`DEFAULT (datetime('now','localtime'))` |
| `ON UPDATE CURRENT_TIMESTAMP` | **刻意不写**：任何 UPDATE（哪怕只改浏览量）都会篡改 `update_time`，更新时间一律由业务代码显式赋值 | 本来就没有 |
| 状态 / 布尔 | `INT` 存 0/1，**不用 `TINYINT(1)`**（避免驱动映射成 `Boolean`） | `INTEGER` 0/1 |
| 存 JSON 的字段 | 仍是 `TEXT`，序列化在应用层（Jackson）；常量默认值写作表达式 `DEFAULT ('[]')` / `DEFAULT ('{}')`（8.0.13+ 语法，括号不能省） | `TEXT` + `DEFAULT '[]'` |
| 为什么不用原生 `JSON` | MySQL 的 `JSON` 会重排键、去空格、去重复键，与「应用层序列化、原样读回」的约定冲突 | — |
| 文本长度 | MySQL 必须给上限：`slug` 收到 `VARCHAR(191)`（`191*4=764B`，远低于 InnoDB 3072B 索引键上限）；正文用 `MEDIUMTEXT`（16MB），避免 Markdown 长文被 `TEXT` 的 64KB 静默截断 | 无长度约束 |
| 索引 | 表内 `UNIQUE KEY` / `KEY`，索引名沿用原命名（MySQL 只需表内唯一） | 独立 `CREATE INDEX`，全局唯一 |
| 事务 / 并发 | 强事务、行级锁、MVCC；backend 可多实例并发写 | 串行写、文件级锁，多实例会写冲突 |
| 脚本幂等性 | **非幂等**：`CREATE TABLE`（不写 `IF NOT EXISTS`）、普通 `INSERT`；重复执行必须立刻报错而不是静默跳过 | 幂等 `CREATE TABLE IF NOT EXISTS` |
| DDL 事务性 | DDL 隐式提交，失败**不回滚**；只看 `flyway_schema_history.success` | 同属无事务 DDL |

> 项目内 MyBatis Plus 分页方言已改为 `DbType.MYSQL`（`infra/config/MybatisPlusConfig.java`），分页仍生成 `LIMIT ?, ?`；
> 关键字检索继续用 `LIKE '%kw%'`，粗筛进 SQL、打分排序在内存（与迁移前行为一致）。

---

## 三、表设计

### 3.1 profile（个人信息表）

> **全站只有 1 行**：单一管理员自身的个人信息。无 id 设计冗余。

> ✅ **迁移已由 Flyway 接管（2026-11-17，P1-⑦）**：DDL 与种子统一写在 `db/migration/V1__baseline.sql`，
> 由 Flyway 按版本号执行**且只执行一次**，执行记录落在 `flyway_schema_history` 表；
> `spring.sql.init.mode` 已置 `never`，旧的 `db/init.sql` 与手写的 `config/SchemaMigration.java` 一并删除。
> 2026-11-24（水平扩展第一步）起，该基线与 Flyway 依赖整体切到 **MySQL 8.0 方言**（新增 `flyway-mysql` 模块），
> 脚本内不再使用 `IF NOT EXISTS`、`AUTOINCREMENT`、`datetime('now','localtime')` 等 SQLite 写法。
> 后续结构变更一律新增 `V<版本>__<说明>.sql`（**非幂等**写法：`CREATE TABLE` / `ALTER TABLE ADD COLUMN` / `INSERT`），
> **已发布脚本冻结，禁止回头修改**；也不再手写启动期加列代码。
> 既有库（存在业务表但无 `flyway_schema_history`）首次启动按 `baseline-on-migrate=true` + `baseline-version=1` 打基线，
> **V1 不会重跑、数据不丢**；空库则正常执行 V1 建表 + 灌种子。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键（实际只取 1） |
| name | `VARCHAR(64)` | NOT NULL, UNIQUE(`uk_profile_name`) | 姓名 |
| title | `VARCHAR(128)` | NOT NULL | 头衔（如 Software Engineer） |
| avatar | `VARCHAR(1024)` | DEFAULT NULL | 头像 URL |
| intro | `VARCHAR(1024)` | NOT NULL | 一句话简介 |
| about | `MEDIUMTEXT` | NOT NULL | 关于我（Markdown） |
| location | `VARCHAR(128)` | DEFAULT NULL | 所在地 |
| email | `VARCHAR(255)` | DEFAULT NULL | 邮箱 |
| github | `VARCHAR(512)` | DEFAULT NULL | GitHub 地址 |
| focus | `TEXT` | NOT NULL DEFAULT ('[]') | 关注方向（JSON 数组） |
| frontend_stack | `TEXT` | NOT NULL DEFAULT ('[]') | 前端技能（JSON 数组） |
| backend_stack | `TEXT` | NOT NULL DEFAULT ('[]') | 后端技能（JSON 数组） |
| ai_stack | `TEXT` | NOT NULL DEFAULT ('[]') | AI 技能（JSON 数组） |
| education | `TEXT` | NOT NULL DEFAULT ('[]') | 教育背景（JSON 数组，Task-C009） |
| experience | `TEXT` | NOT NULL DEFAULT ('[]') | 工作经历（JSON 数组，Task-C009） |
| update_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 更新时间（应用层维护，无 ON UPDATE） |

**建表 SQL**：

```sql
CREATE TABLE profile (
  id              BIGINT        NOT NULL AUTO_INCREMENT           COMMENT '主键',
  name            VARCHAR(64)   NOT NULL                          COMMENT '姓名',
  title           VARCHAR(128)  NOT NULL                          COMMENT '头衔',
  avatar          VARCHAR(1024)          DEFAULT NULL             COMMENT '头像URL',
  intro           VARCHAR(1024) NOT NULL                          COMMENT '一句话简介',
  about           MEDIUMTEXT    NOT NULL                          COMMENT '关于我（Markdown）',
  location        VARCHAR(128)           DEFAULT NULL             COMMENT '所在地',
  email           VARCHAR(255)           DEFAULT NULL             COMMENT '邮箱',
  github          VARCHAR(512)           DEFAULT NULL             COMMENT 'GitHub 主页',
  focus           TEXT          NOT NULL DEFAULT ('[]')           COMMENT '关注方向（JSON 数组）',
  frontend_stack  TEXT          NOT NULL DEFAULT ('[]')           COMMENT '前端技术栈（JSON 数组）',
  backend_stack   TEXT          NOT NULL DEFAULT ('[]')           COMMENT '后端技术栈（JSON 数组）',
  ai_stack        TEXT          NOT NULL DEFAULT ('[]')           COMMENT 'AI 技术栈（JSON 数组）',
  education       TEXT          NOT NULL DEFAULT ('[]')           COMMENT '教育经历（JSON 数组）',
  experience      TEXT          NOT NULL DEFAULT ('[]')           COMMENT '工作经历（JSON 数组）',
  update_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_profile_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='个人信息表（单行）';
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
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键 |
| title | `VARCHAR(255)` | NOT NULL, UNIQUE(`uk_project_title`) | 项目名 |
| subtitle | `VARCHAR(512)` | DEFAULT NULL | 副标题 |
| description | `MEDIUMTEXT` | NOT NULL | 项目简介（Markdown） |
| cover | `VARCHAR(1024)` | DEFAULT NULL | 封面图 URL |
| category | `VARCHAR(64)` | NOT NULL | 分类（Web / AI / MiniProgram / Tool） |
| tech_stack | `TEXT` | NOT NULL DEFAULT ('{}') | 技术栈 JSON（前端/后端/AI） |
| gallery | `TEXT` | DEFAULT ('[]') | 项目截图 URL 数组 JSON |
| links | `TEXT` | DEFAULT ('{}') | 外部链接 JSON `{github, demo, blog}` |
| highlight | `INT` | NOT NULL DEFAULT 0 | 是否首页推荐（0否 1是） |
| sort | `INT` | NOT NULL DEFAULT 0 | 排序值，越大越靠前 |
| status | `INT` | NOT NULL DEFAULT 1 | 状态：0 隐藏 / 1 显示 |
| create_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 创建时间（应用层维护） |
| update_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 更新时间（应用层维护） |

**索引**：

- `idx_project_category_status` (category, status)
- `idx_project_status_sort` (status, sort)

**建表 SQL**：

```sql
CREATE TABLE project (
  id          BIGINT        NOT NULL AUTO_INCREMENT              COMMENT '主键',
  title       VARCHAR(255)  NOT NULL                             COMMENT '项目名称',
  subtitle    VARCHAR(512)           DEFAULT NULL                COMMENT '副标题',
  description MEDIUMTEXT    NOT NULL                             COMMENT '项目介绍（Markdown）',
  cover       VARCHAR(1024)          DEFAULT NULL                COMMENT '封面URL',
  category    VARCHAR(64)   NOT NULL                             COMMENT '分类',
  tech_stack  TEXT          NOT NULL DEFAULT ('{}')              COMMENT '技术栈（JSON 对象）',
  gallery     TEXT                   DEFAULT ('[]')              COMMENT '图集（JSON 数组）',
  links       TEXT                   DEFAULT ('{}')              COMMENT '相关链接（JSON 对象）',
  highlight   INT           NOT NULL DEFAULT 0                   COMMENT '是否精选 0否 1是',
  sort        INT           NOT NULL DEFAULT 0                   COMMENT '排序值（越大越前）',
  status      INT           NOT NULL DEFAULT 1                   COMMENT '状态 0下架 1上架',
  create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间（应用层维护）',
  update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_title (title),
  KEY idx_project_category_status (category, status),
  KEY idx_project_status_sort (status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='项目展示表';
```

**JSON 字段示例**：

```json
// tech_stack
{
  "frontend": ["Vue3", "TypeScript", "Vite"],
  "backend": ["Spring Boot", "MySQL", "Redis"],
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
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键 |
| title | `VARCHAR(255)` | NOT NULL | 标题 |
| slug | `VARCHAR(191)` | NOT NULL, UNIQUE(`uk_article_slug`) | 英文别名，URL 用；191 是 utf8mb4 下唯一索引的安全长度 |
| summary | `VARCHAR(1024)` | DEFAULT NULL | 摘要 |
| content | `MEDIUMTEXT` | NOT NULL | Markdown 正文 |
| cover | `VARCHAR(1024)` | DEFAULT NULL | 封面图 |
| category | `VARCHAR(64)` | NOT NULL | 分类（Frontend / Backend / AI / MiniProgram） |
| tags | `VARCHAR(512)` | NOT NULL DEFAULT '' | 标签，逗号分隔 |
| view_count | `INT` | NOT NULL DEFAULT 0 | 浏览数 |
| reading_time | `INT` | NOT NULL DEFAULT 0 | 预估阅读时长（分钟） |
| status | `INT` | NOT NULL DEFAULT 0 | 状态：0 草稿 / 1 已发布 / 2 已删除 |
| ai_summary | `TEXT` | DEFAULT NULL | AI 生成的摘要 |
| top | `INT` | NOT NULL DEFAULT 0 | 是否置顶 |
| sort | `INT` | NOT NULL DEFAULT 0 | 排序值 |
| create_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 创建时间（应用层维护） |
| update_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 更新时间（应用层维护） |

**索引**：

- `uk_article_slug` (slug) UNIQUE
- `idx_article_category_status` (category, status)
- `idx_article_status_create_time` (status, create_time)

**建表 SQL**：

```sql
CREATE TABLE article (
  id           BIGINT        NOT NULL AUTO_INCREMENT             COMMENT '主键',
  title        VARCHAR(255)  NOT NULL                            COMMENT '标题',
  slug         VARCHAR(191)  NOT NULL                            COMMENT 'URL 短标识（唯一）',
  summary      VARCHAR(1024)          DEFAULT NULL               COMMENT '摘要',
  content      MEDIUMTEXT    NOT NULL                            COMMENT '正文（Markdown）',
  cover        VARCHAR(1024)          DEFAULT NULL               COMMENT '封面URL',
  category     VARCHAR(64)   NOT NULL                            COMMENT '分类',
  tags         VARCHAR(512)  NOT NULL DEFAULT ''                 COMMENT '标签（逗号分隔）',
  view_count   INT           NOT NULL DEFAULT 0                  COMMENT '浏览量',
  reading_time INT           NOT NULL DEFAULT 0                  COMMENT '预计阅读分钟数',
  status       INT           NOT NULL DEFAULT 0                  COMMENT '状态 0草稿 1发布',
  ai_summary   TEXT                   DEFAULT NULL               COMMENT 'AI 摘要',
  top          INT           NOT NULL DEFAULT 0                  COMMENT '是否置顶 0否 1是',
  sort         INT           NOT NULL DEFAULT 0                  COMMENT '排序值',
  create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP  COMMENT '创建时间（应用层维护）',
  update_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP  COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_article_slug (slug),
  KEY idx_article_category_status (category, status),
  KEY idx_article_status_create_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='博客文章表';
```

---

### 3.4 message（留言表）

> 访客在主页 / 博客下留言。无须登录，仅留昵称与内容。
>
> **Task-C010 已实现**：表结构无需改动，`V1__baseline.sql` 沿用既有建表（MySQL 方言）。`email` / `ip` 仅管理端可见，前台接口一律抹掉。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键 |
| nickname | `VARCHAR(64)` | NOT NULL | 访客昵称 |
| email | `VARCHAR(255)` | DEFAULT NULL | 邮箱（可选，不公开） |
| content | `TEXT` | NOT NULL | 留言内容 |
| target_type | `VARCHAR(32)` | NOT NULL | 留言对象：home / article |
| target_id | `BIGINT` | DEFAULT NULL | 留言对象 ID（文章 ID） |
| ip | `VARCHAR(64)` | DEFAULT NULL | 访客 IP（用于反垃圾） |
| status | `INT` | NOT NULL DEFAULT 1 | 状态：0 隐藏 / 1 显示 |
| create_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 创建时间（应用层维护） |

**索引**：

- `idx_message_target` (target_type, target_id)
- `idx_message_status_create_time` (status, create_time)

**建表 SQL**：

```sql
CREATE TABLE message (
  id          BIGINT       NOT NULL AUTO_INCREMENT              COMMENT '主键',
  nickname    VARCHAR(64)  NOT NULL                             COMMENT '昵称',
  email       VARCHAR(255)          DEFAULT NULL                COMMENT '邮箱（不公开）',
  content     TEXT         NOT NULL                             COMMENT '留言内容',
  target_type VARCHAR(32)  NOT NULL                             COMMENT '对象类型 home / article',
  target_id   BIGINT                DEFAULT NULL                COMMENT '对象ID',
  ip          VARCHAR(64)           DEFAULT NULL                COMMENT '访客IP',
  status      INT          NOT NULL DEFAULT 1                   COMMENT '状态 0隐藏 1显示',
  create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP   COMMENT '创建时间（应用层维护）',
  PRIMARY KEY (id),
  KEY idx_message_target (target_type, target_id),
  KEY idx_message_status_create_time (status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='访客留言表';
```

---

### 3.5 admin（管理端账号表）

> **全站只会有 1 个（或少数几个）管理员账号**，负责后台维护。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键 |
| username | `VARCHAR(64)` | NOT NULL, UNIQUE(`uk_admin_username`) | 账号 |
| password | `VARCHAR(255)` | NOT NULL | BCrypt 哈希后的密码 |
| nickname | `VARCHAR(64)` | DEFAULT NULL | 昵称 |
| last_login_time | `DATETIME` | DEFAULT NULL | 上次登录时间（应用层写入） |
| last_login_ip | `VARCHAR(64)` | DEFAULT NULL | 上次登录 IP |
| status | `INT` | NOT NULL DEFAULT 1 | 状态：0 禁用 / 1 正常 |
| create_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 创建时间（应用层维护） |
| update_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 更新时间（应用层维护） |

**建表 SQL**：

```sql
CREATE TABLE admin (
  id              BIGINT       NOT NULL AUTO_INCREMENT           COMMENT '主键',
  username        VARCHAR(64)  NOT NULL                          COMMENT '登录账号',
  password        VARCHAR(255) NOT NULL                          COMMENT 'BCrypt 密码哈希',
  nickname        VARCHAR(64)           DEFAULT NULL             COMMENT '昵称',
  last_login_time DATETIME              DEFAULT NULL             COMMENT '最后登录时间（应用层写入）',
  last_login_ip   VARCHAR(64)           DEFAULT NULL             COMMENT '最后登录IP',
  status          INT          NOT NULL DEFAULT 1                COMMENT '状态 0禁用 1正常',
  create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（应用层维护）',
  update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理端账号表';
```

---

### 3.6 ai_chat_log（AI 对话日志表，可选）

> 记录访客与 AI 助手的对话日志，便于复盘与改进 Prompt。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| id | `BIGINT` | PK, AUTO_INCREMENT | 主键 |
| session_id | `VARCHAR(128)` | NOT NULL | 会话 ID |
| question | `TEXT` | NOT NULL | 用户问题 |
| answer | `MEDIUMTEXT` | NOT NULL | AI 回答 |
| context_used | `TEXT` | DEFAULT NULL | 引用的资料 ID（JSON 数组） |
| ip | `VARCHAR(64)` | DEFAULT NULL | 访客 IP |
| create_time | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 时间（应用层维护） |

**建表 SQL**：

```sql
CREATE TABLE ai_chat_log (
  id           BIGINT        NOT NULL AUTO_INCREMENT             COMMENT '主键',
  session_id   VARCHAR(128)  NOT NULL                            COMMENT '会话ID',
  question     TEXT          NOT NULL                            COMMENT '用户问题',
  answer       MEDIUMTEXT    NOT NULL                            COMMENT 'AI 回答',
  context_used TEXT                   DEFAULT NULL               COMMENT '引用资料（JSON 数组）',
  ip           VARCHAR(64)            DEFAULT NULL               COMMENT '访客IP',
  create_time  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP  COMMENT '创建时间（应用层维护）',
  PRIMARY KEY (id),
  KEY idx_ai_session (session_id),
  KEY idx_ai_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI 对话日志表';
```

### 3.7 sys_config（系统配置表，Task-D018）

> 键值对形式的运行期配置，目前存放 LLM 接入参数（api-key / base-url / model / temperature / enabled）。
> 敏感值（api-key）落库前用 **AES-256-GCM** 加密，密文形如 `enc:v1:Base64(IV||密文+tag)`，
> 主密钥来自环境变量 `CONFIG_SECRET`（缺省回退由 JWT secret 派生并打 WARN）。
> 读取优先级：**sys_config > application.yml / 环境变量**，保存后立即热生效。

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| config_key | `VARCHAR(128)` | PK | 配置键，如 `llm.api_key` |
| config_value | `TEXT` | DEFAULT NULL | 配置值（敏感值加密存储） |
| updated_at | `DATETIME` | NOT NULL DEFAULT CURRENT_TIMESTAMP | 更新时间（应用层维护） |

**建表 SQL**：

```sql
CREATE TABLE sys_config (
  config_key   VARCHAR(128) NOT NULL          COMMENT '配置键',
  config_value TEXT                  DEFAULT NULL COMMENT '配置值（敏感值加密存储）',
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间（应用层维护）',
  PRIMARY KEY (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='运行期配置表';
```

> 不灌种子数据；首次启动为空，全部取 yml / 环境变量默认值。

---

## 四、初始化数据

> 完整脚本见 `backend/src/main/resources/db/migration/V1__baseline.sql`（Flyway 基线，2026-11-17 起；2026-11-24 改写为 MySQL 方言）。
> 种子分布：`admin` 1 行、`profile` 1 行、`project` 3 行、`article` 3 行，`message` / `ai_chat_log` / `sys_config` **不灌种子**。
> 时间列由应用层写值，种子 INSERT 未显式给 `create_time` / `update_time`，故取 `DEFAULT CURRENT_TIMESTAMP` 兜底。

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
  '["Spring Boot","MySQL","Redis"]',
  '["LLM","Prompt","RAG","LangChain"]'
);
```

---

## 五、关键 SQL 示例（MySQL 方言）

> 占位符统一用 MyBatis 的 `?` / `#{}`；字符串拼接用 `CONCAT()`，**不再使用 SQLite 的 `||`**（MySQL 默认 `||` 是逻辑或）。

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
  AND (title LIKE CONCAT('%', ?, '%')          -- #{keyword}
       OR description LIKE CONCAT('%', ?, '%'))
ORDER BY highlight DESC, create_time DESC
LIMIT 5;
```

> MySQL 用 `CONCAT('%', ?, '%')` 拼模糊匹配；`||` 在 MySQL 默认按逻辑或处理，直接改方言会静默出错。

### 5.4 AI 助手：文章检索（关键词）

```sql
SELECT id, title, summary, content
FROM article
WHERE status = 1
  AND (title   LIKE CONCAT('%', ?, '%')
       OR summary LIKE CONCAT('%', ?, '%')
       OR tags    LIKE CONCAT('%', ?, '%'))
ORDER BY view_count DESC
LIMIT 3;
```

### 5.5 JSON 字段读取示例（应用层）

```java
// tech_stack: MySQL 的 TEXT 列（未用原生 JSON，避免键重排/空格归一），值形如 {"frontend":["Vue3"],...}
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

### 6.1 部署形态：Sentinel 主从（Task-E023，2026-11-26）

上表所有键都是**可重建的短期状态**（缓存、计数、限流窗口、AI 会话上下文），没有一条是「丢了就无法恢复」的业务数据 —— 业务真相始终在 MySQL 里。因此 Redis 侧只做可用性，不做强一致：

| 项 | 形态 | 说明 |
| --- | --- | --- |
| 拓扑 | 1 主 2 从 + 2 哨兵（`quorum=2`） | 主可写可读，从只读；哨兵负责监控与故障转移 |
| 复制 | 异步复制（AOF 开启） | 故障转移可能丢最后几百毫秒写入，丢的是缓存/计数/会话，可接受 |
| 故障转移 | `down-after-milliseconds 5000` + `failover-timeout 60000` | 主下线 5s 判失败，哨兵投票后提升新主，从节点自动改挂 |
| 客户端 | Lettuce Sentinel 模式（`spring.data.redis.sentinel.{master,nodes}`） | 订阅 `+switch-master` 自动跟随，后端无需重启 |
| 持久化落点 | 三个命名卷（主 + 两从各一） | 不用宿主机 bind mount：Windows 下主从全量同步会读不回刚写的 RDB |

> **本表与主从的关系**：主从是**同一份数据集的副本**，键结构完全不变；哨兵不存业务数据。后端在 AI 会话里读到的 `ai:chat:ctx:*` 无论落到哪个节点都一致（异步复制窗口内除外）。



---

## 七、备份、恢复与（一次性）SQLite 数据迁入

### 7.1 日常备份 / 恢复（容器内 MySQL）

```bash
# 逻辑备份（单事务一致性快照）
docker compose exec mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --single-transaction --routines --triggers --default-character-set=utf8mb4 \
  tech_community' > backup.sql

# 恢复
docker compose exec -T mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" \
  --default-character-set=utf8mb4 tech_community' < backup.sql
```

> 小库也可直接冷备数据卷：`docker compose stop mysql` 后整体复制 `./.data/mysql`，再 `docker compose start mysql`。
> **不要**在 mysql 运行时直接拷数据目录（InnoDB 文件可能不一致）。

### 7.2 既有 SQLite 库的数据迁入 MySQL（一次性）

```text
路径 A（推荐，数据量大）：sqlite3 导出 CSV → LOAD DATA LOCAL INFILE 入空表
路径 B（数据量小）：按 V1 种子格式手写 INSERT（显式写 id 保留原主键、时间统一 yyyy-MM-dd HH:mm:ss）
```

> 死线三条：①导入前先让 Flyway 建好空表结构（空库首启执行 V1），**不要**把 SQLite 的 `CREATE TABLE` 灌进 MySQL；
> ②导入后逐表 `COUNT(*)` 与 SQLite 比对，并把 `AUTO_INCREMENT` 抬到 `MAX(id)+1`；
> ③导入完的库已含数据但无 `flyway_schema_history`，靠 `baseline-on-migrate=true` + `baseline-version=1` 打基线，V1 不重跑。
> 完整命令、字段注意点与验收清单见 [`backend/src/main/resources/db/migration/README.md`](../backend/src/main/resources/db/migration/README.md)。

---

## 八、后续扩展（可选）

- **project_tag**：项目与标签多对多（当前用 `category` 简化）
- **article_view_log**：浏览日志（详细分析）
- **comment**：文章评论（如需自建，否则用 Giscus）
- **访问统计表**：PV / UV 落地（Task-C011 已用纯 Redis 实现；若后续需要长期留存 / 复杂报表，再落库到 `visit_log` 表）
- **全文检索**：当文章量 > 1000 时，给 `article.title + content` 建 MySQL `FULLTEXT` 索引（`WITH PARSER ngram` 支持中文），替换现在的 `LIKE` 粗筛
- **读写分离 / 多实例**：水平扩展第二步起，`backend` 无状态可多副本，MySQL 侧按需加只读副本与连接池上限（`DB_POOL_MAX_SIZE`）
- **`ai_chat_log` 归档**：日志表按 `create_time` 分区或定期归档，避免单表无限增长
*（内容由AI生成，仅供参考）*
