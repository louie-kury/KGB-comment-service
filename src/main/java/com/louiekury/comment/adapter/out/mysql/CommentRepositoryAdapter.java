package com.louiekury.comment.adapter.out.mysql;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import com.louiekury.comment.adapter.out.mysql.mapper.CommentEntityMapper;
import com.louiekury.comment.adapter.out.mysql.repository.CommentReadRepository;
import com.louiekury.comment.adapter.out.mysql.repository.CommentRepository;
import com.louiekury.comment.adapter.out.mysql.repository.PostRepository;
import com.louiekury.comment.application.port.out.CommentRepositoryPort;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import com.louiekury.comment.domain.model.CommentDomain;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.stereotype.Repository;

@Repository
public class CommentRepositoryAdapter implements CommentRepositoryPort {

    private final CommentRepository commentRepository;
    private final CommentReadRepository commentReadRepository;
    private final PostRepository postRepository;
    private final CommentEntityMapper commentEntityMapper;

    public CommentRepositoryAdapter(CommentRepository commentRepository,
                                    CommentReadRepository commentReadRepository, PostRepository postRepository,
                                    CommentEntityMapper commentEntityMapper) {
        this.commentRepository = commentRepository;
        this.commentReadRepository = commentReadRepository;
        this.postRepository = postRepository;
        this.commentEntityMapper = commentEntityMapper;
    }

    @Override
    public void lockPostForCreation(UUID postUuid) {
        postRepository.findByUuidAndDeletedAtIsNull(postUuid)
                .orElseThrow(() -> new CommentException(Reason.NOT_FOUND, "게시글을 찾을 수 없습니다."));
    }

    @Override
    public CommentDomain getParentForReply(UUID parentCommentUuid) {
        return commentRepository.findByUuid(parentCommentUuid)
                .map(commentEntityMapper::toCommentDomain)
                .orElseThrow(() -> new CommentException(Reason.NOT_FOUND, "부모 댓글을 찾을 수 없습니다."));
    }

    @Override
    public void insert(CommentDomain commentDomain) {
        commentRepository.save(commentEntityMapper.toCommentEntity(commentDomain));
    }

    @Override
    public void changeOwnedComment(UUID commentUuid, UUID authorUuid, Consumer<CommentDomain> change) {
        // 답글 작성과 같은 순서로 원글과 댓글을 잠근다.
        postRepository.findForOwnedComment(commentUuid, authorUuid).orElseThrow(this::commentNotFound);
        CommentEntity commentEntity = commentRepository.findByUuidAndAuthorUuidAndDeletedAtIsNull(commentUuid, authorUuid)
                .orElseThrow(this::commentNotFound);
        CommentDomain commentDomain = commentEntityMapper.toCommentDomain(commentEntity);
        change.accept(commentDomain);
        commentEntity.applyChanges(commentDomain.getContent(), commentDomain.getUpdatedAt(), commentDomain.getDeletedAt());
    }

    @Override
    public boolean hasVisibleReplies(UUID commentUuid) {
        return commentReadRepository.hasVisibleReplies(commentUuid);
    }

    private CommentException commentNotFound() {
        return new CommentException(Reason.NOT_FOUND, "댓글을 찾을 수 없습니다.");
    }
}
