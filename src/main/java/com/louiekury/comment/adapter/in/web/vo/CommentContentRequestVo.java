package com.louiekury.comment.adapter.in.web.vo;

import com.louiekury.comment.domain.model.CommentContent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public abstract class CommentContentRequestVo {

    @NotBlank
    @Size(min = 1, max = CommentContent.MAX_LENGTH)
    private String content;

    public String getContent() {
        return content;
    }

    public void setContent(Object content) {
        if (!(content instanceof String text)) {
            throw new IllegalArgumentException("댓글 본문은 문자열이어야 합니다.");
        }
        this.content = text;
    }
}
