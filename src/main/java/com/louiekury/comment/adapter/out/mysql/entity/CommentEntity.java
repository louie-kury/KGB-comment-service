package com.louiekury.comment.adapter.out.mysql.entity;

import com.louiekury.comment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@DynamicUpdate
@Table(name = "post_comment")
public class CommentEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uuid", nullable = false, unique = true, length = 36, updatable = false)
    private UUID uuid;

    @Column(name = "post_uuid", nullable = false, length = 36)
    private UUID postUuid;

    @Column(name = "parent_comment_uuid", length = 36)
    private UUID parentCommentUuid;

    @Column(name = "author_uuid", nullable = false, length = 36)
    private UUID authorUuid;

    @Column(name = "like_count", nullable = false, insertable = false)
    private long likeCount;

    @Column(name = "depth", nullable = false)
    private Byte depth;

    @Column(name = "content", nullable = false, length = 2000)
    private String content;

    public void adjustLikeCount(int delta) {
        likeCount += delta;
    }

    protected CommentEntity() {
    }

    public void applyChanges(String content, LocalDateTime updatedAt, LocalDateTime deletedAt) {
        this.content = content;
        setUpdatedAt(updatedAt);
        setDeletedAt(deletedAt);
    }

    public CommentEntity(UUID uuid, UUID postUuid, UUID parentCommentUuid, UUID authorUuid, Byte depth,
                          String content, LocalDateTime createdAt) {
        this.uuid = uuid;
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.authorUuid = authorUuid;
        this.depth = depth;
        this.content = content;
        setCreatedAt(createdAt);
    }

    public UUID getUuid() {
        return uuid;
    }

    public UUID getPostUuid() {
        return postUuid;
    }

    public UUID getParentCommentUuid() {
        return parentCommentUuid;
    }

    public UUID getAuthorUuid() {
        return authorUuid;
    }

    public Byte getDepth() {
        return depth;
    }

    public String getContent() {
        return content;
    }
}
