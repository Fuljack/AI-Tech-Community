package com.example.techcommunity.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * RAG 引用来源（对应 PROJECT_DESIGN.md § 6.6 的 references 帧）。
 *
 * <p>前端按 {@code type} 决定跳转目标：{@code project} → {@code /projects/:id}、
 * {@code article} → {@code /blog/:slug}、{@code profile} → {@code /about}。
 * 为减少前端分支判断，这里额外给出拼好的站内 {@code url}（纯站内相对路径，不含外链）。</p>
 */
@Data
public class RagReferenceVO implements Serializable {

    /** 来源类型：profile / project / article */
    private String type;

    /** 记录主键（profile 为其行 id） */
    private Long id;

    /** 标题（渲染前需前端做 HTML 转义） */
    private String title;

    /** 文章的 URL 别名（仅 article 有值，其余为 null） */
    private String slug;

    /** 站内相对链接 */
    private String url;

    /** 关键词命中总分（仅用于排查 / 排序，前端可忽略） */
    private int score;
}
