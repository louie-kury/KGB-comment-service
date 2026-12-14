package com.louiekury.comment.application.port.out;

import java.util.UUID;

public class CommentAuthorProfile {
    public static final CommentAuthorProfile HIDDEN = new CommentAuthorProfile(null, null);

    private final String nickname;
    private final UUID profileMediaId;

    public CommentAuthorProfile(String nickname, UUID profileMediaId) {
        this.nickname = nickname;
        this.profileMediaId = profileMediaId;
    }

    public String getNickname() {
        return nickname;
    }

    public UUID getProfileMediaId() {
        return profileMediaId;
    }
}
