package com.louiekury.comment.application.port.in.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Objects;
import java.util.UUID;

public class CommentLikeCommand {

    private final UUID requestUuid;
    private final UUID commentUuid;
    private final UUID actorUuid;
    private final boolean requestedLiked;

    @JsonCreator
    public CommentLikeCommand(@JsonProperty("requestUuid") UUID requestUuid,
                              @JsonProperty("commentUuid") UUID commentUuid,
                              @JsonProperty("actorUuid") UUID actorUuid,
                              @JsonProperty("requestedLiked") Boolean requestedLiked) {
        this.requestUuid = Objects.requireNonNull(requestUuid);
        this.commentUuid = Objects.requireNonNull(commentUuid);
        this.actorUuid = Objects.requireNonNull(actorUuid);
        this.requestedLiked = Objects.requireNonNull(requestedLiked);
    }

    public UUID getRequestUuid() { return requestUuid; }
    public UUID getCommentUuid() { return commentUuid; }
    public UUID getActorUuid() { return actorUuid; }
    public boolean isRequestedLiked() { return requestedLiked; }

    public String reactionKey() {
        return "comment:" + commentUuid + ":" + actorUuid;
    }
}
