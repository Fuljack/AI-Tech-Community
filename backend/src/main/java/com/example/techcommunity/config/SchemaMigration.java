package com.example.techcommunity.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 轻量 Schema 迁移（Task-C009）。
 *
 * <p>init.sql 已改为幂等写法（CREATE TABLE IF NOT EXISTS + INSERT OR IGNORE），
 * 不再 DROP 表。但这也意味着：<b>已存在的旧表不会被重建，新加的列不会自动出现</b>。
 * 本组件在启动期检查各表的列，缺什么补什么（SQLite 的 ADD COLUMN 是原子的且不影响已有数据）。
 *
 * <p>新增列请同时更新：init.sql 的 CREATE TABLE、DATABASE_DESIGN.md、本类 MIGRATIONS。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SchemaMigration implements ApplicationRunner {

    /** 表名 → (列名, 列定义)。每次新增列在此登记一条。 */
    private static final List<String[]> MIGRATIONS = List.of(
            new String[]{"profile", "education", "TEXT NOT NULL DEFAULT '[]'"},
            new String[]{"profile", "experience", "TEXT NOT NULL DEFAULT '[]'"}
    );

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        for (String[] m : MIGRATIONS) {
            String table = m[0];
            String column = m[1];
            String definition = m[2];
            if (columnExists(table, column)) {
                continue;
            }
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            log.info("Schema 迁移：{} 表新增列 {}", table, column);
        }
    }

    private boolean columnExists(String table, String column) {
        // 用 SQLite 的 pragma_table_info 表值函数，精确取出列名（PRAGMA 直接查会返回多列）
        List<String> columns = jdbcTemplate.queryForList(
                "SELECT name FROM pragma_table_info(?)",
                String.class,
                table
        );
        return columns.contains(column);
    }
}
