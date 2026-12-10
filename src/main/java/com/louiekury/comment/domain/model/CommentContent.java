package com.louiekury.comment.domain.model;

import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;

public final class CommentContent {

    public static final int MAX_LENGTH = 2000;

    private final String value;

    private CommentContent(String value) {
        this.value = value;
    }

    public static CommentContent of(String value) {
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new CommentException(Reason.VALIDATION_ERROR, "댓글 본문은 공백이 아닌 1~2000자여야 합니다.");
        }
        return new CommentContent(value);
    }

    public static CommentContent forUpdate(String value) {
        if (value == null) {
            throw new CommentException(Reason.EMPTY_UPDATE, "수정할 본문을 입력해 주세요.");
        }
        return of(value);
    }

    public String getValue() {
        return value;
    }
}
