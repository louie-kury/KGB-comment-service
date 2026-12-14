package com.louiekury.comment.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface CommentAuthorProfilePort {
    Map<UUID, CommentAuthorProfile> findAll(List<UUID> memberUuids);

    void apply(UUID memberUuid, Instant occurredAt, CommentAuthorProfile profile);
}
