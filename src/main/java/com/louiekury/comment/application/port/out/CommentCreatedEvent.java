package com.louiekury.comment.application.port.out;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.louiekury.comment.domain.model.CommentDomain;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class CommentCreatedEvent {

    public static final String TYPE = "comment.post-comment.created";

    private final UUID eventId = UUID.randomUUID();
    private final Instant occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    private final CommentCreatedPayload commentCreatedPayload;

    public CommentCreatedEvent(CommentDomain commentDomain, UUID recipientUuid) {
        this.commentCreatedPayload = new CommentCreatedPayload(commentDomain, recipientUuid);
    }

    public String getEventType() { return TYPE; }
    public UUID getEventId() { return eventId; }
    public UUID getAggregateUuid() { return commentCreatedPayload.getCommentUuid(); }
    public CommentCreatedPayload getPayload() { return commentCreatedPayload; }

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS'Z'", timezone = "UTC")
    public Instant getOccurredAt() { return occurredAt; }

    public static class CommentCreatedPayload {

        private final UUID postUuid;
        private final UUID commentUuid;
        private final UUID commentAuthorUuid;
        private final UUID parentCommentUuid;
        private final UUID recipientUuid;

        private CommentCreatedPayload(CommentDomain commentDomain, UUID recipientUuid) {
            this.postUuid = commentDomain.getPostUuid();
            this.commentUuid = commentDomain.getCommentUuid();
            this.commentAuthorUuid = commentDomain.getAuthorUuid();
            this.parentCommentUuid = commentDomain.getParentCommentUuid();
            this.recipientUuid = recipientUuid;
        }

        public UUID getPostUuid() { return postUuid; }
        public UUID getCommentUuid() { return commentUuid; }
        public UUID getCommentAuthorUuid() { return commentAuthorUuid; }

        @JsonInclude(JsonInclude.Include.ALWAYS)
        public UUID getParentCommentUuid() { return parentCommentUuid; }

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public UUID getPostAuthorUuid() { return parentCommentUuid == null ? recipientUuid : null; }

        @JsonInclude(JsonInclude.Include.NON_NULL)
        public UUID getParentCommentAuthorUuid() { return parentCommentUuid == null ? null : recipientUuid; }
    }
}
