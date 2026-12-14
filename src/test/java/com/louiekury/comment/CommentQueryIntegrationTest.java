package com.louiekury.comment;

import com.louiekury.comment.application.port.out.CommentAuthorProfile;
import com.louiekury.comment.application.port.out.CommentAuthorProfilePort;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CommentQueryIntegrationTest {

    private static final String COMMENTS = "/api/posts/{uuid}/comments";
    private static final String DETAIL = "/api/comments/{uuid}";
    private static final String REPLIES = "/api/comments/{uuid}/replies";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID viewerUuid = UUID.randomUUID();
    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @MockitoBean private CommentAuthorProfilePort profiles;

    @BeforeEach
    void insertPost() {
        insertPost(postUuid);
    }

    @Test
    void readsProfilesOncePerPageAndFallsBackToCommunityNicknameOnlyWhenThereIsNoSnapshot() throws Exception {
        UUID root = insertComment(postUuid, null, 1, 0, 0, false);
        insertComment(postUuid, null, 1, 1, 0, false);
        insertComment(postUuid, root, 2, 0, 0, false);
        entityManager.createNativeQuery("insert into member_nickname (member_uuid, nickname) values (:id, '두부')")
                .setParameter("id", viewerUuid.toString()).executeUpdate();
        UUID photo = UUID.randomUUID();
        when(profiles.findAll(List.of(viewerUuid))).thenReturn(
                Map.of(viewerUuid, new CommentAuthorProfile("쿠리", photo)));

        mockMvc.perform(get(COMMENTS, postUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2))
                .andExpect(jsonPath("$.data.content[0].author.memberUuid").value(viewerUuid.toString()))
                .andExpect(jsonPath("$.data.content[0].author.nickname").value("쿠리"))
                .andExpect(jsonPath("$.data.content[1].author.profileMedia.mediaId").value(photo.toString()));
        verify(profiles).findAll(List.of(viewerUuid));
        mockMvc.perform(get(REPLIES, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].author.nickname").value("쿠리"))
                .andExpect(jsonPath("$.data.content[0].author.profileMedia.mediaId").value(photo.toString()));

        when(profiles.findAll(List.of(viewerUuid))).thenReturn(Map.of());
        mockMvc.perform(get(DETAIL, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.author.nickname").value("두부"))
                .andExpect(jsonPath("$.data.author.profileMedia").value(org.hamcrest.Matchers.nullValue()));
        when(profiles.findAll(List.of(viewerUuid))).thenReturn(Map.of(viewerUuid, CommentAuthorProfile.HIDDEN));
        mockMvc.perform(get(DETAIL, root)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.author").value(org.hamcrest.Matchers.nullValue()));
    }

    @Test
    void readsRootAndReplyByUuidWithTheirOwnAuthorAndDeletionStatus() throws Exception {
        UUID rootUuid = insertComment(postUuid, null, 1, 0, 0, false);
        UUID replyUuid = insertComment(postUuid, rootUuid, 2, 1, 0, false);
        UUID replyAuthorUuid = UUID.randomUUID();
        entityManager.createNativeQuery("update post_comment set author_uuid = :author where uuid = :uuid")
                .setParameter("author", replyAuthorUuid.toString()).setParameter("uuid", replyUuid.toString())
                .executeUpdate();

        mockMvc.perform(get(DETAIL, rootUuid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.commentUuid").value(rootUuid.toString()))
                .andExpect(jsonPath("$.data.postUuid").value(postUuid.toString()))
                .andExpect(jsonPath("$.data.authorUuid").value(viewerUuid.toString()))
                .andExpect(jsonPath("$.data.parentCommentUuid").hasJsonPath())
                .andExpect(jsonPath("$.data.parentCommentUuid").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.data.deleted").value(false));
        mockMvc.perform(get(DETAIL, replyUuid).header("X-Account-Id", viewerUuid.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.commentUuid").value(replyUuid.toString()))
                .andExpect(jsonPath("$.data.postUuid").value(postUuid.toString()))
                .andExpect(jsonPath("$.data.authorUuid").value(replyAuthorUuid.toString()))
                .andExpect(jsonPath("$.data.parentCommentUuid").value(rootUuid.toString()))
                .andExpect(jsonPath("$.data.deleted").value(false));
    }

    @Test
    void detailHidesDeletedCommentsAndCommentsOnDeletedPosts() throws Exception {
        UUID deletedRootUuid = insertComment(postUuid, null, 1, 0, 0, true);
        UUID replyUuid = insertComment(postUuid, deletedRootUuid, 2, 1, 0, false);
        UUID deletedReplyUuid = insertComment(postUuid, deletedRootUuid, 2, 2, 0, true);
        mockMvc.perform(get(DETAIL, UUID.randomUUID())).andExpect(status().isNotFound());
        mockMvc.perform(get(DETAIL, deletedRootUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get(DETAIL, deletedReplyUuid)).andExpect(status().isNotFound());
        mockMvc.perform(get(DETAIL, replyUuid)).andExpect(status().isOk());
        entityManager.createNativeQuery("update post set deleted_at = current_timestamp where uuid = :uuid")
                .setParameter("uuid", postUuid.toString()).executeUpdate();
        mockMvc.perform(get(DETAIL, replyUuid)).andExpect(status().isNotFound());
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
        mockMvc.perform(get(REPLIES, parent).header("X-Account-Id", viewerUuid.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].likedByMe").value(true))
                .andExpect(jsonPath("$.data.content[1].likedByMe").value(false));
    }

    @Test
    void preservesDeletedAncestorsOnlyWhileThereAreVisibleDescendants() throws Exception {
        entityManager.createNativeQuery("insert into member_nickname (member_uuid, nickname) values (:id, '비공개')")
                .setParameter("id", viewerUuid.toString()).executeUpdate();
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
                .andExpect(jsonPath("$.data.content[0].author").value(org.hamcrest.Matchers.nullValue()))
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
        entityManager.createNativeQuery("insert into post (uuid, author_uuid) values (:uuid, :author)")
                .setParameter("uuid", uuid.toString()).setParameter("author", viewerUuid.toString()).executeUpdate();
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
}
