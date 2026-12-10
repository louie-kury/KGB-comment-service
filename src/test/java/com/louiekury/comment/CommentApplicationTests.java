package com.louiekury.comment;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommentApplicationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void documentsContentOnlyAsTheDefaultAndParentUuidOnlyForReplies() throws Exception {
        byte[] result = mockMvc.perform(get("/api/docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        JsonNode document = objectMapper.readTree(result);
        JsonNode mediaType = document.at("/paths/~1api~1posts~1{postUuid}~1comments/post/requestBody/content/application~1json");
        JsonNode examples = mediaType.get("examples");
        assertThat(examples.propertyNames()).containsExactly("comment", "reply");
        assertThat(examples.at("/comment/value").propertyNames()).containsExactly("content");
        assertThat(examples.at("/reply/value").propertyNames()).containsExactlyInAnyOrder("content", "parentCommentUuid");
        UUID.fromString(examples.at("/reply/value/parentCommentUuid").asString());

        JsonNode variants = mediaType.at("/schema/oneOf");
        assertThat(variants.get(0).get("$ref").asString()).isEqualTo("#/components/schemas/CreateCommentRequestVo");
        assertThat(variants.get(1).get("$ref").asString()).isEqualTo("#/components/schemas/CreateReplyRequestVo");
        assertThat(document.at("/components/schemas/CreateCommentRequestVo/properties").propertyNames()).containsExactly("content");
        assertThat(document.at("/components/schemas/CreateReplyRequestVo/properties/parentCommentUuid/format").asString())
                .isEqualTo("uuid");
    }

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
