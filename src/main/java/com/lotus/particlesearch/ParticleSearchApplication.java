package com.lotus.particlesearch;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * OSS 文档搜索服务启动类
 *
 * @author lotus
 */
@SpringBootApplication
@MapperScan("com.lotus.particlesearch.modules.**.mapper")
public class ParticleSearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParticleSearchApplication.class, args);
    }
}
