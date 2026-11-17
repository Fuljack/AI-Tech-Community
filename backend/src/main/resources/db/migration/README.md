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
SQLite 支持**内建在 `flyway-core`** 里，无需额外 artifact（`flyway-database-sqlite` 在 Maven Central 不存在）。

---

## 3. 三种启动场景的实际行为（已实测）

| 场景 | Flyway 行为 | 结果 |
|---|---|---|
| **全新空库**（库文件不存在 / 无任何表） | 建 `flyway_schema_history` → 执行 `V1` | 7 表 + 12 索引 + 种子数据齐全，history 记录 `version=1, type=SQL, success=1` |
| **已有数据的老库**（有业务表、无 `flyway_schema_history`） | 建 history 表并写入**基线记录** `version=1, type=BASELINE`；`V1` **视为已执行，不再跑** | 日志 `Schema "main" is up to date. No migration necessary.`；原有数据条数、表结构、索引全部不变 |
| **已迁移过的库重复启动** | 比对 history，全部已执行 | 日志同上，无重复执行、无报错、无数据变化 |

要点：`baseline-version=1` 与 `V1__baseline.sql` 的版本号**必须保持相等**。若改成 0 或删掉基线，
Flyway 会在老库上真的去执行 `V1`，直接 `table already exists` 失败（这正是我们想避免的事）。

---

## 4. 写一个新迁移脚本

1. 复制 `V0__template.sql.template`，重命名为 `V<版本>__<说明>.sql`。
2. **版本号只增不减**，取整数递增：当前基线是 `V1`，下一个就是 `V2`、`V3`……
   （Flyway 支持 `V2.1`，但本项目统一用整数，避免版本比较踩坑。）
3. **一次迁移只做一件事**。加字段和加索引不要塞进同一个文件——失败时能精确定位、精确回退。
4. **脚本非幂等，按「只执行一次」写**（这是与旧 init.sql 最大的区别）：
   - 表 / 索引**不要**再写 `IF NOT EXISTS`：真出现重复建表应当是**失败**，而不是静默跳过；
   - 种子数据**不要**再用 `INSERT OR IGNORE`：冲突就该暴露出来；
   - 数据修复请用明确的 `WHERE`，不要靠 `OR REPLACE` 一把梭。
5. **已发布的脚本一律冻结**：进入任何环境（包括同事的本地库、测试、生产）之后就不能再改。
   改错了不要回头改文件，**新增一个脚本去修正**。
   `validate-on-migrate: true` 会用校验和比对，改动已执行脚本会导致启动直接失败。
6. 写完后自测：本地起一次后端 → 看日志 `Migrating schema "main" to version "N"` → 查表结构 / 数据。

### SQLite 语法约束（写脚本时必须遵守）

- 没有 `BOOLEAN` / `JSON` 类型：状态用 `INTEGER` 0/1，列表 / 对象用 `TEXT` 存 JSON 字符串；
- 没有 `ON UPDATE CURRENT_TIMESTAMP`：`update_time` 由应用层写入，或 `DEFAULT (datetime('now','localtime'))`；
- **不支持** `ALTER TABLE ... IF NOT EXISTS`、不支持 `DROP COLUMN` 前的条件判断、
  不支持一次 `ALTER` 加多列（SQLite 3.35+ 才支持 `DROP COLUMN`，本项目按最保守写法：**只加不改**）；
- 改列类型 / 改约束只能「建新表 → 拷数据 → 换名」，必须单独一个脚本并写清回退方案；
- **不要在迁移脚本里写 `PRAGMA journal_mode`**：Flyway 在事务内执行脚本，SQLite 不允许事务内切换日志模式。
  `journal_mode=WAL` 与 `foreign_keys=on` 已由 JDBC URL 保证
  （`jdbc:sqlite:...?foreign_keys=on&journal_mode=WAL`）。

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
FlywayExecutor : Database: jdbc:sqlite:...
DbMigrate      : Current version of schema "main": 1
DbMigrate      : Migrating schema "main" to version "2 - add project stars"
DbMigrate      : Successfully applied 1 migration to schema "main", now at version v2
```
已是最新时显示 `Schema "main" is up to date. No migration necessary.`

**方式 B：查库**

```sql
SELECT installed_rank, version, description, type, script, checksum, success, installed_on
FROM flyway_schema_history ORDER BY installed_rank;
```

`success = 0` 说明该脚本执行失败（SQLite 下 Flyway 单脚本在事务内，失败会整体回滚，
修好原因后重启即可重试）。

**方式 C：接口验证**（迁移改了业务表时）
起后端后打一次对应接口，确认字段能读能写。

---

## 6. 回滚 / 出错处理

Flyway 社区版**没有 undo**，本项目的回滚策略是「备份优先」：

1. **迁移前备份库文件**（库默认在项目根 `.data/sqlite/tech_community.db`，容器内为 `/app/data/tech_community.db`）：
   停后端 → 复制 `.db`（连同 `-wal` / `-shm`）到备份目录。
2. 迁移失败（启动报错）：
   - SQLite 下该脚本已整体回滚，库结构未变；
   - 修正脚本**内容**（此时它还没成功执行，允许改）或换新版本号重写，重启即可；
   - 若 history 里残留 `success=0` 记录，修正后 Flyway 会提示 `validate failed`，
     用 `flyway repair` 语义处理：删除该条失败记录（或整体恢复备份），再重启。
3. 已成功但业务要回退：**不要删 history 记录硬回滚**，正确做法是
   - 恢复备份库；或
   - 新增一个「反向」脚本（如 `V5__drop_project_stars.sql`）在下一版抵消。

**绝对不要**在业务库上执行 `flyway clean`（配置已 `clean-disabled: true` 双保险）。

---

## 7. Docker / 部署相关

- 容器启动即自动迁移：`SQLITE_PATH=/app/data/tech_community.db` 指向 named volume，
  首次启动空卷 → 自动跑 `V1` 建库灌种子；卷内已是老库 → 自动打基线跳过 `V1`。
- 迁移脚本**打进 jar**（`classpath:db/migration`），不需要额外挂载目录、也不需要手工执行 SQL。
- 升级镜像：`BACKEND_TAG` 递增 → 新镜像里带上新的 `V<n>` 脚本 → 重启容器自动迁移。

---

## 8. 常见报错对照

| 日志 | 原因 | 处理 |
|---|---|---|
| `Validate failed: Migrations have failed validation ... checksum mismatch` | 已执行过的脚本被改过 | 恢复原脚本；确需修改则新增脚本（不要改旧文件） |
| `Migration V2__xxx.sql failed ... table "project" already exists` | 脚本用了 `CREATE TABLE` 但表已存在（多人各自建过） | 确认库现状后改脚本为 `ALTER`，或补 history 记录 |
| `No database found to handle jdbc:sqlite:...` | 缺 SQLite 支持 | 本项目 `flyway-core` 已内建，出现该错说明依赖被移除或版本不匹配 |
| `Unable to obtain connection from database` | 库目录不存在 / 无写权限 | 先建目录（`.data/sqlite`），容器内确认 volume 权限归 `appuser` |
| `Found non-empty schema(s) "main" without schema history table ... baseline` | 老库首次接入 Flyway | 属正常：`baseline-on-migrate=true` 会自动打基线，无需人工干预 |

---

## 9. 与文档的关系

- 表结构设计的说明性文档在 `docs/DATABASE_DESIGN.md`（本任务不动 docs 目录）；
  两者若冲突，**以本目录脚本为准**，并回头同步说明文档。
- 迁移方案的决策记录（为什么从 init.sql 切到 Flyway）见 git 提交信息与 `docs/CURRENT_STATUS.md`。
