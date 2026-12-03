package com.louiekury.comment.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
// 하위 엔티티가 이 클래스의 필드 매핑을 상속받아 자신의 테이블에 생성·수정·삭제 시각을 저장한다.
@MappedSuperclass
public abstract class BaseEntity {

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // JPA가 새 엔티티를 처음 저장하기 전에 이 메서드를 호출해 생성 시각을 채운다.
    @PrePersist
    protected void initializeCreatedAt() {
        createdAt = LocalDateTime.now();
    }
}

