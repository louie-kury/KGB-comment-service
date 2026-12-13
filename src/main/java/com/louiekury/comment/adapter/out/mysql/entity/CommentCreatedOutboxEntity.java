package com.louiekury.comment.adapter.out.mysql.entity;

import com.louiekury.comment.application.port.out.CommentCreatedEvent;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox")
public class CommentCreatedOutboxEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", length = 36, nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "event_type", length = 100, nullable = false, updatable = false)
    private String eventType;

    @Column(name = "aggregate_uuid", length = 36, nullable = false, updatable = false)
    private UUID aggregateUuid;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, updatable = false)
    private String payload;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private LocalDateTime occurredAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    protected CommentCreatedOutboxEntity() {
    }

    public CommentCreatedOutboxEntity(CommentCreatedEvent commentCreatedEvent, String payload) {
        this.eventId = commentCreatedEvent.getEventId();
        this.eventType = commentCreatedEvent.getEventType();
        this.aggregateUuid = commentCreatedEvent.getAggregateUuid();
        this.payload = payload;
        this.occurredAt = LocalDateTime.ofInstant(commentCreatedEvent.getOccurredAt(), ZoneOffset.UTC);
    }

    public UUID getAggregateUuid() { return aggregateUuid; }
    public String getEventType() { return eventType; }
    public String getPayload() { return payload; }

    public void markPublished() {
        publishedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
