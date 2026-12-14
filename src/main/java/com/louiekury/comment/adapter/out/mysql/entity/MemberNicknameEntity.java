package com.louiekury.comment.adapter.out.mysql.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

// 게시글과 동일한 커뮤니티 닉네임을 읽기 전용으로 사용한다.
@Entity
@Immutable
@Table(name = "member_nickname")
public class MemberNicknameEntity {
    @Id
    @Column(name = "member_uuid", length = 36)
    private UUID memberUuid;

    @Column(nullable = false, length = 50)
    private String nickname;

    @Column(name = "profile_media_id", length = 36)
    private UUID profileMediaId;

    @Column(nullable = false)
    private boolean withdrawn;

    protected MemberNicknameEntity() {
    }
}
