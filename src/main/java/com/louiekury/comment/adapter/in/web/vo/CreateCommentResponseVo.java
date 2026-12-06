package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public record CreateCommentResponseVo(
        UUID commentUuid,
        UUID postUuid,
        UUID parentCommentUuid,
        UUID authorUuid,
        Integer depth,
        String content) {
}
