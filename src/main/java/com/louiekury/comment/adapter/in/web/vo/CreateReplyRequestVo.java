package com.louiekury.comment.adapter.in.web.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(title = "대댓글")
public class CreateReplyRequestVo extends CommentContentRequestVo implements WriteCommentRequestVo {

    @Schema(description = "답글을 달 부모 댓글의 UUID", requiredMode = Schema.RequiredMode.REQUIRED)
    private final UUID parentCommentUuid;

    CreateReplyRequestVo(Object content, UUID parentCommentUuid) {
        setContent(content);
        this.parentCommentUuid = parentCommentUuid;
    }

    public UUID getParentCommentUuid() {
        return parentCommentUuid;
    }
}
