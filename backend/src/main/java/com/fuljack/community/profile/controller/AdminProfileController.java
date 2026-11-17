package com.fuljack.community.profile.controller;

import com.fuljack.community.common.Result;
import com.fuljack.community.profile.dto.ProfileAvatarDTO;
import com.fuljack.community.profile.service.ProfileService;
import com.fuljack.community.profile.vo.ProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端 · 个人信息（本轮仅补头像保存）。
 *
 * <p>受 {@code AuthInterceptor} 统一保护（{@code /api/admin/**} 需 JWT）。</p>
 *
 * <p>为什么只做头像：图片本地上传链路要求「头像由管理页控制」，而
 * {@code ProfileService} 原先只有读接口（PUT /api/admin/profile 整体保存属
 * Task-C009 遗留项 R1，涉及 JSON 字段序列化，本轮不做）。此处只新增一个最小、
 * 无副作用风险的字段级保存接口。</p>
 */
@Tag(name = "Admin · Profile", description = "管理端 · 个人信息（头像）")
@RestController
@RequestMapping("/api/admin/profile")
@RequiredArgsConstructor
public class AdminProfileController {

    private final ProfileService profileService;

    @PutMapping("/avatar")
    @Operation(summary = "保存个人头像",
            description = "avatar 传 /uploads/yyyy/MM/xxx.png 相对路径或 http(s) 外链，空串表示清空")
    public Result<ProfileVO> updateAvatar(@RequestBody @Valid ProfileAvatarDTO dto) {
        return Result.ok("头像已保存", profileService.updateAvatar(dto.getAvatar()));
    }
}
