package com.louiekury.comment.application.port.out;

import com.louiekury.comment.domain.model.CommentDomain;

public class CommentDetails {

    private final CommentDomain commentDomain;
    private final long likeCount;
    private final long replyCount;
    private final Boolean likedByMe;
    private final String nickname;

    public CommentDetails(CommentDomain commentDomain, long likeCount, long replyCount, Boolean likedByMe,
                          String nickname) {
        this.commentDomain = commentDomain;
        this.likeCount = likeCount;
        this.replyCount = replyCount;
        this.likedByMe = likedByMe;
        this.nickname = nickname;
    }

    public String getNickname() {
        return nickname;
    }

    public CommentDomain getCommentDomain() {
        return commentDomain;
    }

    public long getLikeCount() {
        return likeCount;
    }

    public long getReplyCount() {
        return replyCount;
    }

    public Boolean getLikedByMe() {
        return likedByMe;
    }
}
