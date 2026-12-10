package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;
import com.louiekury.comment.application.port.out.CommentCreatedEvent;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import com.louiekury.comment.domain.model.CommentContent;
import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateCommentService implements CreateCommentUseCase {

    private final CommentRepositoryPort commentRepositoryPort;

    public CreateCommentService(CommentRepositoryPort commentRepositoryPort) {
        this.commentRepositoryPort = commentRepositoryPort;
    }

    @Override
    @Transactional
    public CreateCommentResponseDto createComment(CreateCommentRequestDto createCommentRequestDto) {
        UUID postUuid = createCommentRequestDto.getPostUuid();
        UUID parentCommentUuid = createCommentRequestDto.getParentCommentUuid();
        CommentContent commentContent = CommentContent.of(createCommentRequestDto.getContent());
        UUID postAuthorUuid = commentRepositoryPort.lockPostAndGetAuthorUuid(postUuid);
        CommentDomain parentCommentDomain = parentCommentUuid == null ? null
                : commentRepositoryPort.getParentForReply(parentCommentUuid);
        CommentDomain commentDomain = CommentDomain.create(postUuid, createCommentRequestDto.getAuthorUuid(),
                commentContent, parentCommentDomain);
        UUID recipientUuid = parentCommentDomain == null ? postAuthorUuid : parentCommentDomain.getAuthorUuid();
        CommentCreatedEvent commentCreatedEvent = new CommentCreatedEvent(commentDomain, recipientUuid);
        commentRepositoryPort.insertWithCreatedEvent(commentDomain, commentCreatedEvent);
        return new CreateCommentResponseDto(commentDomain);
    }
}
