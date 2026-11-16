package com.example.techcommunity.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.BindException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常拦截器：将异常统一转换为 Result
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 业务异常 */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException e) {
        log.warn("BusinessException code={} message={}", e.getCode(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /** @Valid 校验失败（@RequestBody） */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .orElse("参数校验失败");
        return Result.fail(400, msg);
    }

    /** @Valid 校验失败（表单） */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBind(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .orElse("参数绑定失败");
        return Result.fail(400, msg);
    }

    /** @Validated 单参数校验失败 */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraint(ConstraintViolationException e) {
        return Result.fail(400, e.getMessage());
    }

    /** 路径不存在（未匹配任何 Controller / 静态资源）：404，不打 error 堆栈，避免扫描器探测污染日志 */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResource(NoResourceFoundException e, HttpServletRequest request) {
        String path = e.getResourcePath() == null ? "" : e.getResourcePath();
        log.warn("No resource found: {} {}", e.getHttpMethod(), path);
        // 静态图片走的是同一套 404 通道，单独给一句人话，避免 dev 下看到"接口不存在"误以为是路由写错。
        // 注意：resourcePath 已去掉 /uploads 前缀，只能靠原始请求 URI 判断来源。
        String uri = request == null ? "" : request.getRequestURI();
        if (uri != null && uri.startsWith("/uploads/")) {
            return Result.fail(404, "图片不存在：" + uri);
        }
        return Result.fail(404, "接口不存在: /" + path);
    }

    /** 请求方法不支持：405 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        log.warn("Method not supported: {}", e.getMessage());
        return Result.fail(405, "请求方法不支持: " + e.getMethod());
    }

    /** 路径/查询参数类型不匹配：400 */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("Argument type mismatch: name={} value={}", e.getName(), e.getValue());
        return Result.fail(400, "参数类型错误: " + e.getName());
    }

    /**
     * 上传体积超限：Spring 在进入 Controller 之前就抛了 MultipartException，
     * 业务层的 5MB 校验根本没机会执行。这里转成 400 友好提示，避免暴露 500。
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("Upload size exceeded: {}", e.getMessage());
        return Result.fail(400, "图片大小超过限制（单文件最大 5MB）");
    }

    /** Content-Type 不被支持（如调用上传接口却没带 multipart 体）：400，不要暴露 500 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public Result<Void> handleMediaTypeNotSupported(HttpMediaTypeNotSupportedException e) {
        log.warn("Media type not supported: {}", e.getContentType());
        return Result.fail(400, "不支持的 Content-Type：" + e.getContentType() + "，上传请使用 multipart/form-data");
    }

    /** multipart 报文本身有问题（缺 boundary、缺 file 字段等）：400 */
    @ExceptionHandler(MultipartException.class)
    public Result<Void> handleMultipart(MultipartException e) {
        log.warn("Multipart error: {}", e.getMessage());
        return Result.fail(400, "上传报文格式不正确：" + e.getMessage());
    }

    /** 兜底异常 */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("Unhandled exception", e);
        return Result.fail(500, "服务器内部错误: " + e.getMessage());
    }
}