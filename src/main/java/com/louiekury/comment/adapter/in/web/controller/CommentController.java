package com.louiekury.comment.adapter.in.web.controller;

import com.louiekury.comment.adapter.in.web.vo.CreateCommentRequestVo;
import com.louiekury.comment.adapter.in.web.vo.CreateCommentResponseVo;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comment")
public class CommentController {

    @PostMapping
    public CreateCommentResponseVo createComment(@RequestBody CreateCommentRequestVo createCommentRequestVo) {
        return null;
    }

}
