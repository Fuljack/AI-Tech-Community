package com.fuljack.community.profile.controller;

import com.fuljack.community.common.Result;
import com.fuljack.community.profile.service.ProfileService;
import com.fuljack.community.profile.vo.ProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人信息 Controller（公开）。
 * 对齐 API_DOCUMENT.md § 1.1：GET /api/profile
 */
@Tag(name = "Profile", description = "个人信息")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    @Operation(summary = "获取个人信息")
    public Result<ProfileVO> getProfile() {
        return Result.ok(profileService.getProfile());
    }
}
