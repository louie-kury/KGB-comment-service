package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CommentRepository extends JpaRepository<CommentEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<CommentEntity> findByUuid(UUID commentUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CommentEntity> findByUuidAndAuthorUuidAndDeletedAtIsNull(UUID commentUuid, UUID authorUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CommentEntity> findByUuidAndDeletedAtIsNull(UUID commentUuid);
}
