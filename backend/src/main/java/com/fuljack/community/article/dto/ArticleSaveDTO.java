package com.fuljack.community.article.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.Data;

/**
 * 文章保存 DTO（管理端新建 / 编辑通用）。
 * 对齐 API_DOCUMENT.md § 3.3 / 3.4
 *
 * tags 在 Service 层序列化为逗号分隔字符串落库。
 */
@Data
public class ArticleSaveDTO {

    @NotBlank(message = "标题不能为空")
    private String title;

    @NotBlank(message = "slug 不能为空")
    private String slug;

    private String summary;

    /** Markdown 正文 */
    @NotBlank(message = "正文不能为空")
    private String content;

    private String cover;

    /** Frontend / Backend / AI / MiniProgram */
    @NotBlank(message = "分类不能为空")
    private String category;

    private List<String> tags;

    private Integer readingTime;

    /** 0草稿 1已发布 2删除 */
    private Integer status;

    private String aiSummary;

    /** 是否置顶 0否 1是 */
    private Integer top;

    /** 排序权重 */
    private Integer sort;
}
