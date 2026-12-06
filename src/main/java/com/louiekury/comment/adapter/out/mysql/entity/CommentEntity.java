package com.louiekury.comment.adapter.out.mysql.entity;

import com.louiekury.comment.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Getter
@Entity
@Table(name = "post_comment")
// Lombok이 매개변수 없는 protected 생성자를 만든다. JPA는 조회한 데이터로 엔티티를 만들 때 이 생성자를 사용한다.
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CommentEntity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Getter(AccessLevel.NONE)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "uuid", nullable = false, unique = true, length = 36, updatable = false)
    private UUID uuid;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "post_uuid", nullable = false, length = 36)
    private UUID postUuid;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "parent_comment_uuid", length = 36)
    private UUID parentCommentUuid;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "author_uuid", nullable = false, length = 36)
    private UUID authorUuid;

    @Column(name = "depth", nullable = false)
    private Byte depth;

    @Column(name = "content", nullable = false, length = 2000)
    private String content;

    @Builder
    public CommentEntity(UUID postUuid, UUID parentCommentUuid, UUID authorUuid, Byte depth, String content) {
        this.uuid = UUID.randomUUID();
        this.postUuid = postUuid;
        this.parentCommentUuid = parentCommentUuid;
        this.authorUuid = authorUuid;
        this.depth = depth;
        this.content = content;
    }
}
