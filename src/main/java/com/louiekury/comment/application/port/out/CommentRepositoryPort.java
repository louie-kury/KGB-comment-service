package com.louiekury.comment.application.port.out;

import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;

public interface CommentRepositoryPort {

    CreateCommentResponseDto createComment(CreateCommentRequestDto createCommentRequestDto);

}
