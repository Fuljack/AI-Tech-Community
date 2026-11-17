package com.fuljack.community.article.vo;

import java.util.List;
import lombok.Data;

/**
 * 文章详情 VO（对齐 API_DOCUMENT.md § 3.2）。
 * 在列表项基础上扩展：content / aiSummary / updateTime。
 */
@Data
public class ArticleDetailVO {
    private Long id;
    private String title;
    private String slug;
    private String summary;
    /** Markdown 正文 */
    private String content;
    private String cover;
    private String category;
    private List<String> tags;
    private Integer viewCount;
    private Integer readingTime;
    private String aiSummary;
    private String createTime;
    private String updateTime;
}
