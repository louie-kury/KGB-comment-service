package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.DeleteCommentUseCase;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteCommentService implements DeleteCommentUseCase {

    private final CommentRepositoryPort commentRepositoryPort;

    public DeleteCommentService(CommentRepositoryPort commentRepositoryPort) {
        this.commentRepositoryPort = commentRepositoryPort;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deleteComment(UUID commentUuid, UUID authorUuid) {
        commentRepositoryPort.changeOwnedComment(commentUuid, authorUuid, CommentDomain::delete);
    }
}
