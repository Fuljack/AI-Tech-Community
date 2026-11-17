package com.fuljack.community.admin.vo;

import java.io.Serializable;
import lombok.Data;

/**
 * 上传成功返回体（POST /api/admin/upload/image）。
 *
 * <p>数据库只存 {@code path} 这个相对路径（{@code /uploads/yyyy/MM/{uuid}.{ext}}），
 * 不存绝对路径、不存带域名的完整 URL，换域名/换端口部署时历史数据不需要迁移。</p>
 */
@Data
public class UploadResultVO implements Serializable {

    /** 访问 URL（与 path 值相同，保留独立字段是为了前端语义清晰） */
    private String url;

    /** 相对路径，落库用，如 /uploads/2026/11/5f2c...9a.png */
    private String path;

    /** 落盘文件名（uuid + 扩展名） */
    private String name;

    /** 原始文件名（仅回显，不参与落盘，避免中文/特殊字符与路径穿越） */
    private String originalName;

    /** 文件大小（字节） */
    private Long size;

    /** 人类可读大小，如 128.4 KB */
    private String sizeText;

    /** 检测到的真实图片类型（由魔数判定）：jpeg / png / gif / webp */
    private String detectedType;
}
