package com.fuljack.community.auth.service;

import com.fuljack.community.auth.dto.AdminLoginDTO;
import com.fuljack.community.auth.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 管理端 Service：登录态 + 账号 CRUD
 * 注意：本项目其它 Service 未继承 IService，这里保持一致（直接使用 AdminMapper）。
 */
public interface AdminService {

    /**
     * 登录：校验 BCrypt + 签发 JWT + 更新最后登录信息
     */
    LoginVO login(AdminLoginDTO dto, HttpServletRequest request);
}
