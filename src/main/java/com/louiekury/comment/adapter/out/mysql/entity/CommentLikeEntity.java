package com.louiekury.comment.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "comment_like")
public class CommentLikeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "comment_uuid", nullable = false, length = 36)
    private UUID commentUuid;

    @Column(name = "actor_uuid", nullable = false, length = 36)
    private UUID actorUuid;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected CommentLikeEntity() {
    }

    public CommentLikeEntity(UUID commentUuid, UUID actorUuid) {
        this.commentUuid = commentUuid;
        this.actorUuid = actorUuid;
        this.createdAt = LocalDateTime.now();
    }

    public UUID getActorUuid() { return actorUuid; }
}
