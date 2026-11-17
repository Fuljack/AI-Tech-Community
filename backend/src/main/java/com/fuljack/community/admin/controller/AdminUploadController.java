package com.fuljack.community.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.admin.dto.UploadQuery;
import com.fuljack.community.admin.service.UploadService;
import com.fuljack.community.admin.vo.UploadFileVO;
import com.fuljack.community.admin.vo.UploadResultVO;
import com.fuljack.community.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片本地上传 Admin Controller（API_DOCUMENT.md §7 Upload 模块）。
 * 受 AuthInterceptor 保护（/api/admin/**，需 Header: Authorization: Bearer &lt;token&gt;）。
 *
 * <p>页面访问走 Nginx {@code location /uploads/} 静态直出，本控制器只负责
 * 上传 / 列表 / 删除三件事，不参与图片读取。</p>
 */
@Tag(name = "Admin · Upload", description = "管理端 · 图片本地上传 / 列表 / 删除")
@RestController
@RequestMapping("/api/admin/upload")
@RequiredArgsConstructor
public class AdminUploadController {

    private final UploadService uploadService;

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "上传单张图片",
            description = "jpg/jpeg/png/webp/gif，单文件 ≤5MB，魔数校验；返回 /uploads/yyyy/MM/{uuid}.{ext}")
    public Result<UploadResultVO> uploadImage(@RequestParam("file") MultipartFile file) {
        return Result.ok("上传成功", uploadService.uploadImage(file));
    }

    @GetMapping("/list")
    @Operation(summary = "图片列表",
            description = "扫描 UPLOAD_DIR 下已有图片（含手工拷入的文件），支持子目录、递归、关键词与分页")
    public Result<IPage<UploadFileVO>> list(UploadQuery query) {
        return Result.ok(uploadService.list(query));
    }

    @DeleteMapping("/file")
    @Operation(summary = "删除图片",
            description = "path 传相对路径（/uploads/yyyy/MM/x.png 或 yyyy/MM/x.png）；仍被 avatar/cover/gallery 引用时拒绝删除")
    public Result<Void> deleteFile(@RequestParam("path") String path) {
        uploadService.deleteFile(path);
        return Result.ok("已删除", null);
    }
}
