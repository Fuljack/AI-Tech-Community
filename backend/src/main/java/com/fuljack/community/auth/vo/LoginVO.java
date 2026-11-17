package com.fuljack.community.auth.vo;

import lombok.Data;

/**
 * 登录响应：JWT token + 账号基本信息
 */
@Data
public class LoginVO {

    /** JWT */
    private String token;

    /** 过期时间（秒） */
    private Long expiresIn;

    /** 账号信息 */
    private AdminInfo admin;

    @Data
    public static class AdminInfo {
        private Long id;
        private String username;
        private String nickname;
    }
}
