package com.fuljack.community.project.vo;

import java.util.List;
import lombok.Data;

/**
 * 项目详情 VO（对齐 API_DOCUMENT.md § 2.2）。
 * 在列表项基础上扩展：description / gallery / links / updateTime。
 */
@Data
public class ProjectDetailVO {
    private Long id;
    private String title;
    private String subtitle;
    private String description;
    private String cover;
    private String category;
    private ProjectListVO.SkillStackVO techStack;
    private List<String> gallery;
    private LinksVO links;
    private Integer highlight;
    private String createTime;
    private String updateTime;

    @Data
    public static class LinksVO {
        private String github;
        private String demo;
        private String blog;
    }
}
