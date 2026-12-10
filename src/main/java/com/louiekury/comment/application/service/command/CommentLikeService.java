package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.ApplyCommentLikeBatchUseCase;
import com.louiekury.comment.application.port.in.command.RequestCommentLikeUseCase;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.application.port.out.CommentLikePublisherPort;
import com.louiekury.comment.application.port.out.CommentLikeRepositoryPort;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CommentLikeService implements RequestCommentLikeUseCase, ApplyCommentLikeBatchUseCase {

    private final CommentLikeRepositoryPort commentLikeRepositoryPort;
    private final CommentLikePublisherPort commentLikePublisherPort;

    public CommentLikeService(CommentLikeRepositoryPort commentLikeRepositoryPort, CommentLikePublisherPort commentLikePublisherPort) {
        this.commentLikeRepositoryPort = commentLikeRepositoryPort;
        this.commentLikePublisherPort = commentLikePublisherPort;
    }

    @Override
    public void request(CommentLikeCommand commentLikeCommand) {
        if (!commentLikeRepositoryPort.isAccessible(commentLikeCommand.getCommentUuid())) {
            throw new CommentException(Reason.NOT_FOUND, "댓글을 찾을 수 없습니다.");
        }
        commentLikePublisherPort.publish(commentLikeCommand);
    }

    @Override
    public void apply(List<CommentLikeCommand> commentLikeCommandList) {
        commentLikeRepositoryPort.applyBatch(commentLikeCommandList);
    }
}
