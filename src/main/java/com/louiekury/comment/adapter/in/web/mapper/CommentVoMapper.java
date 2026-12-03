package com.louiekury.comment.adapter.in.web.mapper;

import com.louiekury.comment.adapter.in.web.vo.CreateCommentRequestVo;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CommentVoMapper {

    public CreateCommentRequestDto toCreateCommentDto(UUID postUuid, CreateCommentRequestVo requestVo) {
        return CreateCommentRequestDto.builder()
                .postUuid(postUuid)
                .uuid(requestVo.getUuid())
                .parentCommentUuid(requestVo.getParentCommentUuid())
                .authorUuid(requestVo.getAuthorUuid())
                .depth(requestVo.getDepth())
                .content(requestVo.getContent())
                .build();
    }

}
