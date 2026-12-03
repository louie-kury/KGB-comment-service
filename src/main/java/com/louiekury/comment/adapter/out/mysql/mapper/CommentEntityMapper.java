package com.louiekury.comment.adapter.out.mysql.mapper;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import org.springframework.stereotype.Component;

@Component
public class CommentEntityMapper {

    public CommentEntity toCommentEntity(CreateCommentRequestDto request) {
        Integer depth = request.getDepth();
        if (depth == null || depth < 0 || depth > Byte.MAX_VALUE) {
            throw new IllegalArgumentException("댓글 깊이는 0 이상 127 이하여야 합니다.");
        }

        return CommentEntity.builder()
                .postUuid(request.getPostUuid())
                .parentCommentUuid(request.getParentCommentUuid())
                .authorUuid(request.getAuthorUuid())
                .depth(depth.byteValue())
                .content(request.getContent())
                .build();
    }
}
