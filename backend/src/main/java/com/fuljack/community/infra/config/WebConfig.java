package com.fuljack.community.infra.config;

import com.fuljack.community.auth.interceptor.AuthInterceptor;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web 配置：
 * 1. CORS（白名单制：仅本地开发/指定来源，默认不放行任意来源）
 * 2. JSON UTF-8（避免 Windows 默认 GBK 把中文搞乱）
 * 3. AuthInterceptor 注册：拦截 /api/admin/**
 *
 * <p><b>安全说明（Task-E019）</b>：生产环境为同源部署（Nginx 反代 /api），
 * 浏览器不会触发跨域请求，CORS 只为本地开发服务。因此白名单
 * <b>未配置或为空时一律不注册 CORS 映射</b>，绝不回落到 {@code "*"}；
 * 早期实现使用 {@code allowedOriginPatterns("*") + allowCredentials(true)}，
 * 等价于允许任意站点携带 Cookie 调用接口，属于上线前必须修掉的短板。</p>
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    /** 允许跨域的 HTTP 方法（项目实际用到的集合） */
    private static final String[] ALLOWED_METHODS = {"GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"};

    private final AuthInterceptor authInterceptor;

    /**
     * CORS 来源白名单，逗号分隔。
     * 由 application.yml 的 {@code app.cors.allowed-origins} 注入，支持环境变量
     * {@code CORS_ALLOWED_ORIGINS} 覆盖；未配置时默认空（即不开放跨域）。
     */
    @Value("${app.cors.allowed-origins:}")
    private String allowedOriginsRaw;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/admin/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> origins = parseOrigins(allowedOriginsRaw);
        if (origins.isEmpty()) {
            // 安全缺省：未配置白名单即不开放跨域，同源部署不受影响
            log.warn("未配置 app.cors.allowed-origins（或值为空），本次启动不开放任何跨域来源");
            return;
        }
        log.info("CORS 白名单已生效，允许来源 {} 个：{}", origins.size(), origins);
        registry.addMapping("/api/**")
                .allowedOrigins(origins.toArray(new String[0]))
                .allowedMethods(ALLOWED_METHODS)
                .allowedHeaders("*")
                // 白名单来源被逐个回显（不使用通配），因此携带凭据是安全的
                .allowCredentials(true)
                .maxAge(3600);
    }

    /**
     * 解析并校验白名单：按逗号切分、去空白、去重，只保留 http(s) 绝对来源。
     * {@code "*"} 以及带通配符的条目会被丢弃并告警，防止误配重新放大攻击面。
     */
    private static List<String> parseOrigins(String raw) {
        Set<String> result = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return new ArrayList<>();
        }
        for (String item : raw.split(",")) {
            String origin = item.trim();
            if (origin.isEmpty()) {
                continue;
            }
            // 去掉尾部斜杠，避免 "http://localhost:5173/" 与实际 Origin 头不一致
            while (origin.endsWith("/")) {
                origin = origin.substring(0, origin.length() - 1);
            }
            if ("*".equals(origin) || origin.contains("*")) {
                log.warn("CORS 白名单条目 [{}] 含通配符，已忽略（白名单必须是精确来源）", origin);
                continue;
            }
            if (!origin.startsWith("http://") && !origin.startsWith("https://")) {
                log.warn("CORS 白名单条目 [{}] 不是合法的 http(s) 来源，已忽略", origin);
                continue;
            }
            result.add(origin);
        }
        return new ArrayList<>(result);
    }

    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {
        MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter();
        converter.setDefaultCharset(StandardCharsets.UTF_8);
        converter.setSupportedMediaTypes(List.of(
                MediaType.APPLICATION_JSON,
                new MediaType("application", "json", StandardCharsets.UTF_8),
                MediaType.APPLICATION_JSON_UTF8
        ));
        converters.add(0, converter);
    }
}
