package com.fuljack.community.admin.vo;

import java.io.Serializable;
import lombok.Data;

/**
 * 上传目录中的单个文件（GET /api/admin/upload/list 列表项）。
 *
 * <p>{@code path} 即统一 URL 形态 {@code /uploads/yyyy/MM/{uuid}.{ext}}，
 * 前端可直接作为 {@code <img src>}，也可以原样写回 profile.avatar /
 * project.cover / project.gallery / article.cover。</p>
 */
@Data
public class UploadFileVO implements Serializable {

    /** 文件名（含扩展名，如 5f2c...9a.png） */
    private String name;

    /** 相对路径 + 访问 URL，如 /uploads/2026/11/5f2c...9a.png */
    private String path;

    /** 所在子目录（相对 UPLOAD_DIR），如 2026/11；根目录为空串 */
    private String dir;

    /** 文件大小（字节） */
    private Long size;

    /** 人类可读大小，如 128.4 KB */
    private String sizeText;

    /** 最后修改时间，格式 yyyy-MM-dd HH:mm:ss */
    private String lastModified;
}
