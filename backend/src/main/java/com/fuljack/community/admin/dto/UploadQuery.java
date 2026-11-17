package com.fuljack.community.admin.dto;

import lombok.Data;

/**
 * 上传文件列表查询参数（GET /api/admin/upload/list）。
 *
 * <p>列表数据直接来自磁盘扫描，不落库，因此除分页外还支持子目录与文件名过滤，
 * 便于把「用户手工拷进 uploads 目录」的文件也一并纳管。</p>
 */
@Data
public class UploadQuery {

    /** 页码，从 1 开始，默认 1 */
    private Long current = 1L;

    /** 每页条数，默认 20，上限 200 */
    private Long size = 20L;

    /**
     * 子目录（相对 UPLOAD_DIR 的路径，如 {@code 2026/11}）。
     * 留空表示列 UPLOAD_DIR 根目录。
     */
    private String dir;

    /**
     * 是否递归扫描子目录。
     * 默认 true：图片按 yyyy/MM 分目录存放，若不递归，列根目录永远为空；
     * 想只看某一层就传 dir=2026/11&recursive=false。
     */
    private Boolean recursive = Boolean.TRUE;

    /** 文件名关键词过滤（不区分大小写），留空表示不过滤 */
    private String keyword;
}
