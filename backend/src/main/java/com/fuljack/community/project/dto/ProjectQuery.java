package com.fuljack.community.project.dto;

import lombok.Data;

/**
 * 项目列表查询参数（GET /api/projects）。
 * 字段名与 API_DOCUMENT.md § 2.1 一致。
 */
@Data
public class ProjectQuery {
    /** 页码，默认 1 */
    private Long current = 1L;

    /** 每页大小，默认 12 */
    private Long size = 12L;

    /** 分类：Web / AI / MiniProgram / Tool */
    private String category;

    /** 1 = 只看首页推荐 */
    private Integer highlight;

    /** 关键字搜索（标题 / 副标题 / 描述） */
    private String keyword;
}
