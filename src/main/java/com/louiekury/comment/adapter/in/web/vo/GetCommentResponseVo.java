package com.louiekury.comment.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.UUID;

public class GetCommentResponseVo {

    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final Integer depth;
    private final UUID authorUuid;
    private final CommentAuthorVo author;
    private final String content;
    private final Boolean deleted;
    private final Long likeCount;
    private final Long replyCount;
    private final Boolean likedByMe;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public GetCommentResponseVo(UUID commentUuid, UUID postUuid, UUID parentCommentUuid, Integer depth,
                                UUID authorUuid, CommentAuthorVo author, String content, Boolean deleted, Long likeCount,
                                Long replyCount, Boolean likedByMe, LocalDateTime createdAt,
                                LocalDateTime updatedAt) {
        this.commentUuid = commentUuid;
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.depth = depth;
        this.authorUuid = authorUuid;
        this.author = author;
        this.content = content;
        this.deleted = deleted;
        this.likeCount = likeCount;
        this.replyCount = replyCount;
        this.likedByMe = likedByMe;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public String getDeletedMessage() {
        return Boolean.TRUE.equals(deleted) ? "삭제된 댓글입니다" : null;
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

    public Integer getDepth() {
        return depth;
    }

    public UUID getAuthorUuid() {
        return authorUuid;
    }

    public CommentAuthorVo getAuthor() {
        return author;
    }

    public String getContent() {
        return content;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public Long getLikeCount() {
        return likeCount;
    }

    public Long getReplyCount() {
        return replyCount;
    }

    public Boolean getLikedByMe() {
        return likedByMe;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
