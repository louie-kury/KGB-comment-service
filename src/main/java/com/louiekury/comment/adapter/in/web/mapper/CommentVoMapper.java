package com.louiekury.comment.adapter.in.web.mapper;

import com.louiekury.comment.adapter.in.web.vo.CommentAuthorVo;
import com.louiekury.comment.adapter.in.web.vo.CreateReplyRequestVo;
import com.louiekury.comment.adapter.in.web.vo.WriteCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentResponseVo;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;
import com.louiekury.comment.adapter.in.web.vo.CommentPageResponseVo;
import com.louiekury.comment.adapter.in.web.vo.CommentLikeAcceptedResponseVo;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.adapter.in.web.vo.GetCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.GetCommentResponseVo;
import com.louiekury.comment.adapter.in.web.vo.UpdateCommentRequestVo;
import com.louiekury.comment.application.port.in.dto.GetCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import com.louiekury.comment.application.port.in.dto.UpdateCommentRequestDto;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class CommentVoMapper {

    private static final Pattern UUID_TEXT = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public CommentLikeCommand toCommentLikeCommand(UUID commentUuid, UUID actorUuid, String key, boolean liked) {
        if (key == null || !UUID_TEXT.matcher(key).matches()) {
            throw new CommentException(CommentException.Reason.VALIDATION_ERROR, "Idempotency-Key에 UUID가 필요합니다.");
        }
        return new CommentLikeCommand(UUID.fromString(key), commentUuid, actorUuid, liked);
    }

    public CommentLikeAcceptedResponseVo toCommentLikeAcceptedResponseVo(CommentLikeCommand commentLikeCommand) {
        return new CommentLikeAcceptedResponseVo(commentLikeCommand.getRequestUuid(), commentLikeCommand.isRequestedLiked());
    }

    public GetCommentRequestDto toGetCommentRequestDto(GetCommentRequestVo getCommentRequestVo, UUID viewerUuid) {
        return new GetCommentRequestDto(getCommentRequestVo.getPage(), getCommentRequestVo.getSize(),
                getCommentRequestVo.getSort(), viewerUuid);
    }

    public CommentPageResponseVo toCommentPageResponseVo(Page<GetCommentResponseDto> getCommentResponseDtoPage) {
        List<GetCommentResponseVo> getCommentResponseVoList =
                getCommentResponseDtoPage.map(this::toGetCommentResponseVo).getContent();
        return new CommentPageResponseVo(getCommentResponseVoList, getCommentResponseDtoPage.getNumber(),
                getCommentResponseDtoPage.getSize(), getCommentResponseDtoPage.getTotalElements(),
                getCommentResponseDtoPage.getTotalPages(), getCommentResponseDtoPage.hasNext());
    }

    public UpdateCommentRequestDto toUpdateCommentRequestDto(UUID commentUuid, UUID authorUuid,
                                                           UpdateCommentRequestVo updateCommentRequestVo) {
        return new UpdateCommentRequestDto(commentUuid, authorUuid, updateCommentRequestVo.getContent());
    }

    public GetCommentResponseVo toGetCommentResponseVo(GetCommentResponseDto getCommentResponseDto) {
        CommentAuthorVo author = getCommentResponseDto.getNickname() == null ? null
                : new CommentAuthorVo(getCommentResponseDto.getAuthorUuid(), getCommentResponseDto.getNickname(),
                        getCommentResponseDto.getProfileMediaId());
        return new GetCommentResponseVo(getCommentResponseDto.getCommentUuid(), getCommentResponseDto.getPostUuid(),
                getCommentResponseDto.getParentCommentUuid(), getCommentResponseDto.getDepth().intValue(),
                getCommentResponseDto.getAuthorUuid(), author, getCommentResponseDto.getContent(), getCommentResponseDto.isDeleted(),
                getCommentResponseDto.getLikeCount(), getCommentResponseDto.getReplyCount(), getCommentResponseDto.getLikedByMe(),
                getCommentResponseDto.getCreatedAt(), getCommentResponseDto.getUpdatedAt());
    }

    public CreateCommentRequestDto toCreateCommentDto(UUID postUuid, UUID authorUuid,
                                                     WriteCommentRequestVo writeCommentRequestVo) {
        UUID parentCommentUuid = writeCommentRequestVo instanceof CreateReplyRequestVo createReplyRequestVo
                ? createReplyRequestVo.getParentCommentUuid() : null;
        return new CreateCommentRequestDto(postUuid, parentCommentUuid, authorUuid, writeCommentRequestVo.getContent());
    }

    public CreateCommentResponseVo toCreateCommentResponseVo(CreateCommentResponseDto createCommentResponseDto) {
        return new CreateCommentResponseVo(createCommentResponseDto.getCommentUuid(), createCommentResponseDto.getPostUuid(),
                createCommentResponseDto.getParentCommentUuid(), createCommentResponseDto.getAuthorUuid(),
                createCommentResponseDto.getDepth(), createCommentResponseDto.getContent());
    }
}
