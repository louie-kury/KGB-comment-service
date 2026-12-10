package com.louiekury.comment.domain.model;

import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.time.LocalDateTime;
import java.util.UUID;

public class CommentDomain {

    private static final int MAX_DEPTH = 4;

    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final UUID authorUuid;
    private final byte depth;
    private String content;
    private final LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public CommentDomain(UUID commentUuid, UUID postUuid, UUID parentCommentUuid, UUID authorUuid, byte depth,
                         String content, LocalDateTime createdAt, LocalDateTime updatedAt,
                         LocalDateTime deletedAt) {
        this.commentUuid = commentUuid;
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.authorUuid = authorUuid;
        this.depth = depth;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.deletedAt = deletedAt;
    }

    public static CommentDomain create(UUID postUuid, UUID authorUuid, CommentContent commentContent,
                                       CommentDomain parentCommentDomain) {
        UUID parentCommentUuid = null;
        byte depth = 1;
        if (parentCommentDomain != null) {
            parentCommentUuid = parentCommentDomain.getCommentUuid();
            depth = parentCommentDomain.replyDepth(postUuid);
        }
        return new CommentDomain(UUID.randomUUID(), postUuid, parentCommentUuid, authorUuid, depth,
                commentContent.getValue(), LocalDateTime.now(), null, null);
    }

    private byte replyDepth(UUID replyPostUuid) {
        if (isDeleted()) {
            throw new CommentException(Reason.NOT_FOUND, "부모 댓글을 찾을 수 없습니다.");
        }
        if (!postUuid.equals(replyPostUuid)) {
            throw new CommentException(Reason.INVALID_PARENT, "같은 게시글의 댓글에만 답글을 작성할 수 있습니다.");
        }
        if (depth >= MAX_DEPTH) {
            throw new CommentException(Reason.COMMENT_DEPTH_EXCEEDED, "답글은 4단계까지 작성할 수 있습니다.");
        }
        return (byte) (depth + 1);
    }

    public void updateContent(CommentContent commentContent, boolean hasVisibleReplies) {
        requireActive();
        if (hasVisibleReplies) {
            throw new CommentException(Reason.COMMENT_HAS_REPLIES, "답글이 있는 댓글은 수정할 수 없습니다.");
        }
        content = commentContent.getValue();
        updatedAt = LocalDateTime.now();
    }

    public void delete() {
        requireActive();
        deletedAt = LocalDateTime.now();
    }

    private void requireActive() {
        if (isDeleted()) {
            throw new CommentException(Reason.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public UUID getVisibleAuthorUuid() {
        return isDeleted() ? null : authorUuid;
    }

    public String getVisibleContent() {
        return isDeleted() ? null : content;
    }

    public UUID getCommentUuid() {
        return commentUuid;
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

    public byte getDepth() {
        return depth;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }
}
