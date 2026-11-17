package com.fuljack.community.project.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import lombok.Data;

/**
 * 项目实体（对齐 project 表）。
 * tech_stack / gallery / links 均为 JSON 字符串，在 Service 层反序列化。
 */
@Data
@TableName("project")
public class Project implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String subtitle;
    private String description;
    private String cover;
    private String category;

    /** 技术栈 JSON 对象：{"frontend":[...],"backend":[...],"ai":[...]} */
    private String techStack;

    /** 截图 JSON 数组 */
    private String gallery;

    /** 外部链接 JSON 对象 */
    private String links;

    /** 首页推荐 0否 1是 */
    private Integer highlight;

    private Integer sort;

    /** 状态 0隐藏 1显示 */
    private Integer status;

    private String createTime;
    private String updateTime;
}
