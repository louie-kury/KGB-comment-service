package com.louiekury.comment.domain.model;

import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentDomainTest {

    @Test
    void deletionHidesTheEditedCommentAndPreventsFurtherChanges() {
        UUID postUuid = UUID.randomUUID();
        UUID authorUuid = UUID.randomUUID();
        CommentContent commentContent = CommentContent.of("원문");
        CommentDomain commentDomain = CommentDomain.create(postUuid, authorUuid, commentContent, null);
        commentDomain.updateContent(CommentContent.forUpdate("수정한 본문"), false);
        LocalDateTime updatedAt = commentDomain.getUpdatedAt();
        commentDomain.delete();

        assertThat(commentDomain.getVisibleContent()).isNull();
        assertThat(commentDomain.getVisibleAuthorUuid()).isNull();
        assertThat(commentDomain.getContent()).isEqualTo("수정한 본문");
        assertThat(commentDomain.getUpdatedAt()).isEqualTo(updatedAt);
        assertThat(assertThrows(CommentException.class, () -> commentDomain.updateContent(commentContent, false))
                .getReason()).isEqualTo(Reason.NOT_FOUND);
        assertThat(assertThrows(CommentException.class, () ->
                CommentDomain.create(postUuid, authorUuid, commentContent, commentDomain)).getReason())
                .isEqualTo(Reason.NOT_FOUND);
    }
}
