package com.fuljack.community.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 留言实体（对齐 message 表）。
 * 访客无需登录，仅留昵称 + 内容；email 与 ip 不对外公开。
 */
@Data
@TableName("message")
public class Message implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 访客昵称 */
    private String nickname;

    /** 邮箱（可选，不公开） */
    private String email;

    /** 留言内容 */
    private String content;

    /** 留言对象类型：home / article */
    private String targetType;

    /** 留言对象 ID（文章 ID，home 时为 null） */
    private Long targetId;

    /** 访客 IP（用于反垃圾，不公开） */
    private String ip;

    /** 状态 0隐藏 1显示 */
    private Integer status;

    private String createTime;
}
