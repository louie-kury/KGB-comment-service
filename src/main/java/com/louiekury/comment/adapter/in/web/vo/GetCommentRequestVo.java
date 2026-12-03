package com.louiekury.comment.adapter.in.web.vo;

import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class GetCommentRequestVo {

    private UUID postUuid;
    private Long page;
    private Integer size;

}
