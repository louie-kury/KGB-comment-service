package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CreateCommentService implements CreateCommentUseCase {

    private final CommentRepositoryPort commentRepositoryPort;

    @Override
    public CreateCommentResponseDto createComment(CreateCommentRequestDto request) {
        return commentRepositoryPort.createComment(request);
    }

}
