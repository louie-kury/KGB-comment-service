package com.louiekury.comment.application.port.out;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CommentQueryPort {

    Page<CommentDetails> findTopLevelComments(UUID postUuid, UUID viewerUuid, Pageable pageable);

    Page<CommentDetails> findReplies(UUID parentCommentUuid, UUID viewerUuid, Pageable pageable);

    CommentDetails findDetail(UUID commentUuid, UUID viewerUuid);
}
