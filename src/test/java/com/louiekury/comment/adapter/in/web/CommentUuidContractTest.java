package com.louiekury.comment.adapter.in.web;

import com.louiekury.comment.adapter.in.web.controller.CommentController;
import com.louiekury.comment.adapter.in.web.mapper.CommentVoMapper;
import com.louiekury.comment.adapter.in.web.security.GatewayCommentAuthor;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentResponseVo;
import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.command.DeleteCommentUseCase;
import com.louiekury.comment.application.port.in.command.UpdateCommentUseCase;
import com.louiekury.comment.application.port.in.query.GetCommentsUseCase;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CommentController.class)
@Import(CommentVoMapper.class)
class CommentUuidContractTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private CreateCommentUseCase createCommentUseCase;
    @MockitoBean private DeleteCommentUseCase deleteCommentUseCase;
    @MockitoBean private UpdateCommentUseCase updateCommentUseCase;
    @MockitoBean private GetCommentsUseCase getCommentsUseCase;
    @MockitoBean private GatewayCommentAuthor gatewayCommentAuthor;

    @Test
    void rejectsNumericPostAndParentReferences() throws Exception {
        mvc.perform(get("/api/posts/123/comments").param("page", "0").param("size", "20"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/posts/{postUuid}/comments", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentCommentUuid\":123,\"content\":\"reply\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void serializesOnlyUuidsForCommentReferences() {
        UUID commentUuid = UUID.randomUUID();
        CreateCommentResponseVo createCommentResponseVo =
                new CreateCommentResponseVo(commentUuid, UUID.randomUUID(), null, UUID.randomUUID(), 1, "reply");
        JsonNode data = json.readTree(json.writeValueAsBytes(createCommentResponseVo));
        assertThat(data.propertyNames()).containsExactlyInAnyOrder(
                "commentUuid", "postUuid", "parentCommentUuid", "authorUuid", "depth", "content");
        assertThat(data.get("commentUuid").asString()).isEqualTo(commentUuid.toString());
    }
}
