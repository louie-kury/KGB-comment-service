package com.louiekury.comment.adapter.out.mysql;

import com.louiekury.comment.adapter.out.mysql.repository.CommentReadRepository;
import com.louiekury.comment.adapter.out.mysql.repository.PostRepository;
import com.louiekury.comment.application.port.out.CommentDetails;
import com.louiekury.comment.application.port.out.CommentQueryPort;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@Transactional(readOnly = true)
public class CommentQueryAdapter implements CommentQueryPort {

    private final CommentReadRepository commentReadRepository;
    private final PostRepository postRepository;

    public CommentQueryAdapter(CommentReadRepository commentReadRepository, PostRepository postRepository) {
        this.commentReadRepository = commentReadRepository;
        this.postRepository = postRepository;
    }

    @Override
    public Page<CommentDetails> findTopLevelComments(UUID postUuid, UUID viewerUuid, Pageable pageable) {
        return findPage(postUuid, null, viewerUuid, pageable);
    }

    @Override
    public Page<CommentDetails> findReplies(UUID parentCommentUuid, UUID viewerUuid, Pageable pageable) {
        UUID postUuid = commentReadRepository.findVisibleParentPostUuid(parentCommentUuid)
                .orElseThrow(() -> new CommentException(Reason.NOT_FOUND, "부모 댓글을 찾을 수 없습니다."));
        return findPage(postUuid, parentCommentUuid, viewerUuid, pageable);
    }

    @Override
    public CommentDetails findDetail(UUID commentUuid, UUID viewerUuid) {
        return commentReadRepository.findDetail(commentUuid, viewerUuid)
                .orElseThrow(() -> new CommentException(Reason.NOT_FOUND, "댓글을 찾을 수 없습니다."));
    }

    private Page<CommentDetails> findPage(UUID postUuid, UUID parentCommentUuid, UUID viewerUuid, Pageable pageable) {
        if (!postRepository.existsByUuidAndDeletedAtIsNull(postUuid)) {
            throw new CommentException(Reason.NOT_FOUND, "게시글을 찾을 수 없습니다.");
        }
        return commentReadRepository.findCommentPage(postUuid, parentCommentUuid, viewerUuid, pageable);
    }
}
