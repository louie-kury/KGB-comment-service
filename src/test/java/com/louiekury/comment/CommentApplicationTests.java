package com.louiekury.comment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommentApplicationTests {

    @Autowired private MockMvc mockMvc;

    @Test
    void documentsPublicReadsAndAuthenticatedCommentChanges() throws Exception {
        String comments = "$.paths['/api/posts/{postUuid}/comments']";
        String replies = "$.paths['/api/comments/{commentUuid}/replies']";
        String update = "$.components.schemas.UpdateCommentRequestVo";
        mockMvc.perform(get("/api/docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath(comments + ".get.security").isEmpty())
                .andExpect(jsonPath(replies + ".get.security").isEmpty())
                .andExpect(jsonPath(comments + ".get.parameters[*].name",
                        containsInAnyOrder("postUuid", "page", "size", "sort")))
                .andExpect(jsonPath(update + ".required", containsInAnyOrder("content")))
                .andExpect(jsonPath(update + ".properties.content.type").value("string"))
                .andExpect(jsonPath(update + ".properties.content.minLength").value(1))
                .andExpect(jsonPath(update + ".properties.content.maxLength").value(2000));
    }
}
