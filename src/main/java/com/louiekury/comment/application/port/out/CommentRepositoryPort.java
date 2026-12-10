package com.louiekury.comment.application.port.out;

import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import java.util.function.Consumer;

public interface CommentRepositoryPort {

    UUID lockPostAndGetAuthorUuid(UUID postUuid);

    CommentDomain getParentForReply(UUID parentCommentUuid);

    void insertWithCreatedEvent(CommentDomain commentDomain, CommentCreatedEvent commentCreatedEvent);

    void changeOwnedComment(UUID commentUuid, UUID authorUuid, Consumer<CommentDomain> change);

    boolean hasVisibleReplies(UUID commentUuid);
}
