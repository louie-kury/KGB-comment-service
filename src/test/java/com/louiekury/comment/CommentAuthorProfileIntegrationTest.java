package com.louiekury.comment;

import com.louiekury.comment.application.port.out.CommentAuthorProfile;
import com.louiekury.comment.application.port.out.CommentAuthorProfilePort;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.annotation.DirtiesContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@EnabledIfEnvironmentVariable(named = "COMMENT_TEST_REDIS_PORT", matches = "[0-9]+")
@SpringBootTest(properties = {
        "spring.data.redis.host=127.0.0.1", "spring.data.redis.port=${COMMENT_TEST_REDIS_PORT}",
        "spring.data.redis.password="
})
@EmbeddedKafka(partitions = 1, topics = "member.profile.v1")
@DirtiesContext
class CommentAuthorProfileIntegrationTest {
    @Autowired private KafkaTemplate<String, String> kafka;
    @Autowired private KafkaListenerEndpointRegistry listeners;
    @Autowired private CommentAuthorProfilePort profiles;

    @Test
    void appliesSnapshotsClearsPhotosAndNeverRestoresWithdrawnMembers() throws Exception {
        UUID id = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID photo = UUID.randomUUID();
        publish(id, "created", 1, "두부", photo);
        listeners.getListenerContainer("comment-author-profile-v1").start();
        expectProfile(id, "두부", photo);
        UUID replacement = UUID.randomUUID();
        publish(id, "updated", 3, "콩이", replacement);
        publish(id, "updated", 2, "이전", photo);
        publish(other, "created", 4, "루이", null);
        expectProfile(other, "루이", null);
        expectProfile(id, "콩이", replacement);
        publish(id, "updated", 5, "콩이", null);
        expectProfile(id, "콩이", null);
        publish(id, "withdrawn", 6, null, null);
        publish(id, "updated", 7, "재전송", photo);
        publish(other, "updated", 8, "쿠리", photo);
        expectProfile(other, "쿠리", photo);
        assertThat(profiles.findAll(List.of(other, id)).get(id)).isSameAs(CommentAuthorProfile.HIDDEN);
    }

    private void expectProfile(UUID id, String nickname, UUID mediaId) {
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            CommentAuthorProfile profile = profiles.findAll(List.of(id)).get(id);
            assertThat(profile).isNotNull();
            assertThat(profile.getNickname()).isEqualTo(nickname);
            assertThat(profile.getProfileMediaId()).isEqualTo(mediaId);
        });
    }

    private void publish(UUID id, String action, int second, String nickname, UUID mediaId) throws Exception {
        String payload = nickname == null ? "{}" : """
                {"nickname":"%s","profileMediaId":%s}
                """.formatted(nickname, mediaId == null ? "null" : "\"" + mediaId + "\"");
        String event = """
                {"eventId":"%s","eventType":"member.profile.%s","aggregateUuid":"%s",
                 "occurredAt":"2026-12-14T00:00:%02dZ","payload":%s}
                """.formatted(UUID.randomUUID(), action, id, second, payload);
        kafka.send("member.profile.v1", id.toString(), event).get(10, TimeUnit.SECONDS);
    }
}
