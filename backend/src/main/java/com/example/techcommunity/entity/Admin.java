package com.example.techcommunity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 管理端账号实体（对齐 admin 表）。
 * 密码以 BCrypt 哈希存储，登录时用 BCrypt.checkpw 校验。
 */
@Data
@TableName("admin")
public class Admin implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 哈希 */
    private String password;

    private String nickname;

    private String lastLoginTime;

    private String lastLoginIp;

    /** 状态 0禁用 1正常 */
    private Integer status;

    private String createTime;
    private String updateTime;
}
