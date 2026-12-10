package com.louiekury.comment.adapter.in.web.exception;

import com.louiekury.comment.adapter.in.web.controller.CommentController;
import com.louiekury.comment.adapter.in.web.controller.CommentLikeController;
import com.louiekury.comment.adapter.in.web.vo.GetCommentRequestVo;
import com.louiekury.comment.domain.exception.CommentException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = {CommentController.class, CommentLikeController.class})
public class CommentExceptionHandler {

    @ExceptionHandler(CommentException.class)
    public ProblemDetail handleComment(CommentException commentException) {
        HttpStatus status = switch (commentException.getReason()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case SERVICE_UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case INVALID_FILTER, INVALID_PARENT, EMPTY_UPDATE, VALIDATION_ERROR -> HttpStatus.BAD_REQUEST;
            case COMMENT_DEPTH_EXCEEDED, COMMENT_HAS_REPLIES -> HttpStatus.CONFLICT;
        };
        return error(status, commentException.getReason().name(), commentException.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleInvalidArguments(MethodArgumentNotValidException exception) {
        if (exception.getBindingResult().getTarget() instanceof GetCommentRequestVo) {
            return error(HttpStatus.BAD_REQUEST, "INVALID_FILTER", "페이지 조회 조건을 확인해 주세요.");
        }
        return handleInvalidRequest();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidRequest() {
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "댓글 요청 형식을 확인해 주세요.");
    }

    private ProblemDetail error(HttpStatus status, String code, String message) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, message);
        problemDetail.setProperty("code", code);
        problemDetail.setProperty("message", message);
        return problemDetail;
    }
}
