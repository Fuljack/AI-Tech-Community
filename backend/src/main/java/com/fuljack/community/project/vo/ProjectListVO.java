package com.fuljack.community.project.vo;

import java.util.List;
import lombok.Data;

/**
 * 项目列表项 VO（对齐 API_DOCUMENT.md § 2.1）。
 */
@Data
public class ProjectListVO {
    private Long id;
    private String title;
    private String subtitle;
    private String cover;
    private String category;
    /** 三段式技术栈：frontend / backend / ai */
    private SkillStackVO techStack;
    private Integer highlight;
    private Integer status;
    private Integer sort;
    private String createTime;
    private String updateTime;

    @Data
    public static class SkillStackVO {
        private List<String> frontend;
        private List<String> backend;
        private List<String> ai;
    }
}
