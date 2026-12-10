package com.louiekury.comment.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class ReactionRequestId implements Serializable {

    @Column(name = "reaction_key", length = 128, nullable = false)
    private String reactionKey;

    @Column(name = "request_id", length = 128, nullable = false)
    private String requestId;

    protected ReactionRequestId() {
    }

    public ReactionRequestId(String reactionKey, String requestId) {
        this.reactionKey = reactionKey;
        this.requestId = requestId;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ReactionRequestId reactionRequestId
                && Objects.equals(reactionKey, reactionRequestId.reactionKey)
                && Objects.equals(requestId, reactionRequestId.requestId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reactionKey, requestId);
    }
}
