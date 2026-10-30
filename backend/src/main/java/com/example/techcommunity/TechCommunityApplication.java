package com.example.techcommunity;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Spring Boot 启动类
 *
 * @author Trae
 */
@SpringBootApplication
@MapperScan("com.example.techcommunity.mapper")
public class TechCommunityApplication {

    public static void main(String[] args) {
        SpringApplication.run(TechCommunityApplication.class, args);
    }
}