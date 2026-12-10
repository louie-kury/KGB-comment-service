package com.louiekury.comment.application.port.in.dto;

import java.util.UUID;

public class UpdateCommentRequestDto {
    private final UUID commentUuid;
    private final UUID authorUuid;
    private final String content;

    public UpdateCommentRequestDto(UUID commentUuid, UUID authorUuid, String content) {
        this.commentUuid = commentUuid;
        this.authorUuid = authorUuid;
        this.content = content;
    }

    public UUID getCommentUuid() {
        return commentUuid;
    }

    public UUID getAuthorUuid() {
        return authorUuid;
    }

    public String getContent() {
        return content;
    }
}
