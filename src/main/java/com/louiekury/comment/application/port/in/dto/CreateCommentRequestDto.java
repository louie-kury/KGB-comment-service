package com.louiekury.comment.application.port.in.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
public class CreateCommentRequestDto {

    private final UUID postUuid;
    private final UUID uuid;
    private final UUID parentCommentUuid;
    private final UUID authorUuid;
    private final Integer depth;
    private final String content;

}
