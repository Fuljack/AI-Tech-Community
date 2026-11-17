package com.fuljack.community.article.dto;

import lombok.Data;

/**
 * 文章列表查询参数（GET /api/articles）。
 * 字段名与 API_DOCUMENT.md § 3.1 一致。
 */
@Data
public class ArticleQuery {
    /** 页码，默认 1 */
    private Long current = 1L;

    /** 每页大小，默认 10 */
    private Long size = 10L;

    /** 分类：Frontend / Backend / AI / MiniProgram */
    private String category;

    /** 标签筛选（精确匹配） */
    private String tag;

    /** 关键字（标题 / 摘要 / 标签） */
    private String keyword;

    /** 状态（管理端用） 0草稿 1已发布 2删除 */
    private Integer status;
}
