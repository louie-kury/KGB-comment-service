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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UpdateCommentIntegrationTest {

    private static final String PATH = "/api/comments/{commentUuid}";
    private static final String UPDATE = "{\"content\":\"수정한 본문\"}";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID authorUuid = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;
    @Autowired private CreateCommentUseCase createCommentUseCase;
    @Autowired private PlatformTransactionManager transactionManager;
    @Value("${INTERNAL_JWT_SECRET}") private String secret;

    @BeforeEach
    void insertPost() {
        new TransactionTemplate(transactionManager).executeWithoutResult((TransactionStatus status) ->
                entityManager.createNativeQuery("insert into post (uuid) values (:uuid)")
                        .setParameter("uuid", postUuid.toString()).executeUpdate());
    }

    @Test
    void ownerEditsRootAndReplyThroughTheSameEndpoint() throws Exception {
        UUID rootUuid = create(null);
        mockMvc.perform(edit(rootUuid, authorUuid, UPDATE)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("수정한 본문")).andExpect(jsonPath("$.data.depth").value(1))
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());
        UUID replyUuid = create(rootUuid);
        new TransactionTemplate(transactionManager).executeWithoutResult((TransactionStatus status) -> {
            entityManager.createNativeQuery("update post_comment set like_count = 1 where uuid = :uuid")
                    .setParameter("uuid", replyUuid.toString()).executeUpdate();
            entityManager.createNativeQuery("insert into comment_like (comment_uuid, actor_uuid) values (:uuid, :author)")
                    .setParameter("uuid", replyUuid.toString()).setParameter("author", authorUuid.toString()).executeUpdate();
        });
        byte[] response = mockMvc.perform(edit(replyUuid, authorUuid, UPDATE)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.commentUuid").value(replyUuid.toString()))
                .andExpect(jsonPath("$.data.postUuid").value(postUuid.toString()))
                .andExpect(jsonPath("$.data.parentCommentUuid").value(rootUuid.toString()))
                .andExpect(jsonPath("$.data.authorUuid").value(authorUuid.toString()))
                .andExpect(jsonPath("$.data.depth").value(2)).andExpect(jsonPath("$.data.likedByMe").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1)).andExpect(jsonPath("$.data.replyCount").value(0))
                .andReturn().getResponse().getContentAsByteArray();
        JsonNode data = objectMapper.readTree(response).get("data");
        mockMvc.perform(get("/api/comments/{uuid}/replies", rootUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].content").value("수정한 본문"))
                .andExpect(jsonPath("$.data.content[0].updatedAt").value(data.get("updatedAt").asString()));
    }

    @Test
    void requiresLoginOwnershipAndAnAccessibleTarget() throws Exception {
        UUID rootUuid = create(null);
        mockMvc.perform(patch(PATH, rootUuid).contentType(MediaType.APPLICATION_JSON).content(UPDATE))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(edit(rootUuid, UUID.randomUUID(), UPDATE))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mockMvc.perform(edit(UUID.randomUUID(), authorUuid, UPDATE)).andExpect(status().isNotFound());
        UUID replyUuid = create(rootUuid);
        softDeleteComment(rootUuid);
        mockMvc.perform(edit(rootUuid, authorUuid, UPDATE)).andExpect(status().isNotFound());
        new TransactionTemplate(transactionManager).executeWithoutResult((TransactionStatus status) ->
                entityManager.createNativeQuery("update post set deleted_at = current_timestamp where uuid = :uuid")
                        .setParameter("uuid", postUuid.toString()).executeUpdate());
        mockMvc.perform(edit(replyUuid, authorUuid, UPDATE)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidContentWithoutChangingTheStoredComment() throws Exception {
        UUID commentUuid = create(null);
        mockMvc.perform(edit(commentUuid, authorUuid, "{}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_UPDATE"));
        for (String invalidBody : new String[]{"{\"content\":null}", "{\"content\":123}", "{\"content\":\"\"}",
                "{\"content\":\"  \"}", "{\"content\":\"" + "가".repeat(2001) + "\"}"}) {
            mockMvc.perform(edit(commentUuid, authorUuid, invalidBody)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        mockMvc.perform(get("/api/posts/{uuid}/comments", postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].content").value("원문"))
                .andExpect(jsonPath("$.data.content[0].updatedAt").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void protectsParentsWhileAnyVisibleDescendantRemains() throws Exception {
        UUID rootUuid = create(null);
        UUID childUuid = create(rootUuid);
        UUID grandchildUuid = create(childUuid);
        mockMvc.perform(edit(childUuid, authorUuid, UPDATE)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMMENT_HAS_REPLIES"));
        softDeleteComment(childUuid);
        mockMvc.perform(edit(rootUuid, authorUuid, UPDATE)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMMENT_HAS_REPLIES"));
        softDeleteComment(grandchildUuid);
        mockMvc.perform(edit(rootUuid, authorUuid, UPDATE)).andExpect(status().isOk());
    }

    @Test
    void editWaitsForConcurrentReplyAndRechecksBeforeSaving() throws Exception {
        UUID rootUuid = create(null);
        ExecutorService executor = Executors.newSingleThreadExecutor();
        TransactionStatus transactionStatus = transactionManager.getTransaction(new DefaultTransactionDefinition());
        try {
            create(rootUuid);
            CountDownLatch editStarted = new CountDownLatch(1);
            Future<MvcResult> result = executor.submit(() -> {
                MockHttpServletRequestBuilder request = edit(rootUuid, authorUuid, UPDATE);
                editStarted.countDown();
                return mockMvc.perform(request).andReturn();
            });
            assertThat(editStarted.await(5, TimeUnit.SECONDS)).isTrue();
            assertThrows(TimeoutException.class, () -> result.get(200, TimeUnit.MILLISECONDS));
            transactionManager.commit(transactionStatus);
            MvcResult mvcResult = result.get(5, TimeUnit.SECONDS);
            assertThat(mvcResult.getResponse().getStatus()).isEqualTo(409);
            assertThat(objectMapper.readTree(mvcResult.getResponse().getContentAsByteArray()).get("code").asString())
                    .isEqualTo("COMMENT_HAS_REPLIES");
        } finally {
            if (!transactionStatus.isCompleted()) {
                transactionManager.rollback(transactionStatus);
            }
            executor.shutdownNow();
        }
        mockMvc.perform(get("/api/posts/{uuid}/comments", postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].content").value("원문"))
                .andExpect(jsonPath("$.data.content[0].updatedAt").value(org.hamcrest.Matchers.nullValue()));
    }

    private UUID create(UUID parentCommentUuid) {
        CreateCommentRequestDto createCommentRequestDto =
                new CreateCommentRequestDto(postUuid, parentCommentUuid, authorUuid, "원문");
        return createCommentUseCase.createComment(createCommentRequestDto).getCommentUuid();
    }

    private void softDeleteComment(UUID uuid) {
        new TransactionTemplate(transactionManager).executeWithoutResult((TransactionStatus status) ->
                entityManager.createQuery("update CommentEntity c set c.deletedAt = current_timestamp where c.uuid = :uuid")
                        .setParameter("uuid", uuid).executeUpdate());
    }

    private MockHttpServletRequestBuilder edit(UUID commentUuid, UUID accountUuid, String json) {
        String token = Jwts.builder().issuer("gateway").audience().add("comment-service").and()
                .subject(accountUuid.toString()).claim("accountId", accountUuid.toString())
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
        return patch(PATH, commentUuid).header("X-Account-Id", accountUuid.toString())
                .header("X-Internal-Token", token).contentType(MediaType.APPLICATION_JSON).content(json);
    }
}
