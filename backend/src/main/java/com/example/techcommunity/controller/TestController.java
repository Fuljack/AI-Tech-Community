package com.example.techcommunity.controller;

import com.example.techcommunity.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 测试接口：用于验证工程启动 / 数据库连通 / Redis 连通
 */
@Slf4j
@Tag(name = "Test", description = "连通性测试")
@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private DataSource dataSource;

    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;

    @GetMapping("/hello")
    @Operation(summary = "基础连通")
    public Result<String> hello() {
        return Result.ok("hello, tech-community");
    }

    @GetMapping("/db")
    @Operation(summary = "数据库连通")
    public Result<Map<String, Object>> db() {
        Map<String, Object> data = new HashMap<>();
        try (Connection conn = dataSource.getConnection()) {
            data.put("connected", true);
            data.put("catalog", conn.getCatalog());
            data.put("url", conn.getMetaData().getURL());
            return Result.ok(data);
        } catch (Exception e) {
            log.error("DB connect failed", e);
            data.put("connected", false);
            data.put("error", e.getMessage());
            return Result.<Map<String, Object>>fail(500, "数据库连接失败: " + e.getMessage()).setData(data);
        }
    }

    @GetMapping("/redis")
    @Operation(summary = "Redis 连通")
    public Result<Map<String, Object>> redis() {
        Map<String, Object> data = new HashMap<>();
        try {
            if (redisTemplate == null) {
                data.put("connected", false);
                data.put("error", "Redis 未启用（本次启动已禁用 Redis 自动配置）");
                return Result.<Map<String, Object>>fail(503, "Redis 未启用").setData(data);
            }
            String key = "test:ping";
            redisTemplate.opsForValue().set(key, "pong", 30, TimeUnit.SECONDS);
            data.put("connected", true);
            data.put("set", key);
            data.put("get", redisTemplate.opsForValue().get(key));
            return Result.ok(data);
        } catch (Exception e) {
            log.error("Redis connect failed", e);
            data.put("connected", false);
            data.put("error", e.getMessage());
            return Result.<Map<String, Object>>fail(500, "Redis 连接失败: " + e.getMessage()).setData(data);
        }
    }
}