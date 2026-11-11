---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_bde7e517dd7911f19280525400393706
    ReservedCode1: YAO/gkg06cFBycvj6cfYoA+dRDtiG4hLvIvllpqKX2LVyS7Iys86FqtI2MWlF9vozgUAmOTPNd4xSnBmDO+LU9Q8aIGHFOZQbJLwmsWGKGukrSPGnelG0HKjhh/VfYY8IilZGMmXKZEnj/JwraEaXNFmTPC5G3AhQ6dQr8TYgTyrZ2yffYsNmGxUnmc=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_bde7e517dd7911f19280525400393706
    ReservedCode2: YAO/gkg06cFBycvj6cfYoA+dRDtiG4hLvIvllpqKX2LVyS7Iys86FqtI2MWlF9vozgUAmOTPNd4xSnBmDO+LU9Q8aIGHFOZQbJLwmsWGKGukrSPGnelG0HKjhh/VfYY8IilZGMmXKZEnj/JwraEaXNFmTPC5G3AhQ6dQr8TYgTyrZ2yffYsNmGxUnmc=
---

# 数据库迁移目录（SQLite）

本目录用于存放**增量**数据库变更脚本（加字段 / 加索引 / 加表 / 修数据），与 `../init.sql`（初始化建库）分开管理。

> ⚠️ 现状说明（务必先读完再动手）
>
> 1. **项目当前没有引入 Flyway / Liquibase**，`pom.xml` 里没有任何迁移框架依赖。
> 2. 启动时唯一被自动执行的是 `src/main/resources/db/init.sql`（由 `application.yml` 的
>    `spring.sql.init.mode: always` + `schema-locations: classpath:/db/init.sql` 触发），**每次后端启动都会跑一遍**。
> 3. `init.sql` 只使用 `CREATE TABLE IF NOT EXISTS` / `CREATE INDEX IF NOT EXISTS` / `INSERT OR IGNORE`，
>    **没有也不允许出现 `DROP TABLE`**（脚本内注释明确禁止），因此它是"缺啥补啥"的幂等脚本，
>    但对**已经存在的表不会做任何结构修改**——`CREATE TABLE IF NOT EXISTS` 遇到旧表直接跳过。
> 4. 所以：**给已有表加字段，本目录里的 `ALTER TABLE` 脚本不会被自动执行**，必须由发版人手工执行一次。
>    本目录只是骨架与约定，不是自动迁移系统。

---

## 一、命名规则

```
V<版本>__<说明>.sql
```

- `V` 固定大写前缀，`<版本>` 用与镜像 tag 对齐的版本号，`__` 是**两个下划线**，`<说明>` 用英文或拼音短横线短语，禁止空格。
- 示例：`V0.1.1__add_project_stars.sql`、`V0.2__create_visitor_log.sql`。
- 一次变更一个文件，**不要**把多个无关变更塞进同一个脚本。
- 已发布的脚本**冻结**，禁止回头修改；改错了就再新增一个脚本修正。

## 二、脚本内容约定

| 约定 | 原因 |
| --- | --- |
| 语句以 `;` 结尾，一语句一行，便于定位失败点 | 手工执行时需要逐条判断是否已生效 |
| 变更前先写「检查语句」（`pragma_table_info` / `sqlite_master`），变更后写「验证语句」 | SQLite **不支持** `ALTER TABLE ... IF NOT EXISTS`，也无法在纯 SQL 里写条件 DDL，只能靠人先查后执行 |
| 加字段给默认值（`DEFAULT ...`）或允许 NULL | 旧库已有行需要可空/有默认，否则会写入失败 |
| 时间字段用 `TEXT` + `datetime('now','localtime')` | SQLite 无 `ON UPDATE CURRENT_TIMESTAMP`，更新时间由应用层维护 |
| 布尔用 `INTEGER` 0/1，JSON 用 `TEXT` 存字符串 | SQLite 无 BOOLEAN / JSON 原生类型（与 `init.sql` 一致） |
| 严禁 `DROP TABLE` / `DROP COLUMN` 清数据；确需删列用「新建表 + 数据搬迁 + 改名」并单独评审 | 避免误清管理端已写入的内容 |
| 脚本执行后可重复执行不报错（用 `IF NOT EXISTS` / `INSERT OR IGNORE` / 先查后建） | 手工操作最容易重复执行 |

## 三、新表 / 新字段的两处同步要求

新增结构时**要改两份文件**，否则全新安装与老库升级会分叉：

1. **全新安装**（空库）→ 把新结构也写进 `../init.sql`（`CREATE TABLE IF NOT EXISTS ...` 里直接带上新字段）。
2. **已有库升级** → 在本目录新增 `V<版本>__xxx.sql`，用 `ALTER TABLE ... ADD COLUMN` 补字段。

两者必须保持结果一致：老库跑完迁移后的表结构，要与新库由 `init.sql` 建出来的表结构相同。

## 四、如何执行迁移脚本（手工，发版前做一次）

先确认目标库位置：

| 运行方式 | 库文件路径 |
| --- | --- |
| Docker 部署（推荐） | 具名卷 `ai-tech-community_tc-sqlite` → 容器内 `/app/data/tech_community.db` |
| 本机源码直跑 | 项目根目录 `.data/sqlite/tech_community.db` |

**方式 A：本机有 sqlite3 客户端**（Windows 可装 sqlite3 命令行工具）

```powershell
sqlite3 "D:\项目\AI-Tech-Community\.data\sqlite\tech_community.db" ".read backend/src/main/resources/db/migration/V0.1.1__add_project_stars.sql"
```

**方式 B：库在 Docker 具名卷里**——先把库备份出来，拷到本机执行，再放回去（最稳）：

```powershell
# 1) 备份（强烈建议，出错可回滚）
docker run --rm -v ai-tech-community_tc-sqlite:/data -v ${PWD}:/backup alpine cp /data/tech_community.db /backup/tech_community.db.bak
# 2) 本机对该备份副本执行迁移脚本（见方式 A）
# 3) 校验结构无误后，把迁移后的文件写回卷内
docker run --rm -v ai-tech-community_tc-sqlite:/data -v ${PWD}:/backup alpine cp /backup/tech_community.db /data/tech_community.db
docker compose restart backend
```

> `tc-backend` 镜像基于 `eclipse-temurin:17-jre-jammy`，**容器内没有 sqlite3 命令行**，所以不能直接
> `docker exec tc-backend sqlite3 ...`。要么按上面方式 B 绕一圈，要么临时起一个带 sqlite3 的容器挂载该卷。

**方式 C：不手工执行**——在 Java 侧写一次性 `ApplicationRunner` 执行该 SQL，验证后删除。仅适合复杂数据修复，不推荐长期使用。

## 五、若将来要自动化

建议按此顺序演进（当前均**未实施**）：

1. 引入 `org.flywaydb:flyway-core`（SQLite 需 10.10+ 版本才原生支持，或用社区方言），
   把本目录改为 Flyway 默认的 `classpath:db/migration`，`V<版本>__<说明>.sql` 命名可直接沿用；
2. 同时把 `spring.sql.init.mode` 改为 `never`（否则 Flyway 与 `init.sql` 会双写建表，冲突）；
3. 首个 Flyway 脚本用 `baseline-on-migrate=true` 对既有库打基线，避免重复建表；
4. 每次发版把 `BACKEND_TAG` 递增，与 `V<版本>` 一一对应，形成可追溯链。

## 六、回滚

`docker compose down -v` **会直接删掉整个 `tc-sqlite` 卷**，不是回滚手段。
正确做法：执行迁移前用上面「方式 B 第 1 步」备份出的 `tech_community.db.bak` 覆盖回卷内，再重启后端。

---

文件清单：

| 文件 | 用途 |
| --- | --- |
| `README.md` | 本文件（约定与执行方式） |
| `V0__template.sql.template` | 脚本模板，复制后改名为 `V<版本>__<说明>.sql` 再填写 |
*（内容由AI生成，仅供参考）*
