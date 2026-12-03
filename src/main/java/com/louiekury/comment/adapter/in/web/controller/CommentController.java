package com.louiekury.comment.adapter.in.web.controller;

import com.louiekury.comment.adapter.in.web.vo.CreateCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentResponseVo;
import com.louiekury.comment.adapter.in.web.vo.CommentPageResponseVo;
import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import com.louiekury.comment.common.response.BaseResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "댓글, 대댓글 등록")
@RestController
@RequestMapping("/api/posts/{postUuid}/comments")
public class CommentController {

    private final CreateCommentUseCase createCommentUseCase;

    public CommentController(CreateCommentUseCase createCommentUseCase) {
        this.createCommentUseCase = createCommentUseCase;
    }

    @PostMapping
    public BaseResponseEntity<CreateCommentResponseVo> createComment(
            @PathVariable("postUuid") UUID postUuid,
            @RequestBody CreateCommentRequestVo createCommentRequestVo) {



        return null;
    }

    @GetMapping
    @SecurityRequirements
    public BaseResponseEntity<CommentPageResponseVo> getComment(
            @PathVariable("postUuid") UUID postUuid,
            @RequestParam("page") @Min(0) int page,
            @RequestParam("size") @Min(1) int size) {



        return null;
    }

}
