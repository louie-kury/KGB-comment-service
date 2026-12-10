package com.louiekury.comment.application.port.out;

import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import java.util.function.Consumer;

public interface CommentRepositoryPort {

    void lockPostForCreation(UUID postUuid);

    CommentDomain getParentForReply(UUID parentCommentUuid);

    void insert(CommentDomain commentDomain);

    void changeOwnedComment(UUID commentUuid, UUID authorUuid, Consumer<CommentDomain> change);

    boolean hasVisibleReplies(UUID commentUuid);
}
