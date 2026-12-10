package com.louiekury.comment.adapter.out.mysql.mapper;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import com.louiekury.comment.domain.model.CommentDomain;
import org.springframework.stereotype.Component;

@Component
public class CommentEntityMapper {

    public CommentEntity toCommentEntity(CommentDomain commentDomain) {
        return new CommentEntity(commentDomain.getCommentUuid(), commentDomain.getPostUuid(),
                commentDomain.getParentCommentUuid(), commentDomain.getAuthorUuid(), commentDomain.getDepth(),
                commentDomain.getContent(), commentDomain.getCreatedAt());
    }

    public CommentDomain toCommentDomain(CommentEntity commentEntity) {
        return new CommentDomain(commentEntity.getUuid(), commentEntity.getPostUuid(),
                commentEntity.getParentCommentUuid(), commentEntity.getAuthorUuid(),
                commentEntity.getDepth(), commentEntity.getContent(), commentEntity.getCreatedAt(),
                commentEntity.getUpdatedAt(), commentEntity.getDeletedAt());
    }
}
