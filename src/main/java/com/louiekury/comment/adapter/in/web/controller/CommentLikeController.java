package com.louiekury.comment.adapter.in.web.controller;

import com.louiekury.comment.adapter.in.web.mapper.CommentVoMapper;
import com.louiekury.comment.adapter.in.web.security.GatewayCommentAuthor;
import com.louiekury.comment.adapter.in.web.vo.CommentLikeAcceptedResponseVo;
import com.louiekury.comment.application.port.in.command.RequestCommentLikeUseCase;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.common.response.BaseResponseEntity;
import io.swagger.v3.oas.annotations.Parameter;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;

@RestController
@RequestMapping("/api/comments/{commentUuid}/like")
@ResponseStatus(HttpStatus.ACCEPTED)
public class CommentLikeController {

    private final RequestCommentLikeUseCase requestCommentLikeUseCase;
    private final CommentVoMapper commentVoMapper;
    private final GatewayCommentAuthor gatewayCommentAuthor;

    public CommentLikeController(RequestCommentLikeUseCase requestCommentLikeUseCase, CommentVoMapper commentVoMapper,
                                 GatewayCommentAuthor gatewayCommentAuthor) {
        this.requestCommentLikeUseCase = requestCommentLikeUseCase;
        this.commentVoMapper = commentVoMapper;
        this.gatewayCommentAuthor = gatewayCommentAuthor;
    }

    @PutMapping
    public BaseResponseEntity<CommentLikeAcceptedResponseVo> like(@PathVariable UUID commentUuid, WebRequest webRequest,
            @Parameter(required = true) @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return request(commentUuid, webRequest, key, true);
    }

    @DeleteMapping
    public BaseResponseEntity<CommentLikeAcceptedResponseVo> unlike(@PathVariable UUID commentUuid, WebRequest webRequest,
            @Parameter(required = true) @RequestHeader(value = "Idempotency-Key", required = false) String key) {
        return request(commentUuid, webRequest, key, false);
    }

    private BaseResponseEntity<CommentLikeAcceptedResponseVo> request(UUID commentUuid, WebRequest webRequest,
                                                                      String key, boolean liked) {
        UUID actorUuid = gatewayCommentAuthor.requireAuthorUuid(webRequest);
        CommentLikeCommand commentLikeCommand = commentVoMapper.toCommentLikeCommand(commentUuid, actorUuid, key, liked);
        requestCommentLikeUseCase.request(commentLikeCommand);
        return new BaseResponseEntity<>(HttpStatus.ACCEPTED.value(), "좋아요 요청을 접수했습니다.",
                commentVoMapper.toCommentLikeAcceptedResponseVo(commentLikeCommand));
    }
}
