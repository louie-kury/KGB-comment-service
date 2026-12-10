package com.louiekury.comment.application.port.in.command;

import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import com.louiekury.comment.application.port.in.dto.UpdateCommentRequestDto;

public interface UpdateCommentUseCase {

    GetCommentResponseDto updateComment(UpdateCommentRequestDto updateCommentRequestDto);
}
