package com.jjj.jjj.global.swagger;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
// Swagger UI에 표시할 OpenAPI 문서 정보를 설정하는 클래스
public class SwaggerConfig {
    @Bean
    // Swagger 문서에 표시할 제목, 버전 및 설명을 설정
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("API 문서 제목")
                .version("v1.0.0")
                .description("프로젝트 API 명세서입니다.")
            );
    }
}
