package com.louiekury.comment;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CommentQueryIntegrationTest {

    private static final String COMMENTS = "/api/posts/{uuid}/comments";
    private static final String REPLIES = "/api/comments/{uuid}/replies";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID viewerUuid = UUID.randomUUID();
    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Value("${INTERNAL_JWT_SECRET}") private String secret;

    @BeforeEach
    void insertPost() {
        insertPost(postUuid);
    }

    @Test
    void pagesRootCommentsByLikesOrTimeWithStableTies() throws Exception {
        UUID popular = insertComment(postUuid, null, 1, 1, 9, false);
        UUID recent = insertComment(postUuid, null, 1, 2, 2, false);
        UUID recentTie = insertComment(postUuid, null, 1, 2, 2, false);
        insertComment(postUuid, popular, 2, 3, 50, false);
        UUID otherPost = UUID.randomUUID();
        insertPost(otherPost);
        insertComment(otherPost, null, 1, 4, 100, false);
        insertComment(postUuid, null, 1, 5, 200, true);

        mockMvc.perform(get(COMMENTS, postUuid).param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content.length()").value(2))
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(popular.toString()))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(9))
                .andExpect(jsonPath("$.data.content[0].replyCount").value(1))
                .andExpect(jsonPath("$.data.content[0].likedByMe").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.content[1].commentUuid").value(recentTie.toString()))
                .andExpect(jsonPath("$.data.page").value(0)).andExpect(jsonPath("$.data.size").value(2))
                .andExpect(jsonPath("$.data.totalElements").value(3)).andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true));
        mockMvc.perform(get(COMMENTS, postUuid).param("sort", "popular").param("page", "1").param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(recent.toString()))
                .andExpect(jsonPath("$.data.hasNext").value(false));
        mockMvc.perform(get(COMMENTS, postUuid).param("sort", "latest"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.size").value(20))
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(recentTie.toString()))
                .andExpect(jsonPath("$.data.content[1].commentUuid").value(recent.toString()))
                .andExpect(jsonPath("$.data.content[2].commentUuid").value(popular.toString()));
        mockMvc.perform(get(COMMENTS, postUuid).param("page", "10"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty())
                .andExpect(jsonPath("$.data.totalElements").value(3));
    }

    @Test
    void pagesOnlyDirectRepliesByLatestAndReturnsViewerReaction() throws Exception {
        UUID parent = insertComment(postUuid, null, 1, 0, 0, false);
        UUID older = insertComment(postUuid, parent, 2, 1, 15, false);
        UUID newer = insertComment(postUuid, parent, 2, 2, 1, false);
        UUID grandchild = insertComment(postUuid, newer, 3, 3, 2, false);
        entityManager.createNativeQuery("insert into comment_like (comment_uuid, actor_uuid) values (:uuid, :actor)")
                .setParameter("uuid", newer.toString()).setParameter("actor", viewerUuid.toString()).executeUpdate();

        mockMvc.perform(get(REPLIES, parent).param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].commentUuid").value(newer.toString()))
                .andExpect(jsonPath("$.data.content[0].parentCommentUuid").value(parent.toString()))
                .andExpect(jsonPath("$.data.content[0].replyCount").value(1))
                .andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.hasNext").value(true));
        mockMvc.perform(get(REPLIES, parent).param("sort", "latest").param("page", "1").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].commentUuid").value(older.toString()));
        mockMvc.perform(get(REPLIES, newer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(grandchild.toString()));
        mockMvc.perform(get(REPLIES, parent).header("X-Account-Id", viewerUuid.toString())
                        .header("X-Internal-Token", viewerToken()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].likedByMe").value(true))
                .andExpect(jsonPath("$.data.content[1].likedByMe").value(false));
    }

    @Test
    void preservesDeletedAncestorsOnlyWhileThereAreVisibleDescendants() throws Exception {
        UUID root = insertComment(postUuid, null, 1, 0, 0, true);
        UUID child = insertComment(postUuid, root, 2, 0, 0, true);
        UUID grandchild = insertComment(postUuid, child, 3, 0, 0, true);
        UUID leaf = insertComment(postUuid, grandchild, 4, 0, 0, false);
        UUID removed = insertComment(postUuid, root, 2, 0, 0, true);
        insertComment(postUuid, removed, 3, 0, 0, true);
        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].deleted").value(true))
                .andExpect(jsonPath("$.data.content[0].authorUuid").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.content[0].content").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.content[0].replyCount").value(1));
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(child.toString()));
        mockMvc.perform(get(REPLIES, grandchild)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].commentUuid").value(leaf.toString()));
        mockMvc.perform(get(REPLIES, removed)).andExpect(status().isNotFound());
    }

    @Test
    void distinguishesEmptyListsInvalidFiltersAndUnavailableTargets() throws Exception {
        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").isEmpty()).andExpect(jsonPath("$.data.totalElements").value(0));
        UUID root = insertComment(postUuid, null, 1, 0, 0, false);
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk()).andExpect(jsonPath("$.data.content").isEmpty());
        mockMvc.perform(get(REPLIES, root).param("sort", "popular")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        mockMvc.perform(get(COMMENTS, postUuid).param("sort", "oldest")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        for (String size : new String[]{"0", "101", "NaN"}) {
            mockMvc.perform(get(COMMENTS, postUuid).param("size", size)).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_FILTER"));
        }
        mockMvc.perform(get(REPLIES, root).param("page", "-1")).andExpect(status().isBadRequest());
        mockMvc.perform(get(COMMENTS, UUID.randomUUID())).andExpect(status().isNotFound());
        mockMvc.perform(get(REPLIES, UUID.randomUUID())).andExpect(status().isNotFound());
        entityManager.createNativeQuery("update post set deleted_at = current_timestamp where uuid = :uuid")
                .setParameter("uuid", postUuid.toString()).executeUpdate();
        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isNotFound());
    }

    private void insertPost(UUID uuid) {
        entityManager.createNativeQuery("insert into post (uuid) values (:uuid)")
                .setParameter("uuid", uuid.toString()).executeUpdate();
    }

    private UUID insertComment(UUID post, UUID parent, int depth, int minute, int likes, boolean deleted) {
        UUID uuid = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 0, minute);
        entityManager.createNativeQuery("""
                insert into post_comment (uuid, post_uuid, parent_comment_uuid, author_uuid, depth,
                                          content, like_count, created_at, deleted_at)
                values (:uuid, :post, :parent, :author, :depth, '본문', :likes, :created, :deleted)
                """).setParameter("uuid", uuid.toString()).setParameter("post", post.toString())
                .setParameter("parent", parent == null ? null : parent.toString())
                .setParameter("author", viewerUuid.toString()).setParameter("depth", depth).setParameter("likes", likes)
                .setParameter("created", createdAt).setParameter("deleted", deleted ? createdAt : null).executeUpdate();
        return uuid;
    }

    private String viewerToken() {
        return Jwts.builder().issuer("gateway").audience().add("comment-service").and()
                .subject(viewerUuid.toString()).claim("accountId", viewerUuid.toString())
                .expiration(Date.from(Instant.now().plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }
}
