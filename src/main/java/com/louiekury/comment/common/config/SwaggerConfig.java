package com.louiekury.comment.common.config;


import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Comment Service API",
                     description = "댓글과 대댓글은 로그인 없이 조회할 수 있습니다. 좋아요, 댓글 등록, 대댓글 등록은 로그인이 필요합니다."),
        security = @SecurityRequirement(name = "bearerAuth"))
public class SwaggerConfig {
    
}
