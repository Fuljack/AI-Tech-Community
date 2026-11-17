package com.fuljack.community.infra.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 后端侧的 /uploads/** 静态资源映射。
 *
 * <p>生产环境图片由 Nginx {@code location /uploads/} 直出（alias 到 /usr/share/nginx/uploads/），
 * 后端本不需要胜任静态托管。这里额外映射一份的目的只有一个：
 * <b>本地 {@code npm run dev} 时 Vite 把 /uploads 代理到后端 8080</b>，
 * 若后端不认这个前缀，开发环境上传后的图片必然破图。</p>
 *
 * <p>只读映射，不提供上传写入口；路径穿越在 UploadService 里已统一拦截。</p>
 */
@Slf4j
@Configuration
public class UploadStaticConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:/app/uploads}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        // toUri() 会给出 file:///... 形式（Windows 下为 file:///D:/...），末尾确保带 /
        String location = root.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location);
        log.info("本地开发静态映射 /uploads/** -> {}", location);
    }
}
