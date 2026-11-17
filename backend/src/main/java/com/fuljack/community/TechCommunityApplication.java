package com.fuljack.community;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 启动类
 *
 * <p>P1-⑤ 包结构按业务域垂直切分后，Mapper 接口随域分散在各域 mapper 包内。
 * 这里显式逐域列举，不使用父包 com.fuljack.community 或宽前缀扫描：
 * 父包扫描会把各域的 Service 接口（同样是无注解的 interface）一并当作 Mapper 注册，
 * 启动期即报「No mapper type found」或产生不可预期的代理 Bean。</p>
 *
 * @author Trae
 */
@SpringBootApplication
@MapperScan({
        "com.fuljack.community.profile.mapper",
        "com.fuljack.community.project.mapper",
        "com.fuljack.community.article.mapper",
        "com.fuljack.community.message.mapper",
        "com.fuljack.community.auth.mapper",
        "com.fuljack.community.ai.mapper"
})
public class TechCommunityApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechCommunityApplication.class, args);
    }
}
