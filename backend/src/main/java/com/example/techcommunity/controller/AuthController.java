package com.example.techcommunity.controller;

import com.example.techcommunity.common.Result;
import com.example.techcommunity.dto.AdminLoginDTO;
import com.example.techcommunity.service.AdminService;
import com.example.techcommunity.vo.LoginVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端认证 Controller
 *
 * - POST /api/auth/login   公开（BCrypt 校验 + JWT 签发）
 * - POST /api/auth/logout  需要已登录（Header 携带 Bearer token）
 */
@Tag(name = "Auth · 管理端认证")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AdminService adminService;

    @Operation(summary = "管理端登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody AdminLoginDTO dto, HttpServletRequest request) {
        return Result.ok(adminService.login(dto, request));
    }

    /**
     * 退出登录：JWT 无状态，客户端丢弃 token 即可。
     * 服务端仅返回成功，便于前端在拦截器统一处理（清 store + 跳登录）。
     */
    @Operation(summary = "管理端退出")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }
}
