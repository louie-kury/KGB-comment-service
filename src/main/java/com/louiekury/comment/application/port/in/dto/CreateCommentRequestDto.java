package com.louiekury.comment.application.port.in.dto;

import java.util.UUID;

public class CreateCommentRequestDto {

    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final UUID authorUuid;
    private final String content;

    public CreateCommentRequestDto(UUID postUuid, UUID parentCommentUuid, UUID authorUuid, String content) {
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.authorUuid = authorUuid;
        this.content = content;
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

    public String getContent() {
        return content;
    }
}
