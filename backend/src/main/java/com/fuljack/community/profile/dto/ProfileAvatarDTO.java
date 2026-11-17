package com.fuljack.community.profile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 个人头像保存请求（PUT /api/admin/profile/avatar）。
 *
 * <p>avatar 允许三种取值：
 * <ul>
 *   <li>{@code /uploads/yyyy/MM/xxx.png} —— 本地上传/媒体库选中的相对路径（推荐）；</li>
 *   <li>{@code https://...} —— 外链头像，兼容历史数据；</li>
 *   <li>空串 —— 清空头像，前台回落为统一占位样式。</li>
 * </ul>
 * 不允许 {@code javascript:} 等伪协议，见 {@link com.fuljack.community.profile.service.impl.ProfileServiceImpl}。
 */
@Data
@Schema(description = "个人头像保存请求")
public class ProfileAvatarDTO {

    @Size(max = 512, message = "头像地址过长")
    @Schema(description = "头像地址：/uploads/... 相对路径或 http(s) 外链，空串表示清空",
            example = "/uploads/2026/11/avatar-1a2b3c.png")
    private String avatar;
}
