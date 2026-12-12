package com.louiekury.comment.adapter.in.web.controller;

import com.louiekury.comment.adapter.in.web.mapper.CommentVoMapper;
import com.louiekury.comment.adapter.in.web.security.GatewayCommentAuthor;
import com.louiekury.comment.adapter.in.web.vo.CommentPageResponseVo;
import com.louiekury.comment.adapter.in.web.vo.GetCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.GetCommentResponseVo;
import com.louiekury.comment.adapter.in.web.vo.UpdateCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentResponseVo;
import com.louiekury.comment.adapter.in.web.vo.CreateReplyRequestVo;
import com.louiekury.comment.adapter.in.web.vo.WriteCommentRequestVo;
import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.command.DeleteCommentUseCase;
import com.louiekury.comment.application.port.in.command.UpdateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.CreateCommentResponseDto;
import com.louiekury.comment.application.port.in.dto.GetCommentRequestDto;
import com.louiekury.comment.application.port.in.dto.GetCommentResponseDto;
import com.louiekury.comment.application.port.in.dto.UpdateCommentRequestDto;
import com.louiekury.comment.application.port.in.query.GetCommentsUseCase;
import com.louiekury.comment.common.response.BaseResponseEntity;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@RestController
@RequestMapping("/api")
public class CommentController {

    private final CreateCommentUseCase createCommentUseCase;
    private final UpdateCommentUseCase updateCommentUseCase;
    private final DeleteCommentUseCase deleteCommentUseCase;
    private final GetCommentsUseCase getCommentsUseCase;
    private final CommentVoMapper commentVoMapper;
    private final GatewayCommentAuthor gatewayCommentAuthor;

    public CommentController(CreateCommentUseCase createCommentUseCase, UpdateCommentUseCase updateCommentUseCase,
                             DeleteCommentUseCase deleteCommentUseCase, GetCommentsUseCase getCommentsUseCase,
                             CommentVoMapper commentVoMapper, GatewayCommentAuthor gatewayCommentAuthor) {
        this.getCommentsUseCase = getCommentsUseCase;
        this.createCommentUseCase = createCommentUseCase;
        this.updateCommentUseCase = updateCommentUseCase;
        this.deleteCommentUseCase = deleteCommentUseCase;
        this.commentVoMapper = commentVoMapper;
        this.gatewayCommentAuthor = gatewayCommentAuthor;
    }

    @PostMapping("/posts/{postUuid}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = @Content(
            mediaType = "application/json",
            schema = @Schema(oneOf = {CreateCommentRequestVo.class, CreateReplyRequestVo.class}),
            examples = {
                    @ExampleObject(name = "comment", summary = "일반 댓글", description = "댓글 본문만 입력하세요.", value = """
                            {"content": "일반 댓글입니다."}
                            """),
                    @ExampleObject(name = "reply", summary = "대댓글", description = "parentCommentUuid에는 답글을 달 댓글의 UUID를 입력하세요.",
                            value = """
                            {"content": "답글입니다.", "parentCommentUuid": "e7cc858f-3698-454b-80d9-1ad87ce4f166"}
                            """)
            }))
    public BaseResponseEntity<CreateCommentResponseVo> createComment(
            @PathVariable("postUuid") UUID postUuid,
            WebRequest webRequest,
            @Valid @RequestBody WriteCommentRequestVo writeCommentRequestVo) {
        UUID authorUuid = gatewayCommentAuthor.requireAuthorUuid(webRequest);
        CreateCommentRequestDto createCommentRequestDto = commentVoMapper.toCreateCommentDto(postUuid, authorUuid, writeCommentRequestVo);
        CreateCommentResponseDto createCommentResponseDto = createCommentUseCase.createComment(createCommentRequestDto);
        return BaseResponseEntity.created(commentVoMapper.toCreateCommentResponseVo(createCommentResponseDto),
                "댓글을 작성했습니다.");
    }

    @PatchMapping("/comments/{commentUuid}")
    public BaseResponseEntity<GetCommentResponseVo> updateComment(
            @PathVariable("commentUuid") UUID commentUuid, WebRequest webRequest,
            @RequestBody UpdateCommentRequestVo updateCommentRequestVo) {
        UUID authorUuid = gatewayCommentAuthor.requireAuthorUuid(webRequest);
        UpdateCommentRequestDto updateCommentRequestDto =
                commentVoMapper.toUpdateCommentRequestDto(commentUuid, authorUuid, updateCommentRequestVo);
        GetCommentResponseDto getCommentResponseDto = updateCommentUseCase.updateComment(updateCommentRequestDto);
        return BaseResponseEntity.ok(commentVoMapper.toGetCommentResponseVo(getCommentResponseDto), "댓글을 수정했습니다.");
    }

    @DeleteMapping("/comments/{commentUuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable("commentUuid") UUID commentUuid, WebRequest webRequest) {
        UUID authorUuid = gatewayCommentAuthor.requireAuthorUuid(webRequest);
        deleteCommentUseCase.deleteComment(commentUuid, authorUuid);
    }

    @GetMapping("/comments/{commentUuid}")
    public BaseResponseEntity<GetCommentResponseVo> getComment(
            @PathVariable("commentUuid") UUID commentUuid, WebRequest webRequest) {
        UUID viewerUuid = gatewayCommentAuthor.optionalAuthorUuid(webRequest);
        GetCommentResponseDto getCommentResponseDto = getCommentsUseCase.getComment(commentUuid, viewerUuid);
        return BaseResponseEntity.ok(commentVoMapper.toGetCommentResponseVo(getCommentResponseDto));
    }

    @GetMapping("/posts/{postUuid}/comments")
    public BaseResponseEntity<CommentPageResponseVo> getTopLevelComments(
            @PathVariable("postUuid") UUID postUuid, WebRequest webRequest,
            @ModelAttribute GetCommentRequestVo getCommentRequestVo) {
        UUID viewerUuid = gatewayCommentAuthor.optionalAuthorUuid(webRequest);
        GetCommentRequestDto getCommentRequestDto = commentVoMapper.toGetCommentRequestDto(getCommentRequestVo, viewerUuid);
        return BaseResponseEntity.ok(commentVoMapper.toCommentPageResponseVo(
                getCommentsUseCase.getTopLevelComments(postUuid, getCommentRequestDto)));
    }

    @GetMapping("/comments/{commentUuid}/replies")
    public BaseResponseEntity<CommentPageResponseVo> getReplies(
            @PathVariable("commentUuid") UUID parentCommentUuid, WebRequest webRequest,
            @ModelAttribute GetCommentRequestVo getCommentRequestVo) {
        UUID viewerUuid = gatewayCommentAuthor.optionalAuthorUuid(webRequest);
        GetCommentRequestDto getCommentRequestDto = commentVoMapper.toGetCommentRequestDto(getCommentRequestVo, viewerUuid);
        return BaseResponseEntity.ok(commentVoMapper.toCommentPageResponseVo(
                getCommentsUseCase.getReplies(parentCommentUuid, getCommentRequestDto)));
    }

}
