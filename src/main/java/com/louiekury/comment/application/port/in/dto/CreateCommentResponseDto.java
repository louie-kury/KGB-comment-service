package com.louiekury.comment.application.port.in.dto;

import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;

public class CreateCommentResponseDto {
    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final UUID authorUuid;
    private final Integer depth;
    private final String content;

    public CreateCommentResponseDto(CommentDomain commentDomain) {
        this.commentUuid = commentDomain.getCommentUuid();
        this.postUuid = commentDomain.getPostUuid();
        this.parentCommentUuid = commentDomain.getParentCommentUuid();
        this.authorUuid = commentDomain.getAuthorUuid();
        this.depth = (int) commentDomain.getDepth();
        this.content = commentDomain.getContent();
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

    public Integer getDepth() {
        return depth;
    }

    public String getContent() {
        return content;
    }
}
