package com.louiekury.comment.application.port.out;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.louiekury.comment.domain.model.CommentDomain;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

public class CommentCreatedEvent {

    public static final String TYPE = "COMMENT_CREATED";

    private final UUID eventId = UUID.randomUUID();
    private final Instant occurredAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    private final UUID postUuid;
    private final UUID commentUuid;
    private final UUID commentAuthorUuid;
    private final UUID parentCommentUuid;
    private final UUID recipientUuid;

    public CommentCreatedEvent(CommentDomain commentDomain, UUID recipientUuid) {
        this.postUuid = commentDomain.getPostUuid();
        this.commentUuid = commentDomain.getCommentUuid();
        this.commentAuthorUuid = commentDomain.getAuthorUuid();
        this.parentCommentUuid = commentDomain.getParentCommentUuid();
        this.recipientUuid = recipientUuid;
    }

    public String getEventType() { return TYPE; }
    public int getSchemaVersion() { return 1; }
    public UUID getEventId() { return eventId; }
    public UUID getPostUuid() { return postUuid; }
    public UUID getCommentUuid() { return commentUuid; }
    public UUID getCommentAuthorUuid() { return commentAuthorUuid; }

    @JsonFormat(shape = JsonFormat.Shape.STRING)
    public Instant getOccurredAt() { return occurredAt; }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public UUID getParentCommentUuid() { return parentCommentUuid; }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public UUID getPostAuthorUuid() { return parentCommentUuid == null ? recipientUuid : null; }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public UUID getParentCommentAuthorUuid() { return parentCommentUuid == null ? null : recipientUuid; }
}
