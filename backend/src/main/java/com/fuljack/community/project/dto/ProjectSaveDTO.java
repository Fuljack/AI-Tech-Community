package com.fuljack.community.project.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.Data;

/**
 * 项目保存 DTO（管理端新建 / 编辑通用）。
 * 对齐 API_DOCUMENT.md § 2.3 / 2.4
 *
 * techStack / gallery / links 在 Service 层序列化为 JSON 字符串落库。
 */
@Data
public class ProjectSaveDTO {

    @NotBlank(message = "标题不能为空")
    private String title;

    private String subtitle;

    /** Markdown 详细介绍 */
    @NotBlank(message = "项目介绍不能为空")
    private String description;

    private String cover;

    /** Web / AI / MiniProgram / Tool */
    @NotBlank(message = "分类不能为空")
    private String category;

    /** 三段式技术栈 */
    private SkillStackDTO techStack;

    /** 截图 URL 列表 */
    private List<String> gallery;

    /** 外部链接 */
    private LinksDTO links;

    /** 0否 1是 */
    private Integer highlight;

    /** 排序权重 */
    private Integer sort;

    /** 0隐藏 1显示 */
    private Integer status;

    @Data
    public static class SkillStackDTO {
        private List<String> frontend;
        private List<String> backend;
        private List<String> ai;
    }

    @Data
    public static class LinksDTO {
        private String github;
        private String demo;
        private String blog;
    }
}
