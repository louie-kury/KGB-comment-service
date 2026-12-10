package com.louiekury.comment.application.port.in.command;

import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import java.util.List;

public interface ApplyCommentLikeBatchUseCase {
    void apply(List<CommentLikeCommand> commentLikeCommandList);
}
