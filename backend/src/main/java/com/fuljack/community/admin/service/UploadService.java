package com.fuljack.community.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.admin.dto.UploadQuery;
import com.fuljack.community.admin.vo.UploadFileVO;
import com.fuljack.community.admin.vo.UploadResultVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片本地磁盘存储服务。
 *
 * <p>存储位置由 {@code UPLOAD_DIR} 决定（容器内为 /app/uploads，bind mount 到宿主机
 * 项目根的 ./uploads），对外统一 URL 形态 {@code /uploads/yyyy/MM/{uuid}.{ext}}，
 * 数据库只存该相对路径。全流程不依赖任何云 OSS。</p>
 */
public interface UploadService {

    /** 上传单张图片，返回可访问的相对路径 */
    UploadResultVO uploadImage(MultipartFile file);

    /** 列出 uploads 目录下的图片文件（含用户手工拷入的文件），支持子目录与分页 */
    IPage<UploadFileVO> list(UploadQuery query);

    /** 删除单个图片文件；被业务字段引用时拒绝删除 */
    void deleteFile(String path);
}
