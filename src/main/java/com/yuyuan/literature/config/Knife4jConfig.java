package com.yuyuan.literature.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("科研文献管理 API")
                        .description("科研文献管理应用接口文档")
                        .version("1.0.0")
                        .contact(new Contact().name("yuyuan")));
    }
}