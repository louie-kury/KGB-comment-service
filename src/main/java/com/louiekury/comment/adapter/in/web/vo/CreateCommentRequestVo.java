package com.louiekury.comment.adapter.in.web.vo;

import lombok.Getter;

import java.util.UUID;

@Getter
public class CreateCommentRequestVo {

    private UUID uuid;
    private UUID parentCommentUuid;
    private UUID authorUuid;
    private Integer depth;
    private String content;

}