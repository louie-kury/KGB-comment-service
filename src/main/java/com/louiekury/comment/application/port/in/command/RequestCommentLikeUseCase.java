package com.louiekury.comment.application.port.in.command;

import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;

public interface RequestCommentLikeUseCase {
    void request(CommentLikeCommand commentLikeCommand);
}
