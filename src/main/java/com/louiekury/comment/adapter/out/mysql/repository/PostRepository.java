package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.PostEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends Repository<PostEntity, Long> {

    boolean existsByUuidAndDeletedAtIsNull(UUID postUuid);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<PostEntity> findByUuidAndDeletedAtIsNull(UUID postUuid);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
            select p from PostEntity p where p.deletedAt is null and p.uuid = (
                select c.postUuid from CommentEntity c
                where c.uuid = :commentUuid and c.authorUuid = :authorUuid and c.deletedAt is null)
            """)
    Optional<PostEntity> findForOwnedComment(@Param("commentUuid") UUID commentUuid, @Param("authorUuid") UUID authorUuid);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("""
            select p from PostEntity p where p.deletedAt is null and p.uuid = (
                select c.postUuid from CommentEntity c where c.uuid = :commentUuid and c.deletedAt is null)
            """)
    Optional<PostEntity> findForCommentLike(@Param("commentUuid") UUID commentUuid);
}
