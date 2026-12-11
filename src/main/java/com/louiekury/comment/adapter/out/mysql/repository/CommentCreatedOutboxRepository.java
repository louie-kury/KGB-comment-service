package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.CommentCreatedOutboxEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CommentCreatedOutboxRepository extends JpaRepository<CommentCreatedOutboxEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CommentCreatedOutboxEntity> findFirstByEventTypeInAndPublishedAtIsNullOrderByIdAsc(List<String> eventTypes);
}
