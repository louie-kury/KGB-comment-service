package com.louiekury.comment.common.config;


import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Comment Service API",
                description = "댓글과 대댓글은 로그인 없이 조회할 수 있습니다. 좋아요, 댓글 등록, 대댓글 등록은 로그인이 필요합니다."
        ),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        // OpenAPI 문서에서 이 인증 방식을 식별하는 이름. 위 @SecurityRequirement가 같은 이름으로 참조한다.
        name = "bearerAuth",
        // HTTP 표준 인증 방식을 사용한다. 구체적인 인증 방식은 아래 scheme에서 지정한다.
        type = SecuritySchemeType.HTTP,
        // Swagger UI가 입력받은 토큰을 Authorization 헤더에 "Bearer <토큰>" 형태로 보낸다.
        scheme = "bearer",
        // 토큰 형식이 JWT임을 문서에 표시한다. 실제 서명과 만료 시각은 Gateway에서 검증한다.
        bearerFormat = "JWT"
)
public class SwaggerConfig {

}
