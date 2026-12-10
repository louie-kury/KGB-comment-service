package com.louiekury.comment.domain.exception;

public class CommentException extends RuntimeException {

    public enum Reason {
        NOT_FOUND, INVALID_FILTER, INVALID_PARENT, COMMENT_DEPTH_EXCEEDED, EMPTY_UPDATE, VALIDATION_ERROR,
        COMMENT_HAS_REPLIES, SERVICE_UNAVAILABLE
    }

    private final Reason reason;

    public CommentException(Reason reason, String message) {
        this(reason, message, null);
    }

    public CommentException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
