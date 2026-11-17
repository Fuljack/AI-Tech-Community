package com.fuljack.community.infra.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * JWT 工具类：基于 jjwt 0.12.x API（JwtBuilder / JwtParser 链式调用）。
 * 配置项：jwt.secret / jwt.expire(天) / jwt.header / jwt.prefix
 */
@Slf4j
@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    /** 有效期（秒），默认 7 天 */
    @Value("${jwt.expire:7}")
    private Long expireDays;

    private SecretKey key;

    @PostConstruct
    void init() {
        // secret 至少 32 字节（256 bit）以满足 HS256
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            byte[] padded = new byte[32];
            System.arraycopy(bytes, 0, padded, 0, bytes.length);
            bytes = padded;
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    /**
     * 生成 token。
     *
     * @param adminId  账号 ID（写入 sub）
     * @param username 用户名（写入 username 私有 claim）
     * @return JWT 字符串
     */
    public String generate(Long adminId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", username);
        long now = System.currentTimeMillis();
        long ttl = expireDays * 24 * 60 * 60 * 1000L;
        return Jwts.builder()
                .subject(String.valueOf(adminId))
                .claims(claims)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl))
                .signWith(key)
                .compact();
    }

    /**
     * 解析 token。
     */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** 有效期（秒） */
    public Long getExpireSeconds() {
        return expireDays * 24 * 60 * 60L;
    }
}
