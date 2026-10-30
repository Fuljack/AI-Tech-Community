package com.example.techcommunity.interceptor;

import com.example.techcommunity.common.BusinessException;
import com.example.techcommunity.service.AdminService;
import com.example.techcommunity.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理端鉴权拦截器：拦截 /api/admin/** 与 /api/ai/admin/**
 * Header：Authorization: Bearer <token>
 * 校验通过则放行；否则抛 401 业务异常（GlobalExceptionHandler 转 Result.fail）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    @Value("${jwt.header:Authorization}")
    private String header;

    @Value("${jwt.prefix:Bearer }")
    private String prefix;

    private final JwtUtils jwtUtils;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // CORS 预检直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        String auth = request.getHeader(header);
        if (auth == null || !auth.startsWith(prefix)) {
            throw new BusinessException(401, "未登录");
        }
        String token = auth.substring(prefix.length()).trim();
        try {
            Claims claims = jwtUtils.parse(token);
            // 把 adminId 放到 request attribute，下游 Controller 可取
            request.setAttribute("adminId", Long.valueOf(claims.getSubject()));
        } catch (Exception e) {
            log.warn("JWT 解析失败：{}", e.getMessage());
            throw new BusinessException(401, "Token 无效或已过期");
        }
        return true;
    }
}
