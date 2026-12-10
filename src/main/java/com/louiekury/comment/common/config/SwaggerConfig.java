package com.louiekury.comment.common.config;

import com.louiekury.comment.adapter.in.web.controller.CommentController;
import com.louiekury.comment.adapter.in.web.controller.CommentLikeController;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerMethod;

@Configuration
public class SwaggerConfig {

    @Bean
    OpenAPI commentApi() {
        SecurityScheme bearer = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT");
        return new OpenAPI()
                .info(new Info().title("Comment Service API")
                        .description("댓글과 답글은 공개이며, 로그인한 작성자만 자신의 댓글과 답글을 수정하거나 삭제할 수 있습니다."))
                .components(new Components().addSecuritySchemes("bearerAuth", bearer))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    OperationCustomizer commentOperations() {
        return (Operation operation, HandlerMethod handlerMethod) -> {
            if (handlerMethod.getBeanType().equals(CommentController.class)
                    || handlerMethod.getBeanType().equals(CommentLikeController.class)) {
                operation.setTags(List.of("댓글"));
                String method = handlerMethod.getMethod().getName();
                if (method.equals("getTopLevelComments") || method.equals("getReplies")) {
                    operation.setSecurity(List.of());
                }
            }
            return operation;
        };
    }
}
