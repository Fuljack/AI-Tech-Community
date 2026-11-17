package com.fuljack.community.article.vo;

import java.util.List;
import lombok.Data;

/**
 * 文章列表项 VO（对齐 API_DOCUMENT.md § 3.1）。
 * tags 字段由逗号分隔字符串在 Service 层反序列化为 List<String>。
 */
@Data
public class ArticleListVO {
    private Long id;
    private String title;
    private String slug;
    private String summary;
    private String cover;
    private String category;
    private List<String> tags;
    private Integer viewCount;
    private Integer readingTime;
    private Integer status;
    private Integer top;
    private Integer sort;
    private String createTime;
    private String updateTime;
}
