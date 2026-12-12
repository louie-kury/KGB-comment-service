package com.louiekury.comment.application.service.query;

import com.louiekury.comment.application.port.in.dto.GetCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import com.louiekury.comment.application.port.in.query.GetCommentsUseCase;
import com.louiekury.comment.application.port.out.CommentQueryPort;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class CommentQueryService implements GetCommentsUseCase {

    private static final Sort LATEST = Sort.by(Sort.Direction.DESC, "createdAt", "id");
    private static final Sort POPULAR = Sort.by(Sort.Direction.DESC, "likeCount").and(LATEST);

    private final CommentQueryPort commentQueryPort;

    public CommentQueryService(CommentQueryPort commentQueryPort) {
        this.commentQueryPort = commentQueryPort;
    }

    @Override
    public Page<GetCommentResponseDto> getTopLevelComments(UUID postUuid, GetCommentRequestDto getCommentRequestDto) {
        String order = getCommentRequestDto.getSort();
        Sort sort;
        if (order == null || "popular".equals(order)) {
            sort = POPULAR;
        } else if ("latest".equals(order)) {
            sort = LATEST;
        } else {
            throw new CommentException(Reason.INVALID_FILTER, "sort는 popular 또는 latest여야 합니다.");
        }
        return commentQueryPort.findTopLevelComments(postUuid, getCommentRequestDto.getViewerUuid(),
                pageRequest(getCommentRequestDto, sort)).map(GetCommentResponseDto::new);
    }

    @Override
    public Page<GetCommentResponseDto> getReplies(UUID parentCommentUuid, GetCommentRequestDto getCommentRequestDto) {
        String order = getCommentRequestDto.getSort();
        if (order != null && !"latest".equals(order)) {
            throw new CommentException(Reason.INVALID_FILTER, "답글은 최신순으로만 조회할 수 있습니다.");
        }
        return commentQueryPort.findReplies(parentCommentUuid, getCommentRequestDto.getViewerUuid(),
                pageRequest(getCommentRequestDto, LATEST)).map(GetCommentResponseDto::new);
    }

    @Override
    public GetCommentResponseDto getComment(UUID commentUuid, UUID viewerUuid) {
        return new GetCommentResponseDto(commentQueryPort.findDetail(commentUuid, viewerUuid));
    }

    private PageRequest pageRequest(GetCommentRequestDto getCommentRequestDto, Sort sort) {
        int page = getCommentRequestDto.getPage();
        int size = getCommentRequestDto.getSize();
        if (page < 0 || size < 1 || size > 100 || (long) page * size > Integer.MAX_VALUE) {
            throw new CommentException(Reason.INVALID_FILTER, "페이지 범위를 확인해 주세요. size는 1~100이어야 합니다.");
        }
        return PageRequest.of(page, size, sort);
    }
}
