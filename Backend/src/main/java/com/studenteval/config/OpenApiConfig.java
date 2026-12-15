package com.studenteval.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI studentEvalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Student Eval System API")
                        .description("高校学生综合测评管理系统（本研一体化）REST API 文档")
                        .version("v2.0.0"));
    }
}
