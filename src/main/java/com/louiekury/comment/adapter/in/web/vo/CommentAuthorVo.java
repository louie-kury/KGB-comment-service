package com.louiekury.comment.adapter.in.web.vo;

import java.util.UUID;

public class CommentAuthorVo {
    private final UUID memberUuid;
    private final String nickname;
    private final ProfileMediaVo profileMedia;

    public CommentAuthorVo(UUID memberUuid, String nickname, UUID mediaId) {
        this.memberUuid = memberUuid;
        this.nickname = nickname;
        this.profileMedia = mediaId == null ? null : new ProfileMediaVo(mediaId);
    }

    public UUID getMemberUuid() {
        return memberUuid;
    }

    public String getNickname() {
        return nickname;
    }

    public ProfileMediaVo getProfileMedia() {
        return profileMedia;
    }

    public String getProfileImageUrl() {
        return profileMedia == null ? null : "/api/media/" + profileMedia.getMediaId();
    }

    public static class ProfileMediaVo {
        private final UUID mediaId;

        public ProfileMediaVo(UUID mediaId) {
            this.mediaId = mediaId;
        }

        public UUID getMediaId() {
            return mediaId;
        }
    }
}
