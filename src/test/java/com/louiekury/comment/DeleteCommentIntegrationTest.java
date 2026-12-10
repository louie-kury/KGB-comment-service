package com.louiekury.comment;

import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DeleteCommentIntegrationTest {

    private static final String COMMENTS = "/api/posts/{uuid}/comments";
    private static final String COMMENT = "/api/comments/{uuid}";
    private static final String REPLIES = "/api/comments/{uuid}/replies";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID authorUuid = UUID.randomUUID();
    private final UUID replyAuthorUuid = UUID.randomUUID();
    @Autowired private MockMvc mockMvc;
    @Autowired private CreateCommentUseCase createCommentUseCase;
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactionTemplate;
    @Value("${INTERNAL_JWT_SECRET}") private String secret;

    @BeforeEach
    void insertPost() {
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) ->
                entityManager.createNativeQuery("insert into post (uuid) values (:uuid)")
                        .setParameter("uuid", postUuid.toString()).executeUpdate());
    }

    @Test
    void retainsDeletedAncestorsUntilTheLastReplyDisappears() throws Exception {
        UUID root = create(null, authorUuid);
        UUID child = create(root, replyAuthorUuid);
        UUID grandchild = create(child, authorUuid);
        UUID leaf = create(grandchild, replyAuthorUuid);
        UUID sibling = create(null, replyAuthorUuid);

        deleteSuccessfully(root, authorUuid);
        deleteSuccessfully(child, replyAuthorUuid);
        deleteSuccessfully(grandchild, authorUuid);
        mockMvc.perform(get(COMMENTS, postUuid).param("sort", "latest")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[1].commentUuid").value(root.toString()))
                .andExpect(jsonPath("$.data.content[1].deletedMessage").value("삭제된 댓글입니다"))
                .andExpect(jsonPath("$.data.content[1].replyCount").value(1));
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(child.toString()))
                .andExpect(jsonPath("$.data.content[0].deleted").value(true))
                .andExpect(jsonPath("$.data.content[0].deletedMessage").value("삭제된 댓글입니다"))
                .andExpect(jsonPath("$.data.content[0].content").value(nullValue()))
                .andExpect(jsonPath("$.data.content[0].authorUuid").value(nullValue()));
        mockMvc.perform(get(REPLIES, grandchild)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(leaf.toString()))
                .andExpect(jsonPath("$.data.content[0].content").value("원문"));

        deleteSuccessfully(leaf, replyAuthorUuid);
        for (String sort : new String[]{"latest", "popular"}) {
            mockMvc.perform(get(COMMENTS, postUuid).param("sort", sort)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.totalElements").value(1))
                    .andExpect(jsonPath("$.data.content.length()").value(1))
                    .andExpect(jsonPath("$.data.content[0].commentUuid").value(sibling.toString()))
                    .andExpect(jsonPath("$.data.content[0].deletedMessage").doesNotExist());
        }
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isNotFound());
    }

    @Test
    void onlyTheAuthorCanDeleteAndAnAlreadyDeletedCommentIsNotFound() throws Exception {
        UUID root = create(null, authorUuid);
        UUID child = create(root, replyAuthorUuid);
        mockMvc.perform(delete(COMMENT, child)).andExpect(status().isUnauthorized());
        mockMvc.perform(deleteAs(child, authorUuid)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(deleteAs(root, replyAuthorUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].content").value("원문"));

        deleteSuccessfully(child, replyAuthorUuid);
        mockMvc.perform(deleteAs(child, replyAuthorUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].replyCount").value(0));
        deleteSuccessfully(root, authorUuid);
        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty());
    }

    @Test
    void missingTargetAndDeletedPostReturnNotFound() throws Exception {
        UUID root = create(null, authorUuid);
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) ->
                entityManager.createNativeQuery("update post set deleted_at = current_timestamp where uuid = :uuid")
                        .setParameter("uuid", postUuid.toString()).executeUpdate());
        mockMvc.perform(deleteAs(root, authorUuid)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(deleteAs(UUID.randomUUID(), authorUuid)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private UUID create(UUID parentCommentUuid, UUID accountUuid) {
        CreateCommentRequestDto createCommentRequestDto =
                new CreateCommentRequestDto(postUuid, parentCommentUuid, accountUuid, "원문");
        return createCommentUseCase.createComment(createCommentRequestDto).getCommentUuid();
    }

    private void deleteSuccessfully(UUID commentUuid, UUID accountUuid) throws Exception {
        mockMvc.perform(deleteAs(commentUuid, accountUuid)).andExpect(status().isNoContent())
                .andExpect(content().bytes(new byte[0]));
    }

    private MockHttpServletRequestBuilder deleteAs(UUID commentUuid, UUID accountUuid) {
        String token = Jwts.builder().issuer("gateway").audience().add("comment-service").and()
                .subject(accountUuid.toString()).claim("accountId", accountUuid.toString())
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
        return delete(COMMENT, commentUuid).header("X-Account-Id", accountUuid.toString())
                .header("X-Internal-Token", token);
    }
}
