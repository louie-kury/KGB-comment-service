package com.louiekury.comment.adapter.in.kafka;

import com.louiekury.comment.application.port.out.CommentAuthorProfile;
import com.louiekury.comment.application.port.out.CommentAuthorProfilePort;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class MemberProfileListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(MemberProfileListener.class);
    private final ObjectMapper objectMapper;
    private final CommentAuthorProfilePort commentAuthorProfilePort;

    public MemberProfileListener(ObjectMapper objectMapper, CommentAuthorProfilePort commentAuthorProfilePort) {
        this.objectMapper = objectMapper;
        this.commentAuthorProfilePort = commentAuthorProfilePort;
    }

    @KafkaListener(id = "comment-author-profile-v1", topics = "member.profile.v1")
    public void consume(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            return;
        }
        UUID memberUuid;
        Instant occurredAt;
        CommentAuthorProfile profile;
        try {
            JsonNode event = objectMapper.readTree(record.value());
            String type = event.path("eventType").asString("");
            if ("member.profile.withdrawn".equals(type)) {
                profile = CommentAuthorProfile.HIDDEN;
            } else if ("member.profile.created".equals(type) || "member.profile.updated".equals(type)) {
                JsonNode payload = event.path("payload");
                String nickname = payload.path("nickname").asString("");
                if (nickname.isBlank() || nickname.codePointCount(0, nickname.length()) > 50) {
                    throw new IllegalArgumentException("닉네임이 유효하지 않습니다.");
                }
                JsonNode media = payload.path("profileMediaId");
                UUID mediaId = media.isMissingNode() || media.isNull() ? null : uuid(media);
                profile = new CommentAuthorProfile(nickname, mediaId);
            } else {
                return;
            }
            memberUuid = uuid(event.path("aggregateUuid"));
            if (!memberUuid.toString().equalsIgnoreCase(record.key())) {
                throw new IllegalArgumentException("회원 UUID가 키와 다릅니다.");
            }
            occurredAt = Instant.parse(event.path("occurredAt").asString(""));
        } catch (JacksonException | IllegalArgumentException | DateTimeParseException exception) {
            LOGGER.warn("잘못된 회원 프로필 이벤트를 건너뜁니다. partition={}, offset={}",
                    record.partition(), record.offset());
            return;
        }
        // 저장 실패는 Kafka가 재시도하도록 전달한다.
        commentAuthorProfilePort.apply(memberUuid, occurredAt, profile);
    }

    private static UUID uuid(JsonNode node) {
        String value = node.asString("");
        UUID id = UUID.fromString(value);
        if (!id.toString().equalsIgnoreCase(value)) {
            throw new IllegalArgumentException("올바른 UUID가 아닙니다.");
        }
        return id;
    }
}
