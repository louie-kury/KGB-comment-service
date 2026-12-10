package com.louiekury.comment.application.port.in.command;

import java.util.UUID;

public interface DeleteCommentUseCase {

    void deleteComment(UUID commentUuid, UUID authorUuid);
}
