package com.louiekury.comment.adapter.in.web.vo;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;

public interface WriteCommentRequestVo {
    String getContent();

    @JsonCreator
    static WriteCommentRequestVo from(@JsonProperty("content") Object content,
                                      @JsonProperty("parentCommentUuid") UUID parentCommentUuid) {
        if (parentCommentUuid == null) {
            return new CreateCommentRequestVo(content);
        }
        return new CreateReplyRequestVo(content, parentCommentUuid);
    }
}
