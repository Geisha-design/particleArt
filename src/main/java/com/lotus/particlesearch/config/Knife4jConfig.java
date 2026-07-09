package com.lotus.particlesearch.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI3 文档配置
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("OSS 文档搜索服务 API")
                        .description("公益文档搜索与资料查找后端接口文档，内容接口公开访问")
                        .version("1.0.0")
                        .contact(new Contact().name("lotus").email("dev@lotus.com")));
    }
}
