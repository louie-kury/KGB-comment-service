package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.UpdateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import com.louiekury.comment.application.port.in.dto.UpdateCommentRequestDto;
import com.louiekury.comment.application.port.out.CommentQueryPort;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import com.louiekury.comment.domain.model.CommentContent;
import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateCommentService implements UpdateCommentUseCase {

    private final CommentRepositoryPort commentRepositoryPort;
    private final CommentQueryPort commentQueryPort;

    public UpdateCommentService(CommentRepositoryPort commentRepositoryPort, CommentQueryPort commentQueryPort) {
        this.commentRepositoryPort = commentRepositoryPort;
        this.commentQueryPort = commentQueryPort;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public GetCommentResponseDto updateComment(UpdateCommentRequestDto updateCommentRequestDto) {
        CommentContent commentContent = CommentContent.forUpdate(updateCommentRequestDto.getContent());
        UUID commentUuid = updateCommentRequestDto.getCommentUuid();
        UUID authorUuid = updateCommentRequestDto.getAuthorUuid();
        commentRepositoryPort.changeOwnedComment(commentUuid, authorUuid, (CommentDomain commentDomain) ->
                commentDomain.updateContent(commentContent, commentRepositoryPort.hasVisibleReplies(commentUuid)));
        return new GetCommentResponseDto(commentQueryPort.findDetail(commentUuid, authorUuid));
    }
}
