package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public class CreateCommentResponseVo {
    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final UUID authorUuid;
    private final Integer depth;
    private final String content;

    public CreateCommentResponseVo(UUID commentUuid, UUID postUuid, UUID parentCommentUuid, UUID authorUuid,
                                   Integer depth, String content) {
        this.commentUuid = commentUuid;
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.authorUuid = authorUuid;
        this.depth = depth;
        this.content = content;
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
