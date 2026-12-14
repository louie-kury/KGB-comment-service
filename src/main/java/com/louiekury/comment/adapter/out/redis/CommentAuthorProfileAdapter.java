package com.louiekury.comment.adapter.out.redis;

import com.louiekury.comment.application.port.out.CommentAuthorProfile;
import com.louiekury.comment.application.port.out.CommentAuthorProfilePort;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

@Repository
public class CommentAuthorProfileAdapter implements CommentAuthorProfilePort {
    private static final Logger LOGGER = LoggerFactory.getLogger(CommentAuthorProfileAdapter.class);
    private static final String PREFIX = "comment:author:v1:";
    // 탈퇴는 영구 보존하고 재전송된 과거 스냅샷으로 현재 사진을 덮어쓰지 않는다.
    private static final DefaultRedisScript<Long> APPLY = new DefaultRedisScript<>("""
            local value = redis.call('GET', KEYS[1])
            if value then
                local current = cjson.decode(value)
                local incoming = cjson.decode(ARGV[1])
                if current.withdrawn or (not incoming.withdrawn and current.time > incoming.time) then
                    return 0
                end
            end
            redis.call('SET', KEYS[1], ARGV[1])
            return 1
            """, Long.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public CommentAuthorProfileAdapter(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Override
    public void apply(UUID memberUuid, Instant occurredAt, CommentAuthorProfile profile) {
        ObjectNode snapshot = objectMapper.createObjectNode().put("time", occurredAt.toEpochMilli());
        if (profile.getNickname() == null) {
            snapshot.put("withdrawn", true);
        } else {
            snapshot.put("nickname", profile.getNickname());
            if (profile.getProfileMediaId() != null) {
                snapshot.put("mediaId", profile.getProfileMediaId().toString());
            }
        }
        redis.execute(APPLY, List.of(PREFIX + memberUuid), snapshot.toString());
    }

    @Override
    public Map<UUID, CommentAuthorProfile> findAll(List<UUID> memberUuids) {
        Map<UUID, CommentAuthorProfile> profiles = new HashMap<>();
        if (memberUuids.isEmpty()) {
            return profiles;
        }
        try {
            List<String> values = redis.opsForValue().multiGet(memberUuids.stream().map(id -> PREFIX + id).toList());
            for (int i = 0; i < memberUuids.size(); i++) {
                String value = values.get(i);
                if (value != null) {
                    profiles.put(memberUuids.get(i), readProfile(value));
                }
            }
        } catch (DataAccessException exception) {
            LOGGER.warn("댓글 작성자 프로필 저장소에 연결할 수 없습니다.");
            // 탈퇴 여부를 확인할 수 없으면 닉네임을 재사용하지 않는다.
            memberUuids.forEach(id -> profiles.put(id, CommentAuthorProfile.HIDDEN));
        }
        return profiles;
    }

    private CommentAuthorProfile readProfile(String value) {
        try {
            JsonNode snapshot = objectMapper.readTree(value);
            if (snapshot.path("withdrawn").asBoolean(false)) {
                return CommentAuthorProfile.HIDDEN;
            }
            UUID mediaId = snapshot.hasNonNull("mediaId") ? UUID.fromString(snapshot.get("mediaId").asString()) : null;
            return new CommentAuthorProfile(snapshot.path("nickname").asString(null), mediaId);
        } catch (JacksonException | IllegalArgumentException exception) {
            LOGGER.warn("댓글 작성자 프로필 형식을 확인할 수 없습니다.");
            return CommentAuthorProfile.HIDDEN;
        }
    }
}
