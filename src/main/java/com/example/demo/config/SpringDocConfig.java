package com.example.demo.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringDocConfig {

    @Bean
    public OpenAPI restfulOpenAPI() {
        final String securitySchemeName = "satoken";

        return new OpenAPI()
                .info(new Info()
                        .title("后台 Swagger API 文档")
                        .description("API 文档，用于指定前后端访问 API 规范，方便测试者对接口进行可视化测试！")
                        .version("v2026")
                        .license(new License().name("").url("")))
                // 让 Swagger UI 出现 Authorize 按钮，测试时手动填入 satoken
                .components(new Components().addSecuritySchemes(securitySchemeName,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("satoken")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName));
    }
}
