package com.louiekury.comment.adapter.out.mysql.repository;

import com.louiekury.comment.adapter.out.mysql.entity.CommentOutboxEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CommentOutboxRepository extends JpaRepository<CommentOutboxEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CommentOutboxEntity> findFirstByEventTypeInAndPublishedAtIsNullOrderByIdAsc(List<String> eventTypes);
}
