package com.fuljack.community.profile.vo;

import java.util.List;
import lombok.Data;

/**
 * 个人信息视图对象（与 API_DOCUMENT.md § 1.1 对齐）。
 * JSON 数组字段已在 Service 层反序列化。
 */
@Data
public class ProfileVO {

    private String name;
    private String title;
    private String avatar;
    private String intro;
    private String about;
    private String location;
    private String email;
    private String github;

    /** 关注方向 */
    private List<String> focus;

    /** 前端技能栈 */
    private List<String> frontendStack;

    /** 后端技能栈 */
    private List<String> backendStack;

    /** AI 技能栈 */
    private List<String> aiStack;

    /** 教育背景 */
    private List<EducationVO> education;

    /** 工作经历 */
    private List<ExperienceVO> experience;

    /** 教育背景条目 */
    @Data
    public static class EducationVO {
        /** 学校 */
        private String school;
        /** 专业 / 学历 */
        private String degree;
        /** 时间区间 */
        private String period;
        /** 补充说明 */
        private String desc;
    }

    /** 工作经历条目 */
    @Data
    public static class ExperienceVO {
        /** 公司 / 组织 */
        private String company;
        /** 职位 */
        private String role;
        /** 时间区间 */
        private String period;
        /** 工作内容 */
        private String desc;
    }
}
