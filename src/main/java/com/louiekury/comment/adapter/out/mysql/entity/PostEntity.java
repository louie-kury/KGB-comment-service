package com.louiekury.comment.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "post")
public class PostEntity {

    @Id
    private Long id;

    @Column(name = "uuid", nullable = false, length = 36)
    private UUID uuid;

    @Column(name = "author_uuid", nullable = false, length = 36)
    private UUID authorUuid;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public UUID getAuthorUuid() {
        return authorUuid;
    }
}
