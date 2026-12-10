package com.louiekury.comment.application.port.out;

import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import java.util.List;
import java.util.UUID;

public interface CommentLikeRepositoryPort {
    boolean isAccessible(UUID commentUuid);
    void applyBatch(List<CommentLikeCommand> commentLikeCommandList);
}
