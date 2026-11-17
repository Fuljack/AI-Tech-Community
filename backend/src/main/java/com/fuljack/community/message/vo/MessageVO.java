package com.fuljack.community.message.vo;

import lombok.Data;

/**
 * 留言 VO。
 * 前台列表不返回 email / ip（反垃圾信息不对外暴露），管理端列表才带 ip。
 */
@Data
public class MessageVO {

    private Long id;

    private String nickname;

    /** 邮箱（仅管理端返回） */
    private String email;

    private String content;

    private String targetType;

    private Long targetId;

    /** 访客 IP（仅管理端返回） */
    private String ip;

    private Integer status;

    private String createTime;
}
