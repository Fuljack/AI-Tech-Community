package com.fuljack.community.article.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 文章实体（对齐 article 表）。
 * tags 字段为逗号分隔字符串（DB 内是 TEXT），列表接口在 Service 层反序列化为 List<String>。
 */
@Data
@TableName("article")
public class Article implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    /** URL 别名，唯一 */
    private String slug;

    private String summary;

    /** Markdown 正文 */
    private String content;

    private String cover;

    /** 分类：Frontend / Backend / AI / MiniProgram */
    private String category;

    /** 标签，逗号分隔 */
    private String tags;

    private Integer viewCount;
    private Integer readingTime;

    /** 状态 0草稿 1已发布 2删除 */
    private Integer status;

    private String aiSummary;

    /** 是否置顶 */
    private Integer top;

    private Integer sort;

    private String createTime;
    private String updateTime;
}
