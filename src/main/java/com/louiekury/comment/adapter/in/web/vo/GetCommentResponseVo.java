package com.louiekury.comment.adapter.in.web.vo;

import java.time.LocalDateTime;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class GetCommentResponseVo {

    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final Integer depth;
    private final UUID authorUuid;
    private final String content;
    private final Boolean deleted;
    private final Long likeCount;
    private final Long replyCount;
    private final Boolean likedByMe;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

}