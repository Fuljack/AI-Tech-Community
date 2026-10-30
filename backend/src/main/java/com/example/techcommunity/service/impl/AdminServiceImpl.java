package com.example.techcommunity.service.impl;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.techcommunity.common.BusinessException;
import com.example.techcommunity.dto.AdminLoginDTO;
import com.example.techcommunity.entity.Admin;
import com.example.techcommunity.mapper.AdminMapper;
import com.example.techcommunity.service.AdminService;
import com.example.techcommunity.utils.IpUtils;
import com.example.techcommunity.utils.JwtUtils;
import com.example.techcommunity.vo.LoginVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 管理端 Service 实现：BCrypt 校验 + JWT 签发 + 更新最后登录元数据
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final AdminMapper adminMapper;
    private final JwtUtils jwtUtils;

    @Override
    public LoginVO login(AdminLoginDTO dto, HttpServletRequest request) {
        Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>()
                .eq(Admin::getUsername, dto.getUsername()));

        // 统一提示：用户名或密码错误（避免泄露账号是否存在）
        if (admin == null || !BCrypt.checkpw(dto.getPassword(), admin.getPassword())) {
            throw new BusinessException(40001, "用户名或密码错误");
        }
        if (admin.getStatus() != null && admin.getStatus() == 0) {
            throw new BusinessException(40301, "账号已被禁用");
        }

        String token = jwtUtils.generate(admin.getId(), admin.getUsername());

        // 更新最后登录时间 / IP（不阻断登录流程）
        try {
            admin.setLastLoginTime(LocalDateTime.now().format(DT));
            admin.setLastLoginIp(IpUtils.getClientIp(request));
            adminMapper.updateById(admin);
        } catch (Exception e) {
            log.warn("更新最后登录信息失败：{}", e.getMessage());
        }

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setExpiresIn(jwtUtils.getExpireSeconds());
        LoginVO.AdminInfo info = new LoginVO.AdminInfo();
        info.setId(admin.getId());
        info.setUsername(admin.getUsername());
        info.setNickname(admin.getNickname());
        vo.setAdmin(info);
        return vo;
    }
}
