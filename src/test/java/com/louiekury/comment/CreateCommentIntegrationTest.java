package com.louiekury.comment;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Sql(executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS, statements = {
        "insert into post (uuid) values ('a0000000-0000-4000-8000-000000000001'), ('a0000000-0000-4000-8000-000000000002')",
        "insert into post (uuid, deleted_at) values ('a0000000-0000-4000-8000-000000000003', current_timestamp)"
})
class CreateCommentIntegrationTest {

    private static final UUID POST = UUID.fromString("a0000000-0000-4000-8000-000000000001");
    private static final UUID OTHER_POST = UUID.fromString("a0000000-0000-4000-8000-000000000002");
    private static final UUID DELETED_POST = UUID.fromString("a0000000-0000-4000-8000-000000000003");
    private static final UUID AUTHOR = UUID.randomUUID();
    private static final String PATH = "/api/posts/{postUuid}/comments";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;
    @Value("${INTERNAL_JWT_SECRET}") private String secret;

    @Test
    void createsCommentsThroughDepthFourAndLeavesOptionalColumnsNull() throws Exception {
        JsonNode root = create(POST, Map.of("content", "첫 댓글", "authorUuid", UUID.randomUUID(), "depth", 4), 1);
        assertThat(root.get("parentCommentUuid").isNull()).isTrue();
        UUID parentUuid = UUID.fromString(root.get("commentUuid").asString());
        for (int depth = 2; depth <= 4; depth++) {
            JsonNode reply = create(POST, Map.of("content", "답글", "parentCommentUuid", parentUuid), depth);
            assertThat(reply.get("parentCommentUuid").asString()).isEqualTo(parentUuid.toString());
            parentUuid = UUID.fromString(reply.get("commentUuid").asString());
        }
        mockMvc.perform(authenticated(POST, Map.of("content", "5단계", "parentCommentUuid", parentUuid)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMMENT_DEPTH_EXCEEDED"));

        Number stored = (Number) entityManager.createNativeQuery("""
                select count(*) from post_comment
                where uuid = :uuid and author_uuid = :author and depth = 4 and content = '답글'
                  and created_at is not null and author_profile is null and creation_hash is null
                """).setParameter("uuid", parentUuid.toString()).setParameter("author", AUTHOR.toString())
                .getSingleResult();
        assertThat(stored.longValue()).isEqualTo(1);
        assertThat(entityManager.createQuery("select count(c) from CommentEntity c where c.depth > 4", Long.class)
                .getSingleResult()).isZero();
    }

    @Test
    @Sql(statements = """
            insert into post_comment (uuid, post_uuid, author_uuid, depth, content, created_at, deleted_at)
            values ('c0000000-0000-4000-8000-000000000001', 'a0000000-0000-4000-8000-000000000001',
                    'b0000000-0000-4000-8000-000000000001', 1, '삭제됨', current_timestamp, current_timestamp);
            """)
    void rejectsMissingOrDeletedTargetsAndParentsOnAnotherPost() throws Exception {
        String parentUuid = create(POST, Map.of("content", "부모"), 1).get("commentUuid").asString();
        mockMvc.perform(authenticated(OTHER_POST, Map.of("content", "답글", "parentCommentUuid", parentUuid)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_PARENT"));
        for (UUID postUuid : new UUID[]{UUID.randomUUID(), DELETED_POST}) {
            mockMvc.perform(authenticated(postUuid, Map.of("content", "댓글")))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
        UUID deletedParentUuid = UUID.fromString("c0000000-0000-4000-8000-000000000001");
        for (UUID unavailableParentUuid : new UUID[]{UUID.randomUUID(), deletedParentUuid}) {
            mockMvc.perform(authenticated(POST, Map.of("content", "답글", "parentCommentUuid", unavailableParentUuid)))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void requiresGatewayIdentityAndNonblankContentWithinLimit() throws Exception {
        mockMvc.perform(request(POST, Map.of("content", "댓글"))).andExpect(status().isUnauthorized());
        mockMvc.perform(request(POST, Map.of("content", "댓글")).header("X-Account-Id", AUTHOR))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(request(POST, Map.of("content", "댓글")).header("X-Account-Id", UUID.randomUUID())
                        .header("X-Internal-Token", token("comment-service")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(request(POST, Map.of("content", "댓글")).header("X-Account-Id", AUTHOR)
                        .header("X-Internal-Token", token("board-service")))
                .andExpect(status().isUnauthorized());
        for (String content : new String[]{" ", "가".repeat(2001)}) {
            mockMvc.perform(authenticated(POST, Map.of("content", content)))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        mockMvc.perform(authenticated(POST, Map.of("content", 123)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    private JsonNode create(UUID postUuid, Map<String, Object> body, int depth) throws Exception {
        byte[] result = mockMvc.perform(authenticated(postUuid, body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.data.postUuid").value(postUuid.toString()))
                .andExpect(jsonPath("$.data.authorUuid").value(AUTHOR.toString()))
                .andExpect(jsonPath("$.data.depth").value(depth))
                .andExpect(jsonPath("$.data.content").value(body.get("content")))
                .andReturn().getResponse().getContentAsByteArray();
        return objectMapper.readTree(result).get("data");
    }

    private MockHttpServletRequestBuilder authenticated(UUID postUuid, Map<String, Object> body) {
        return request(postUuid, body).header("X-Account-Id", AUTHOR.toString())
                .header("X-Internal-Token", token("comment-service"));
    }

    private MockHttpServletRequestBuilder request(UUID postUuid, Map<String, Object> body) {
        return post(PATH, postUuid).contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsBytes(body));
    }

    private String token(String audience) {
        Instant now = Instant.now();
        return Jwts.builder().issuer("gateway").audience().add(audience).and()
                .subject(AUTHOR.toString()).claim("accountId", AUTHOR.toString())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }
}
