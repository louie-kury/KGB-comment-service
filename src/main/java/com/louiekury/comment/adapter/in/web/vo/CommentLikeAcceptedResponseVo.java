package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public class CommentLikeAcceptedResponseVo {

    private final UUID requestUuid;
    private final boolean requestedLiked;

    public CommentLikeAcceptedResponseVo(UUID requestUuid, boolean requestedLiked) {
        this.requestUuid = requestUuid;
        this.requestedLiked = requestedLiked;
    }

    public UUID getRequestUuid() { return requestUuid; }
    public boolean isRequestedLiked() { return requestedLiked; }
}
