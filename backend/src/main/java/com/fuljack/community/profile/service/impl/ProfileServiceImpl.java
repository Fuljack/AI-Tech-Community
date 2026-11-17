package com.fuljack.community.profile.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fuljack.community.common.BusinessException;
import com.fuljack.community.profile.entity.Profile;
import com.fuljack.community.profile.mapper.ProfileMapper;
import com.fuljack.community.profile.service.ProfileService;
import com.fuljack.community.profile.vo.ProfileVO;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

/**
 * 个人信息 Service 实现。
 * 关键点：JSON 字符串字段（focus / stacks）反序列化为 List<String>。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final ProfileMapper profileMapper;

    @Override
    public ProfileVO getProfile() {
        Profile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<Profile>().last("LIMIT 1")
        );
        if (profile == null) {
            throw new BusinessException(404, "个人信息未初始化");
        }
        return toVO(profile);
    }

    @Override
    public ProfileVO updateAvatar(String avatar) {
        String normalized = normalizeAvatar(avatar);
        Profile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<Profile>().last("LIMIT 1")
        );
        if (profile == null) {
            throw new BusinessException(404, "个人信息未初始化");
        }
        Profile patch = new Profile();
        patch.setId(profile.getId());
        patch.setAvatar(normalized);
        patch.setUpdateTime(LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        profileMapper.updateById(patch);
        profile.setAvatar(normalized);
        return toVO(profile);
    }

    /**
     * 头像地址校验与归一化。
     * 只允许：空串（清空）/ {@code /uploads/} 开头的站内相对路径 / {@code http(s)://} 外链，
     * 明确拒绝 {@code javascript:}、{@code data:} 等可执行伪协议，避免存储型 XSS。
     */
    private String normalizeAvatar(String avatar) {
        if (avatar == null) {
            return "";
        }
        String v = avatar.trim();
        if (v.isEmpty()) {
            return "";
        }
        if (v.startsWith("/uploads/")) {
            return v;
        }
        String lower = v.toLowerCase();
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return v;
        }
        throw new BusinessException(400, "头像地址不合法：仅支持 /uploads/ 相对路径或 http(s) 外链");
    }

    private ProfileVO toVO(Profile p) {
        ProfileVO vo = new ProfileVO();
        BeanUtils.copyProperties(p, vo, "focus", "frontendStack", "backendStack", "aiStack");
        vo.setFocus(parseList(p.getFocus()));
        vo.setFrontendStack(parseList(p.getFrontendStack()));
        vo.setBackendStack(parseList(p.getBackendStack()));
        vo.setAiStack(parseList(p.getAiStack()));
        vo.setEducation(parseEducation(p.getEducation()));
        vo.setExperience(parseExperience(p.getExperience()));
        return vo;
    }

    private List<String> parseList(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            log.warn("parse JSON list failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ProfileVO.EducationVO> parseEducation(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        try {
            List<ProfileVO.EducationVO> list = JSONUtil.toList(json, ProfileVO.EducationVO.class);
            return list == null ? Collections.emptyList() : list;
        } catch (Exception e) {
            log.warn("parse education failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<ProfileVO.ExperienceVO> parseExperience(String json) {
        if (StrUtil.isBlank(json)) {
            return Collections.emptyList();
        }
        try {
            List<ProfileVO.ExperienceVO> list = JSONUtil.toList(json, ProfileVO.ExperienceVO.class);
            return list == null ? Collections.emptyList() : list;
        } catch (Exception e) {
            log.warn("parse experience failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
