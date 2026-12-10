package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public class CreateCommentRequestVo extends CommentContentRequestVo {

    private UUID parentCommentUuid;

    public UUID getParentCommentUuid() {
        return parentCommentUuid;
    }
}
