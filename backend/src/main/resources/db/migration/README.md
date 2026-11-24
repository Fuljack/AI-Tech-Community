---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_4f1ea643e83111f1a20652540072b1e8
    ReservedCode1: GxT/2LijJ++1wm8yrGlxBdy/rItHYNq31jBDTZ2BIbblL5kc/3yIP3XHaWslCsBpJEh2PU3KrHbOXjtbxzEJ9aBt030qj+f1HTyskb7Rk9xzNyFksrWOmEMSUhB69cMUppUSIlfZMhm6Bj3s5eqb3KBuWAuzaxvMqFZre2gZXRn5Utb7D0yT8nmhmco=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_4f1ea643e83111f1a20652540072b1e8
    ReservedCode2: GxT/2LijJ++1wm8yrGlxBdy/rItHYNq31jBDTZ2BIbblL5kc/3yIP3XHaWslCsBpJEh2PU3KrHbOXjtbxzEJ9aBt030qj+f1HTyskb7Rk9xzNyFksrWOmEMSUhB69cMUppUSIlfZMhm6Bj3s5eqb3KBuWAuzaxvMqFZre2gZXRn5Utb7D0yT8nmhmco=
---

# 数据库迁移（Flyway）

本目录是**项目唯一的建表 / 改表入口**。后端启动时由 **Flyway** 自动执行本目录下的迁移脚本，
执行记录写入库内的 `flyway_schema_history` 表。

> 历史上这里只是「手工脚本存放处」，真正的建表靠 `src/main/resources/db/init.sql` 在每次启动时执行。
> Task-P1 起该方式已废弃：`init.sql` 已整段转写为 `V1__baseline.sql` 并删除，
> `spring.sql.init.mode` 已置为 `never`，全项目不存在第二套建表入口。

---

## 1. 目录与文件

| 文件 | 作用 | 是否会被 Flyway 执行 |
|---|---|---|
| `V1__baseline.sql` | **基线**：7 张业务表（profile / project / article / message / admin / ai_chat_log / sys_config）的最终结构 + 12 个索引 + 种子数据 | 是（仅对空库执行一次） |
| `V<n>__<说明>.sql` | 后续增量迁移（加表 / 加字段 / 加索引 / 数据修复） | 是（按版本号升序、从未执行的才执行） |
| `V0__template.sql.template` | 写新脚本时的复制模板。后缀是 `.template`，**不会被当作迁移执行** | 否 |
| `README.md` | 本文件 | 否 |

---

## 2. 配置（backend/src/main/resources/application.yml）

```yaml
spring:
  sql:
    init:
      mode: never        # 已停用：建表交给 Flyway，避免两套并行入口
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true    # 旧库（有业务表、无 flyway_schema_history）打基线，不重复跑 V1
    baseline-version: 1
    baseline-description: 既有库基线：结构已由历史 init.sql 建好，仅登记版本
    validate-on-migrate: true    # 已执行脚本被改动 → 启动直接报错
    clean-disabled: true         # 禁止 flyway clean，防止清空业务库
```

Flyway 版本由 `spring-boot-starter-parent` 的 BOM 管理（Boot 3.3.5 → Flyway 10.10.0）。
MySQL 支持**不在 `flyway-core` 内**：Flyway 10 把各数据库拆成独立模块，所以 `pom.xml` 必须显式引入
`org.flywaydb:flyway-mysql`（版本仍交给 BOM，不手写版本号）。缺这个依赖时启动直接报
`No database found to handle jdbc:mysql://...`（迁库前用 SQLite 时错误文本是 `jdbc:sqlite:`）。

---

## 3. 三种启动场景的实际行为（已实测）

| 场景 | Flyway 行为 | 结果 |
|---|---|---|
| **全新空库**（MySQL 里新建的 `tech_community` 逻辑库，无任何表） | 建 `flyway_schema_history` → 执行 `V1` | 7 表 + 12 索引 + 种子数据齐全，history 记录 `version=1, type=SQL, success=1` |
| **已导入数据的库**（数据由 SQLite 迁移过来，已有业务表、无 `flyway_schema_history`） | 建 history 表并写入**基线记录** `version=1, type=BASELINE`；`V1` **视为已执行，不再跑** | 日志 `Schema "tech_community" is up to date. No migration necessary.`；原有数据条数、表结构、索引全部不变 |
| **已迁移过的库重复启动** | 比对 history，全部已执行 | 日志同上，无重复执行、无报错、无数据变化 |

要点：`baseline-version=1` 与 `V1__baseline.sql` 的版本号**必须保持相等**。若改成 0 或删掉基线，
Flyway 会在已有数据的库上真的去执行 `V1`，直接 `Table 'project' already exists` 失败
（这正是我们想避免的事）。

---

## 4. 写一个新迁移脚本

1. 复制 `V0__template.sql.template`，重命名为 `V<版本>__<说明>.sql`。
2. **版本号只增不减**，取整数递增：当前基线是 `V1`，下一个就是 `V2`、`V3`……
   （Flyway 支持 `V2.1`，但本项目统一用整数，避免版本比较踩坑。）
3. **一次迁移只做一件事**。加字段和加索引不要塞进同一个文件——失败时能精确定位、精确回退。
4. **脚本非幂等，按「只执行一次」写**（这是与旧 init.sql 最大的区别）：
   - 表 / 索引**不要**再写 `IF NOT EXISTS`：真出现重复建表应当是**失败**，而不是静默跳过；
   - 种子数据**不要**再用 `INSERT IGNORE` / `ON DUPLICATE KEY UPDATE`：冲突就该暴露出来；
   - 数据修复请用明确的 `WHERE`，不要靠 `OR REPLACE` 一把梭。
5. **已发布的脚本一律冻结**：进入任何环境（包括同事的本地库、测试、生产）之后就不能再改。
   改错了不要回头改文件，**新增一个脚本去修正**。
   `validate-on-migrate: true` 会用校验和比对，改动已执行脚本会导致启动直接失败。
6. 写完后自测：本地起一次后端 → 看日志 `Migrating schema "tech_community" to version "N"` → 查表结构 / 数据。

### MySQL 方言约束（写脚本时必须遵守）

- 建表必须显式写 `ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci`，
  不要依赖服务端默认值（不同镜像/版本的默认排序规则可能不同）；
- 主键统一 `BIGINT NOT NULL AUTO_INCREMENT` + `PRIMARY KEY (id)`；字符串主键（如 `config_key`）除外；
- 状态语义用 `INT` 的 0/1（不用 `BOOLEAN` 别名，避免与 JSON/前端布尔互相误解）；
- 列表 / 对象**继续用 `TEXT` 存 JSON 字符串**（应用层 Jackson 序列化），
  不改成 MySQL `JSON` 类型——现有实体字段是 `String`，改类型会连带改动读写逻辑；
  `TEXT` 无法直接给字面量默认值，默认值要写成表达式 `DEFAULT ('[]')` / `DEFAULT ('{}')`；
- 时间字段用 `DATETIME`，默认值 `DEFAULT CURRENT_TIMESTAMP`，
  但**不写 `ON UPDATE CURRENT_TIMESTAMP`**：`update_time` 由应用层维护（实体里是 `String`，
  格式 `yyyy-MM-dd HH:mm:ss`），加自动更新会出现「应用层与数据库两处都在写」的时钟竞争；
- **MySQL 的 DDL 会隐式提交**：一个脚本里前面的 `CREATE TABLE` 成功、后面的语句失败时，
  已执行部分**不会回滚**（与 SQLite 的事务内回滚相反）。因此一条迁移只做一件事；
- 单列索引键长上限 3072 字节，utf8mb4 下做唯一键的 `VARCHAR` 建议 ≤ 191/255，
  长文本不要直接建索引（本项目的 `content` / `description` 用 `MEDIUMTEXT`，只索引短字段）；
- **不要在脚本里建库 / 建用户 / `SET GLOBAL`**：库与账号由 compose 的
  `MYSQL_DATABASE` / `MYSQL_USER` 初始化；迁移脚本只碰表和数据。

### 命名规范

```
V<整数版本>__<英文或拼音短横线短语>.sql
```

- `V` 固定大写前缀；`__` 是**两个**下划线；
- 说明部分用英文小写 + 短横线，禁止空格与中文，例如 `V2__add_project_stars.sql`；
- 反例：`v2_add_stars.sql`（小写 v、单下划线）、`V2__加字段.sql`（中文）——Flyway 都不会识别。

---

## 5. 如何确认迁移状态

**方式 A：看启动日志**

```
FlywayExecutor : Database: jdbc:mysql://mysql:3306/tech_community (MySQL 8.0)
DbMigrate      : Current version of schema "tech_community": 1
DbMigrate      : Migrating schema "tech_community" to version "2 - add project stars"
DbMigrate      : Successfully applied 1 migration to schema "tech_community", now at version v2
```
已是最新时显示 `Schema "tech_community" is up to date. No migration necessary.`

**方式 B：查库**

```sql
SELECT installed_rank, version, description, type, script, checksum, success, installed_on
FROM flyway_schema_history ORDER BY installed_rank;
```

`success = 0` 说明该脚本执行失败。注意 MySQL 的 DDL 会隐式提交：失败时**前面的建表/加列已经落库**，
不会自动回滚（这是迁库后与 SQLite 行为最大的差异）。遇到 `success = 0`：
先看错误、必要时用备份恢复，再改脚本内容或换新版本号，重启重试。

**方式 C：接口验证**（迁移改了业务表时）
起后端后打一次对应接口，确认字段能读能写。

---

## 6. 回滚 / 出错处理

Flyway 社区版**没有 undo**，本项目的回滚策略是「备份优先」：

1. **迁移前备份数据**（容器内库是 MySQL，`./.data/mysql` 数据目录文件级备份不保证一致性，
   一律走逻辑备份）：
   ```bash
   docker compose exec mysql sh -c \
     'mysqldump -u root -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines \
      --triggers --default-character-set=utf8mb4 tech_community' > backup_$(date +%Y%m%d%H%M).sql
   ```
   小库也可先 `docker compose stop backend` 再整体复制 `./.data/mysql` 目录。
2. 迁移失败（启动报错）：
   - MySQL 的 DDL 隐式提交，**已执行的部分不会回滚**，先评估残留（`SHOW TABLES` / `SHOW CREATE TABLE`）；
   - 修正脚本**内容**（此时它还没成功执行，允许改）或换新版本号重写，重启即可；
   - 若 history 里残留 `success=0` 记录，修正后 Flyway 会提示 `validate failed`，
     用 `flyway repair` 语义处理：删除该条失败记录（或整体恢复备份），再重启；
   - 结构已被改脏且难以局部修复时，直接 `mysql < backup_xxx.sql` 回到迁移前状态。
3. 已成功但业务要回退：**不要删 history 记录硬回滚**，正确做法是
   - 恢复备份库；或
   - 新增一个「反向」脚本（如 `V5__drop_project_stars.sql`）在下一版抵消。

**绝对不要**在业务库上执行 `flyway clean`（配置已 `clean-disabled: true` 双保险）。

---

## 7. 既有 SQLite 库的数据迁入 MySQL（一次性）

存量数据在旧 SQLite 文件里（本地默认 `./.data/sqlite/tech_community.db`；容器里是旧 `tc-sqlite` 卷的 `/app/data/tech_community.db`）。MySQL 是全新空库，表结构由 Flyway 建、数据必须另外搬。本节只适用于「把这个 SQLite 文件搬进一个全新 MySQL 空库」这一次性场景，已经在用的 MySQL 库不要重复执行。下面所有命令都在项目根目录（含 `docker-compose.yml` 的那层）执行，宿主机需要 `sqlite3` 与 `docker compose`。

本节路线是「**先让 Flyway 建好表，再往里灌数据**」，对应第 3 节场景一。另一条「表和数据都在、最后才接入 Flyway」的路线（先手工建表 + 导入，再由 `baseline-on-migrate` 打基线跳过 `V1`）见第 3 节场景二；两条路线任选一条，不要混用。

### 7.1 整体顺序（按序执行，颠倒会撞主键）

| 步骤 | 动作 | 关键点 |
|---|---|---|
| 1 | 起 `mysql` + `backend`，让 Flyway 跑完 `V1` | 表结构由 Flyway 建，**不要**自己灌 SQLite 的 `CREATE TABLE` |
| 2 | 停掉 `backend` | 导入期间不接受读写，避免写请求被第 3 步的 `TRUNCATE` 一起清掉 |
| 3 | `TRUNCATE` 这 7 张表 | `V1` 自带种子数据（profile / project / article / admin 各有若干行），不清会和既有数据撞主键与唯一键 |
| 4 | 导出 CSV → 拷进容器 → 逐表 `LOAD DATA` | 显式列名、显式 `id`、时间规整到 `yyyy-MM-dd HH:mm:ss` |
| 5 | 校正 `AUTO_INCREMENT`、核对行数，再启动 `backend` | 自增不能依赖隐式行为，见 7.7 |

### 7.2 第 1–2 步：先让 Flyway 建表，再停业务

```bash
docker compose up -d mysql
docker compose up -d backend
docker compose logs -f backend   # 等到出现 Successfully applied 1 migration / 健康检查通过
docker compose stop backend      # 导入期间停业务，第 5 步再启动
```

空库首启会执行 `V1__baseline.sql`：建 7 表 + 12 索引 + 种子数据，并写入 `flyway_schema_history` 的 `version=1` 记录。

### 7.3 第 3 步：清空 7 张表（去掉 V1 种子）

> 破坏性操作：`TRUNCATE` 不可回滚。执行前确认 ① 这是本次迁移专用的空库、② 已按第 6 节做过 `mysqldump` 备份、③ `backend` 已停。

```bash
docker compose exec -T mysql sh -c 'mysql -u root -p"$MYSQL_ROOT_PASSWORD" tech_community' <<'SQL'
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE message;
TRUNCATE TABLE article;
TRUNCATE TABLE project;
TRUNCATE TABLE ai_chat_log;
TRUNCATE TABLE admin;
TRUNCATE TABLE profile;
TRUNCATE TABLE sys_config;
SET FOREIGN_KEY_CHECKS = 1;
SQL
```

`flyway_schema_history` 不要动：清掉它会让 Flyway 重新打基线，已执行的 `V2+` 会被当成未执行而重跑。

### 7.4 第 4 步之一：从 SQLite 导出 CSV

7 张表的列顺序以 `V1__baseline.sql` 为准（见下表）。导出时**显式写列名，不要 `SELECT *`**：SQLite 历史结构可能用 `ALTER TABLE` 追加过列，`*` 的列顺序与 MySQL 建表顺序不一定一致，`LOAD DATA` 会整行错位且不报错。

| 表 | 列（导入/导出顺序） | 需规整的时间列 |
|---|---|---|
| `profile` | id, name, title, avatar, intro, about, location, email, github, focus, frontend_stack, backend_stack, ai_stack, education, experience, update_time | update_time |
| `project` | id, title, subtitle, description, cover, category, tech_stack, gallery, links, highlight, sort, status, create_time, update_time | create_time, update_time |
| `article` | id, title, slug, summary, content, cover, category, tags, view_count, reading_time, status, ai_summary, top, sort, create_time, update_time | create_time, update_time |
| `message` | id, nickname, email, content, target_type, target_id, ip, status, create_time | create_time |
| `admin` | id, username, password, nickname, last_login_time, last_login_ip, status, create_time, update_time | last_login_time, create_time, update_time |
| `ai_chat_log` | id, session_id, question, answer, context_used, ip, create_time | create_time |
| `sys_config` | config_key, config_value, updated_at | updated_at |

**时间格式规整**：MySQL 的 `DATETIME` 只接受 `yyyy-MM-dd HH:mm:ss`。SQLite 里这些列是 `TEXT`，可能是 `2026-11-24 23:33:00`，也可能带 `T`、带毫秒或带 `Z`（如 `2026-11-24T23:33:00.000Z`）。统一在导出 SQL 里用 `strftime('%Y-%m-%d %H:%M:%S', 列)` 规整：该函数对已是目标格式的字符串原样返回，对 `NULL` 返回 `NULL`（导出成空字段）。

```bash
DB="./.data/sqlite/tech_community.db"
OUT="./.data/migration/csv"
mkdir -p "$OUT"

sqlite3 -header -csv "$DB" "SELECT id, name, title, avatar, intro, about, location, email, github, \
  focus, frontend_stack, backend_stack, ai_stack, education, experience, \
  strftime('%Y-%m-%d %H:%M:%S', update_time) AS update_time FROM profile;" > "$OUT/profile.csv"

sqlite3 -header -csv "$DB" "SELECT id, title, subtitle, description, cover, category, tech_stack, \
  gallery, links, highlight, sort, status, \
  strftime('%Y-%m-%d %H:%M:%S', create_time) AS create_time, \
  strftime('%Y-%m-%d %H:%M:%S', update_time) AS update_time FROM project;" > "$OUT/project.csv"

sqlite3 -header -csv "$DB" "SELECT id, title, slug, summary, content, cover, category, tags, \
  view_count, reading_time, status, ai_summary, top, sort, \
  strftime('%Y-%m-%d %H:%M:%S', create_time) AS create_time, \
  strftime('%Y-%m-%d %H:%M:%S', update_time) AS update_time FROM article;" > "$OUT/article.csv"

sqlite3 -header -csv "$DB" "SELECT id, nickname, email, content, target_type, target_id, ip, status, \
  strftime('%Y-%m-%d %H:%M:%S', create_time) AS create_time FROM message;" > "$OUT/message.csv"

sqlite3 -header -csv "$DB" "SELECT id, username, password, nickname, \
  strftime('%Y-%m-%d %H:%M:%S', last_login_time) AS last_login_time, last_login_ip, status, \
  strftime('%Y-%m-%d %H:%M:%S', create_time) AS create_time, \
  strftime('%Y-%m-%d %H:%M:%S', update_time) AS update_time FROM admin;" > "$OUT/admin.csv"

sqlite3 -header -csv "$DB" "SELECT id, session_id, question, answer, context_used, ip, \
  strftime('%Y-%m-%d %H:%M:%S', create_time) AS create_time FROM ai_chat_log;" > "$OUT/ai_chat_log.csv"

sqlite3 -header -csv "$DB" "SELECT config_key, config_value, \
  strftime('%Y-%m-%d %H:%M:%S', updated_at) AS updated_at FROM sys_config;" > "$OUT/sys_config.csv"

# Windows / Git Bash 下 sqlite3 输出 CRLF，先规整为 LF，否则每行末尾的 \r 会粘到最后一个字段上
sed -i 's/\r$//' "$OUT"/*.csv
```

`./.data/` 已被 `.gitignore` 覆盖，CSV 不会进仓库。导出后先体检时间列（返回 `0` 才继续）：

```bash
sqlite3 "$DB" "SELECT COUNT(*) FROM article WHERE create_time IS NOT NULL AND strftime('%Y-%m-%d %H:%M:%S', create_time) IS NULL;"
```

不为 `0` 说明该表存在非标准时间（如 `2026/11/24`、带中文的日期），先 `UPDATE` 修成标准格式，否则导入会报 `Incorrect datetime value`。把 `article` / `create_time` 按上表逐列替换，7 张表的时间列都过一遍。

### 7.5 第 4 步之二：把 CSV 拷进 mysql 容器

容器里的 `mysql` 客户端只能读容器内文件，而 compose 中 `mysql` 服务只挂了 `./.data/mysql:/var/lib/mysql`（InnoDB 数据目录，往里放文件会被当成数据文件），没有可用的导入挂载点。因此用 `docker compose cp` 拷入，不改 `docker-compose.yml`：

```bash
docker compose exec -T mysql sh -c 'rm -rf /tmp/migration && mkdir -p /tmp/migration'
for t in profile project article message admin ai_chat_log sys_config; do
  docker compose cp "./.data/migration/csv/$t.csv" "mysql:/tmp/migration/$t.csv"
done
docker compose exec -T mysql ls -l /tmp/migration
```

另一种做法是给 `mysql` 服务加一行 `- ./.data/migration/csv:/import:ro` 挂载，再把下面语句里的 `/tmp/migration` 换成 `/import`；但那要改 compose 文件并重建容器，一次性迁移不值当，故本节采用 `cp`。

### 7.6 第 4 步之三：逐表 LOAD DATA

MySQL 8.0 服务端默认 `local_infile=OFF`、客户端也默认不允许读本地文件，两侧都要放开（`SET GLOBAL` 只对之后新建的连接生效，容器重建后复位，一次性迁移足够）：

```bash
docker compose exec -T mysql sh -c 'mysql -u root -p"$MYSQL_ROOT_PASSWORD" tech_community' <<'SQL'
SET GLOBAL local_infile = 1;
SHOW VARIABLES LIKE 'local_infile';
SQL
```

7 张表逐表导入：

```bash
docker compose exec -T mysql sh -c 'mysql --local-infile=1 --default-character-set=utf8mb4 -u root -p"$MYSQL_ROOT_PASSWORD" tech_community' <<'SQL'
LOAD DATA LOCAL INFILE '/tmp/migration/profile.csv' INTO TABLE profile
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, name, title, avatar, intro, about, location, email, github, focus, frontend_stack, backend_stack, ai_stack, education, experience, @update_time)
SET update_time = NULLIF(@update_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/project.csv' INTO TABLE project
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, title, subtitle, description, cover, category, tech_stack, gallery, links, highlight, sort, status, @create_time, @update_time)
SET create_time = NULLIF(@create_time, ''), update_time = NULLIF(@update_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/article.csv' INTO TABLE article
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, title, slug, summary, content, cover, category, tags, view_count, reading_time, status, ai_summary, top, sort, @create_time, @update_time)
SET create_time = NULLIF(@create_time, ''), update_time = NULLIF(@update_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/message.csv' INTO TABLE message
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, nickname, email, content, target_type, target_id, ip, status, @create_time)
SET create_time = NULLIF(@create_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/admin.csv' INTO TABLE admin
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, username, password, nickname, @last_login_time, last_login_ip, status, @create_time, @update_time)
SET last_login_time = NULLIF(@last_login_time, ''), create_time = NULLIF(@create_time, ''), update_time = NULLIF(@update_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/ai_chat_log.csv' INTO TABLE ai_chat_log
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(id, session_id, question, answer, context_used, ip, @create_time)
SET create_time = NULLIF(@create_time, '');

LOAD DATA LOCAL INFILE '/tmp/migration/sys_config.csv' INTO TABLE sys_config
CHARACTER SET utf8mb4 FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '' LINES TERMINATED BY '\n' IGNORE 1 LINES
(config_key, config_value, @updated_at)
SET updated_at = NULLIF(@updated_at, '');
SQL
```

写法里有 5 处是刻意为之，不能省：

1. **语句末尾的列列表**：`LOAD DATA` 不带列列表时按建表顺序填，与 CSV 顺序一旦不同就整行错位，且不报错；
2. **`ESCAPED BY ''` 关掉转义**：默认转义符是 `\`，Markdown 正文里的 `\` 会被吞掉（`\n` 被解释成换行），`article.content`、`profile.about`、`project.description` 这类 MEDIUMTEXT 会静默损坏；
3. **`OPTIONALLY ENCLOSED BY '"'`**：`sqlite3 -csv` 会给含逗号/引号/换行的字段加双引号，MySQL 认这个引号后，字段内的换行与 `""`（转义后的双引号）都能正确还原；
4. **可空时间列走 `@变量 + NULLIF`**：SQLite 的 `NULL` 导出成空字段，`DATETIME` 在严格模式下遇到空字符串会报 `Incorrect datetime value`（`Incorrect datetime value: ''`），只有 `NULLIF(@x, '')` 能还原成 `NULL`；NOT NULL 的时间列同样走这套，非空值原样通过；
5. **`IGNORE 1 LINES`**：跳过 `-header` 产生的表头行。

`sys_config` 的主键是 `config_key`，没有自增列；其余 6 张的自增处理见下一节。

### 7.7 第 5 步：校正自增、核对行数，再开业务

显式写入 `id` 时 InnoDB 通常会把自增计数器认到 `max(id)+1`，但这依赖「每次都成功写入更大的 id」：中途有行失败、或最大 id 的那行随后被删，计数器就可能停在较低值，下一次不带 `id` 的 `INSERT` 会直接撞主键。所以迁移收尾统一把计数器定死，不依赖隐式行为（`sys_config` 无自增，跳过）：

```bash
for t in profile project article message admin ai_chat_log; do
  docker compose exec -T mysql sh -c "mysql -u root -p\"\$MYSQL_ROOT_PASSWORD\" tech_community" <<SQL
SET @m = (SELECT IFNULL(MAX(id), 0) + 1 FROM $t);
SET @s = CONCAT('ALTER TABLE $t AUTO_INCREMENT = ', @m);
PREPARE st FROM @s; EXECUTE st; DEALLOCATE PREPARE st;
SQL
done
```

必须在导入**之后**执行：`ALTER TABLE ... AUTO_INCREMENT` 只能往上抬，设成小于 `max(id)+1` 的值会被静默忽略，不会报错。

行数逐表比对（两段输出应完全一致）：

```bash
# SQLite 侧
for t in profile project article message admin ai_chat_log sys_config; do
  echo "$t $(sqlite3 "$DB" "SELECT COUNT(*) FROM $t;")"
done
```

```bash
# MySQL 侧
docker compose exec -T mysql sh -c 'mysql -N -B -u root -p"$MYSQL_ROOT_PASSWORD" tech_community' <<'SQL'
SELECT 'profile', COUNT(*) FROM profile UNION ALL
SELECT 'project', COUNT(*) FROM project UNION ALL
SELECT 'article', COUNT(*) FROM article UNION ALL
SELECT 'message', COUNT(*) FROM message UNION ALL
SELECT 'admin', COUNT(*) FROM admin UNION ALL
SELECT 'ai_chat_log', COUNT(*) FROM ai_chat_log UNION ALL
SELECT 'sys_config', COUNT(*) FROM sys_config;
SQL
```

都对上再启动业务：

```bash
docker compose start backend && docker compose logs -f backend
```

然后打一次读接口确认数据在（`/api/profile`、`/api/articles`、`/api/projects`），再在管理端改一条数据确认能写、且新生成的 `id` 不与既有数据冲突。

### 7.8 路径 B：手写 INSERT（表少、量小时）

不想开 `local_infile` 时，按 `V1__baseline.sql` 里的种子数据格式，把 CSV 中的行拼成 `INSERT INTO 表 (列...) VALUES (...);` 逐表执行。约束与路径 A 相同：显式列名、显式 `id`、时间写成 `yyyy-MM-dd HH:mm:ss`；字符串里的单引号写成 `''`，Markdown 内容里的 `\` 要写成 `\\`（MySQL 默认把 `\` 当转义符）。比 `LOAD DATA` 慢很多，但每条都是显式语句，出错能立刻定位到行。

**必须保留原 id 的原因**：

- `message.target_id` 指向 `article.id`（`target_type=article`），重新分配文章 id 会让留言挂到错误的文章上；
- `ai_chat_log.session_id` 与 Redis 里的会话上下文一一对应，日志保持原样才可回溯；
- 管理端与接口返回的 `id` 会被外部收藏、分享链接引用，重新编号会让这些引用失效；
- `profile` 是单行表、`sys_config` 用 `config_key` 做主键，本身没有自增冲突，但同样原样搬，便于与旧库逐行对账。

### 7.9 不要做的事

- 不要把 SQLite 的 `CREATE TABLE` 灌进 MySQL：类型、自增、索引语法完全不同，还会顶掉 Flyway 的基线，导致后续 `V1` 无法执行；
- 不要用 `SELECT *` 导出 CSV，也不要在 `LOAD DATA` 里省略列列表：列顺序不一致会整行错位且不报错；
- 不要在导入过程中让 `backend` 保持运行：第 3 步的 `TRUNCATE` 与导入期间的写请求会互相踩，业务还会读到半套数据；
- 不要在导入后删除 `flyway_schema_history`：历史一旦缺失，`baseline-on-migrate` 会重新打基线，已跑过的 `V2+` 会被当成未执行而重跑。

---

## 8. Docker / 部署相关

- 容器启动即自动迁移：连接信息由 compose 注入（`MYSQL_HOST=mysql` / `MYSQL_PORT=3306` /
  `MYSQL_DATABASE` / `MYSQL_USER` / `MYSQL_PASSWORD`），
  首次启动空库 → 自动跑 `V1` 建表灌种子；库内已有表且无 history → 自动打基线跳过 `V1`。
- 迁移脚本**打进 jar**（`classpath:db/migration`），不需要额外挂载目录、也不需要手工执行 SQL。
- 升级镜像：`BACKEND_TAG` 递增 → 新镜像里带上新的 `V<n>` 脚本 → 重启容器自动迁移。

---

## 9. 常见报错对照

| 日志 | 原因 | 处理 |
|---|---|---|
| `Validate failed: Migrations have failed validation ... checksum mismatch` | 已执行过的脚本被改过 | 恢复原脚本；确需修改则新增脚本（不要改旧文件） |
| `Migration V2__xxx.sql failed ... Table 'project' already exists` | 脚本用了 `CREATE TABLE` 但表已存在（多人各自建过） | 确认库现状后改脚本为 `ALTER`，或补 history 记录 |
| `No database found to handle jdbc:mysql://...` | 缺 MySQL 支持模块 | `pom.xml` 引入 `org.flywaydb:flyway-mysql`（版本走 BOM） |
| `Access denied for user 'tech_community'@'...'` | 口令错 / 用户未被授权到该库 | 核对 `.env` 的 `MYSQL_PASSWORD`，必要时 `docker compose down -v` 重建数据目录 |
| `Unknown database 'tech_community'` | 库未创建（卷已存在但初始化失败过） | 检查 mysql 容器日志；空卷重启一次，或手工 `CREATE DATABASE` |
| `Communications link failure` / `Connection refused` | MySQL 未起或未就绪 | `depends_on: condition: service_healthy` 已保证顺序，仍失败则看 `docker compose logs mysql` |
| `Found non-empty schema(s) "tech_community" without schema history table ... baseline` | 导入过数据的库首次接入 Flyway | 属正常：`baseline-on-migrate=true` 会自动打基线，无需人工干预 |

---

## 10. 与文档的关系

- 表结构设计的说明性文档在 `docs/DATABASE_DESIGN.md`（本任务不动 docs 目录）；
  两者若冲突，**以本目录脚本为准**，并回头同步说明文档。
- 迁移方案的决策记录（为什么从 init.sql 切到 Flyway）见 git 提交信息与 `docs/CURRENT_STATUS.md`。
*（内容由AI生成，仅供参考）*
