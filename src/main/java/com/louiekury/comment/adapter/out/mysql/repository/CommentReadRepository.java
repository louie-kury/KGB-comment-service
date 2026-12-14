package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import com.louiekury.comment.application.port.out.CommentDetails;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface CommentReadRepository extends Repository<CommentEntity, Long> {

    @Query("""
            select count(c) > 0 from CommentEntity c join PostEntity p on p.uuid = c.postUuid
            where c.uuid = :commentUuid and c.deletedAt is null and p.deletedAt is null
            """)
    boolean isActiveOnVisiblePost(@Param("commentUuid") UUID commentUuid);

    // 최대 4단계 트리에서 살아 있는 자손으로 이어지는 삭제 댓글만 자리 표시로 남긴다.
    String VISIBLE_CHILDREN = """
            from CommentEntity child
            where child.parentCommentUuid = c.uuid and child.postUuid = c.postUuid
              and (child.deletedAt is null or exists (
                  select grandchild.id from CommentEntity grandchild
                  where grandchild.parentCommentUuid = child.uuid and grandchild.postUuid = c.postUuid
                    and (grandchild.deletedAt is null or exists (
                        select leaf.id from CommentEntity leaf
                        where leaf.parentCommentUuid = grandchild.uuid and leaf.postUuid = c.postUuid
                          and leaf.deletedAt is null))))
            """;
    String VISIBLE = "(c.deletedAt is null or exists (select child.id " + VISIBLE_CHILDREN + "))";
    String COMMENT_ROWS = """
            from CommentEntity c
            left join MemberNicknameEntity n on n.memberUuid = c.authorUuid and c.deletedAt is null and n.withdrawn = false
            """;
    String PAGE_ROWS = COMMENT_ROWS + """
            where c.postUuid = :postUuid
              and ((:parentUuid is null and c.parentCommentUuid is null) or c.parentCommentUuid = :parentUuid)
            """ + " and " + VISIBLE;
    String FIELDS = """
            select new com.louiekury.comment.application.port.out.CommentDetails(
                new com.louiekury.comment.domain.model.CommentDomain(
                    c.uuid, c.postUuid, c.parentCommentUuid, c.authorUuid, c.depth, c.content,
                    c.createdAt, c.updatedAt, c.deletedAt),
                c.likeCount,
            """ + "(select count(child.id) " + VISIBLE_CHILDREN + "), " + """
                case when :viewerUuid is null then null
                     when exists (select reaction.id from CommentLikeEntity reaction
                                  where reaction.commentUuid = c.uuid and reaction.actorUuid = :viewerUuid)
                     then true else false end, n.nickname, n.profileMediaId)
            """;

    @Query(value = FIELDS + PAGE_ROWS, countQuery = "select count(c.id) " + PAGE_ROWS)
    Page<CommentDetails> findCommentPage(@Param("postUuid") UUID postUuid, @Param("parentUuid") UUID parentUuid,
                                         @Param("viewerUuid") UUID viewerUuid, Pageable pageable);

    @Query("select c.postUuid from CommentEntity c where c.uuid = :commentUuid and " + VISIBLE)
    Optional<UUID> findVisibleParentPostUuid(@Param("commentUuid") UUID commentUuid);

    @Query("select exists (select child.id " + VISIBLE_CHILDREN + ") from CommentEntity c where c.uuid = :commentUuid")
    boolean hasVisibleReplies(@Param("commentUuid") UUID commentUuid);

    @Query(FIELDS + COMMENT_ROWS + """
            join PostEntity p on p.uuid = c.postUuid
            where c.uuid = :commentUuid and c.deletedAt is null and p.deletedAt is null
            """)
    Optional<CommentDetails> findDetail(@Param("commentUuid") UUID commentUuid, @Param("viewerUuid") UUID viewerUuid);
}
