package com.louiekury.comment.application.service.command;

import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateCommentService implements CreateCommentUseCase {

    private final CommentRepositoryPort commentRepositoryPort;

    

}
