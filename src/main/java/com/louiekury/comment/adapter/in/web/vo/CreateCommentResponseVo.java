package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public class CreateCommentResponseVo {

    private UUID uuid;
    private UUID parentCommentUuid;
    private UUID authorUuid;
    private Integer depth;
    private String content;

}
