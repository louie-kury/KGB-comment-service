CREATE TABLE member_nickname (
    member_uuid CHAR(36) PRIMARY KEY,
    nickname VARCHAR(50) NOT NULL,
    profile_media_id CHAR(36) NULL,
    withdrawn BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE post (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid CHAR(36) NOT NULL UNIQUE,
    author_uuid CHAR(36) NOT NULL,
    deleted_at TIMESTAMP NULL
);

CREATE TABLE outbox (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    event_id CHAR(36) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    aggregate_uuid CHAR(36) NOT NULL,
    payload JSON NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6) NULL
);

CREATE TABLE post_comment (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    uuid CHAR(36) NOT NULL UNIQUE,
    post_uuid CHAR(36) NOT NULL REFERENCES post(uuid),
    parent_comment_uuid CHAR(36) NULL REFERENCES post_comment(uuid),
    author_uuid CHAR(36) NOT NULL,
    author_profile JSON NULL,
    creation_hash CHAR(64) NULL,
    depth TINYINT NOT NULL,
    content VARCHAR(2000) NOT NULL,
    like_count BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NULL,
    deleted_at TIMESTAMP NULL
);

CREATE TABLE comment_like (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    comment_uuid CHAR(36) NOT NULL REFERENCES post_comment(uuid),
    actor_uuid CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (comment_uuid, actor_uuid)
);

CREATE TABLE reaction_request (
    reaction_key VARCHAR(128) NOT NULL,
    request_id VARCHAR(128) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    PRIMARY KEY (reaction_key, request_id)
);
