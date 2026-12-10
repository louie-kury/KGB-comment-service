package com.louiekury.comment.adapter.in.web.vo;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(title = "일반 댓글", additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
public class CreateCommentRequestVo extends CommentContentRequestVo implements WriteCommentRequestVo {

    CreateCommentRequestVo(Object content) {
        setContent(content);
    }
}
