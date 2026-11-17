package com.fuljack.community.profile.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 个人信息实体（对齐 profile 表）。
 * 数据库中 stack / focus 以 TEXT 存 JSON 字符串，业务层在 VO 中反序列化。
 */
@Data
@TableName("profile")
public class Profile implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;
    private String title;
    private String avatar;
    private String intro;
    private String about;
    private String location;
    private String email;
    private String github;

    /** 关注方向（JSON 数组字符串） */
    private String focus;

    /** 前端技能栈（JSON 数组字符串） */
    private String frontendStack;

    /** 后端技能栈（JSON 数组字符串） */
    private String backendStack;

    /** AI 技能栈（JSON 数组字符串） */
    private String aiStack;

    /** 教育背景（JSON 数组字符串） */
    private String education;

    /** 工作经历（JSON 数组字符串） */
    private String experience;

    private String updateTime;
}
