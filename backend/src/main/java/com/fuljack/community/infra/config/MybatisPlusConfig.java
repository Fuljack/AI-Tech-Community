package com.fuljack.community.infra.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 配置：注册分页插件
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // MySQL 方言分页：拼接 LIMIT ?,?
        // 方言必须与真实数据源一致，写错不会立刻报错，而是悄悄生成另一种数据库的分页 SQL
        // （SQLite/MySQL 都支持 LIMIT offset,size，但 COUNT 优化与关键字转义差异会在
        //  order by / 复杂查询上暴露），故随持久层迁移同步改为 MYSQL。
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
