package com.fuljack.community.message.dto;

import lombok.Data;

/**
 * 留言列表查询参数（GET /api/messages 与 /api/admin/messages 共用）。
 */
@Data
public class MessageQuery {

    /** 页码，默认 1 */
    private Long current = 1L;

    /** 每页大小，默认 20 */
    private Long size = 20L;

    /** 留言对象类型：home / article */
    private String targetType;

    /** 留言对象 ID（文章 ID） */
    private Long targetId;

    /** 状态（管理端用） 0隐藏 1显示 */
    private Integer status;

    /** 关键字（昵称 / 内容，管理端用） */
    private String keyword;
}
