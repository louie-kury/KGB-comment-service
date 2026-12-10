package com.louiekury.comment.application.port.out;

import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;

public interface CommentLikePublisherPort {
    void publish(CommentLikeCommand commentLikeCommand);
}
