package com.louiekury.comment.application.port.in.command;

import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;

public interface CreateCommentUseCase {

    CreateCommentResponseDto createComment(CreateCommentRequestDto createCommentRequestDto);

}
