package com.louiekury.comment.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "reaction_request")
public class ReactionRequestEntity {

    @EmbeddedId
    private ReactionRequestId reactionRequestId;

    @Column(name = "batch_id", nullable = false, length = 36)
    private UUID batchUuid;

    protected ReactionRequestEntity() {
    }

    public ReactionRequestEntity(ReactionRequestId reactionRequestId, UUID batchUuid) {
        this.reactionRequestId = reactionRequestId;
        this.batchUuid = batchUuid;
    }
}
