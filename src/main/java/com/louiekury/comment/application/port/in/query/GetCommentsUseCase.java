package com.louiekury.comment.application.port.in.query;

import com.louiekury.comment.application.port.in.dto.GetCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import java.util.UUID;
import org.springframework.data.domain.Page;

public interface GetCommentsUseCase {

    GetCommentResponseDto getComment(UUID commentUuid, UUID viewerUuid);

    Page<GetCommentResponseDto> getTopLevelComments(UUID postUuid, GetCommentRequestDto getCommentRequestDto);

    Page<GetCommentResponseDto> getReplies(UUID parentCommentUuid, GetCommentRequestDto getCommentRequestDto);
}
