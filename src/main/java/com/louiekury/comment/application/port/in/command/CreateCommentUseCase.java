package com.louiekury.comment.application.port.in.command;

import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;

public interface CreateCommentUseCase {

    CreateCommentResponseDto createComment(CreateCommentRequestDto createCommentRequestDto);

}
