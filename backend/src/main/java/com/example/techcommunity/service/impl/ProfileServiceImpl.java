package com.example.techcommunity.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.techcommunity.common.BusinessException;
import com.example.techcommunity.entity.Profile;
import com.example.techcommunity.mapper.ProfileMapper;
import com.example.techcommunity.service.ProfileService;
import com.example.techcommunity.vo.ProfileVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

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