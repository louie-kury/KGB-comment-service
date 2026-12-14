package com.louiekury.comment.application.port.in.dto;

import com.louiekury.comment.application.port.out.CommentAuthorProfile;
import com.louiekury.comment.application.port.out.CommentDetails;
import com.louiekury.comment.domain.model.CommentDomain;
import java.time.LocalDateTime;
import java.util.UUID;

public class GetCommentResponseDto {
    private final UUID commentUuid;
    private final UUID postUuid;
    private final UUID parentCommentUuid;
    private final Byte depth;
    private final UUID authorUuid;
    private final String nickname;
    private final UUID profileMediaId;
    private final String content;
    private final boolean deleted;
    private final long likeCount;
    private final long replyCount;
    private final Boolean likedByMe;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public GetCommentResponseDto(CommentDetails commentDetails, CommentAuthorProfile profile) {
        CommentDomain commentDomain = commentDetails.getCommentDomain();
        this.commentUuid = commentDomain.getCommentUuid();
        this.postUuid = commentDomain.getPostUuid();
        this.parentCommentUuid = commentDomain.getParentCommentUuid();
        this.depth = commentDomain.getDepth();
        this.authorUuid = commentDomain.getVisibleAuthorUuid();
        // 이벤트가 없는 기존 회원만 커뮤니티 닉네임을 사용한다. 탈퇴 상태에는 적용하지 않는다.
        this.nickname = authorUuid == null ? null : profile == null ? commentDetails.getNickname() : profile.getNickname();
        this.profileMediaId = authorUuid == null || profile == null ? null : profile.getProfileMediaId();
        this.content = commentDomain.getVisibleContent();
        this.deleted = commentDomain.isDeleted();
        this.likeCount = commentDetails.getLikeCount();
        this.replyCount = commentDetails.getReplyCount();
        this.likedByMe = commentDetails.getLikedByMe();
        this.createdAt = commentDomain.getCreatedAt();
        this.updatedAt = commentDomain.getUpdatedAt();
    }

    public UUID getCommentUuid() {
        return commentUuid;
    }

    public UUID getPostUuid() {
        return postUuid;
    }

    public UUID getParentCommentUuid() {
        return parentCommentUuid;
    }

    public Byte getDepth() {
        return depth;
    }

    public UUID getAuthorUuid() {
        return authorUuid;
    }

    public String getNickname() {
        return nickname;
    }

    public UUID getProfileMediaId() {
        return profileMediaId;
    }

    public String getContent() {
        return content;
    }

    public boolean isDeleted() {
        return deleted;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
