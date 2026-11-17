package com.fuljack.community.message.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 留言提交 DTO（POST /api/messages）。
 * 校验失败由 GlobalExceptionHandler 转成 400 + 中文字段提示。
 */
@Data
public class MessageSaveDTO {

    /** 访客昵称 */
    @NotBlank(message = "昵称不能为空")
    @Size(max = 30, message = "昵称最长 30 个字符")
    private String nickname;

    /** 邮箱（可选，不对外公开） */
    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱最长 100 个字符")
    private String email;

    /** 留言内容 */
    @NotBlank(message = "留言内容不能为空")
    @Size(max = 500, message = "留言最长 500 个字符")
    private String content;

    /** 留言对象类型：home / article */
    @NotBlank(message = "留言对象不能为空")
    @Pattern(regexp = "home|article", message = "留言对象只能是 home 或 article")
    private String targetType;

    /** 留言对象 ID（targetType=article 时必填） */
    private Long targetId;
}
