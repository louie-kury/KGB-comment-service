package com.louiekury.comment;

import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.TimeoutException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "comment.created-publish-cron=* * * * * *")
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {CommentCreatedKafkaIntegrationTest.TOPIC, CommentCreatedKafkaIntegrationTest.LEGACY_TOPIC})
@DirtiesContext
class CommentCreatedKafkaIntegrationTest {

    static final String TOPIC = "comment.post-comment.v2";
    static final String LEGACY_TOPIC = "community.comment-created.v1";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID postAuthorUuid = UUID.randomUUID();
    private final UUID rootAuthorUuid = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private CreateCommentUseCase createCommentUseCase;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EmbeddedKafkaBroker embeddedKafkaBroker;
    @MockitoSpyBean(name = "kafkaTemplate") private KafkaTemplate<?, ?> kafkaTemplate;

    @Test
    void publishesOnlyCommittedCommentsWithStablePayloadAndDirectParentIdentity() throws Exception {
        transactionTemplate.executeWithoutResult((TransactionStatus status) ->
                entityManager.createNativeQuery("insert into post (uuid, author_uuid) values (:post, :author)")
                        .setParameter("post", postUuid.toString()).setParameter("author", postAuthorUuid.toString())
                        .executeUpdate());
        transactionTemplate.executeWithoutResult((TransactionStatus status) -> {
            createCommentUseCase.createComment(new CreateCommentRequestDto(postUuid, null, rootAuthorUuid, "롤백"));
            status.setRollbackOnly();
        });
        assertThat(entityManager.createQuery("select count(e) from CommentCreatedOutboxEntity e where e.eventType = 'comment.post-comment.created'", Long.class)
                .getSingleResult()).isZero();

        AtomicReference<String> failedPayload = new AtomicReference<>();
        doAnswer((InvocationOnMock invocation) -> {
            String payload = invocation.getArgument(2, String.class);
            if (failedPayload.compareAndSet(null, payload)) {
                return CompletableFuture.failedFuture(new TimeoutException("no acknowledgement"));
            }
            return invocation.callRealMethod();
        }).when(kafkaTemplate).send(eq(TOPIC), any(), any());

        UUID replyAuthorUuid = UUID.randomUUID();
        UUID nestedAuthorUuid = UUID.randomUUID();
        Instant beforeCreation = Instant.now().truncatedTo(ChronoUnit.MICROS);
        UUID rootUuid = postComment(rootAuthorUuid, null);
        Instant afterCreation = Instant.now();
        UUID replyUuid = postComment(replyAuthorUuid, rootUuid);
        UUID nestedUuid = postComment(nestedAuthorUuid, replyUuid);

        TopicPartition topicPartition = new TopicPartition(TOPIC, 0);
        Map<String, Object> consumerProperties = KafkaTestUtils.consumerProps(embeddedKafkaBroker, "created-event-test", false);
        try (KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(consumerProperties,
                new StringDeserializer(), new StringDeserializer())) {
            kafkaConsumer.assign(List.of(topicPartition));
            kafkaConsumer.seek(topicPartition, 0L);
            ConsumerRecords<String, String> consumerRecords = KafkaTestUtils.getRecords(kafkaConsumer, Duration.ofSeconds(30), 3);
            assertThat(consumerRecords.count()).isEqualTo(3);
            Map<UUID, JsonNode> events = new HashMap<>();
            Set<UUID> eventIds = new HashSet<>();
            for (ConsumerRecord<String, String> consumerRecord : consumerRecords) {
                System.out.printf("Kafka sample key=%s value=%s%n", consumerRecord.key(), consumerRecord.value());
                JsonNode event = objectMapper.readTree(consumerRecord.value());
                assertThat(event.get("eventType").asString()).isEqualTo("comment.post-comment.created");
                assertThat(event.size()).isEqualTo(5);
                JsonNode payload = event.get("payload");
                assertThat(consumerRecord.key()).isEqualTo(event.get("aggregateUuid").asString());
                assertThat(consumerRecord.key()).isEqualTo(payload.get("commentUuid").asString());
                assertThat(payload.get("postUuid").asString()).isEqualTo(postUuid.toString());
                assertThat(Instant.parse(event.get("occurredAt").asString())).isBeforeOrEqualTo(Instant.now());
                eventIds.add(UUID.fromString(event.get("eventId").asString()));
                events.put(UUID.fromString(consumerRecord.key()), payload);
                if (consumerRecord.key().equals(rootUuid.toString())) {
                    Instant occurredAt = Instant.parse(event.get("occurredAt").asString());
                    assertThat(occurredAt).isBetween(beforeCreation, afterCreation);
                    LocalDateTime storedOccurredAt = entityManager.createQuery("""
                            select e.occurredAt from CommentCreatedOutboxEntity e where e.eventId = :eventId
                            """, LocalDateTime.class)
                            .setParameter("eventId", UUID.fromString(event.get("eventId").asString()))
                            .getSingleResult();
                    assertThat(storedOccurredAt.toInstant(ZoneOffset.UTC)).isEqualTo(occurredAt);
                    assertThat(event).isEqualTo(objectMapper.readTree(failedPayload.get()));
                }
            }
            assertThat(eventIds).hasSize(3);
            JsonNode root = events.get(rootUuid);
            assertThat(root.get("postAuthorUuid").asString()).isEqualTo(postAuthorUuid.toString());
            assertThat(root.get("commentAuthorUuid").asString()).isEqualTo(rootAuthorUuid.toString());
            assertThat(root.get("parentCommentUuid").isNull()).isTrue();
            assertThat(root.has("parentCommentAuthorUuid")).isFalse();
            assertReply(events.get(replyUuid), replyAuthorUuid, rootUuid, rootAuthorUuid);
            assertReply(events.get(nestedUuid), nestedAuthorUuid, replyUuid, replyAuthorUuid);
        }
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(entityManager.createQuery("""
                        select count(e) from CommentCreatedOutboxEntity e where e.publishedAt is not null and e.eventType = 'comment.post-comment.created'
                        """, Long.class).getSingleResult()).isEqualTo(3));
    }

    @Test
    void drainsPendingV1WithStoredPostKeyAndBody() {
        UUID eventId = UUID.randomUUID();
        String payload = objectMapper.writeValueAsString(Map.of("eventId", eventId, "eventType", "COMMENT_CREATED",
                "schemaVersion", 1, "postUuid", postUuid));
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) ->
                entityManager.createNativeQuery("""
                        insert into outbox (event_id, event_type, aggregate_uuid, payload, occurred_at)
                        values (:id, 'COMMENT_CREATED', :post, :payload format json, current_timestamp)
                        """).setParameter("id", eventId.toString()).setParameter("post", postUuid.toString())
                        .setParameter("payload", payload).executeUpdate());

        Map<String, Object> consumerProperties = KafkaTestUtils.consumerProps(embeddedKafkaBroker, "legacy-drain", false);
        try (KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(consumerProperties,
                new StringDeserializer(), new StringDeserializer())) {
            TopicPartition topicPartition = new TopicPartition(LEGACY_TOPIC, 0);
            kafkaConsumer.assign(List.of(topicPartition));
            kafkaConsumer.seek(topicPartition, 0L);
            ConsumerRecord<String, String> consumerRecord = KafkaTestUtils.getSingleRecord(kafkaConsumer,
                    LEGACY_TOPIC, Duration.ofSeconds(30));
            assertThat(consumerRecord.key()).isEqualTo(postUuid.toString());
            assertThat(objectMapper.readTree(consumerRecord.value())).isEqualTo(objectMapper.readTree(payload));
        }
    }

    private UUID postComment(UUID accountUuid, UUID parentCommentUuid) throws Exception {
        Map<String, String> body = new HashMap<>();
        body.put("content", "댓글 생성");
        if (parentCommentUuid != null) {
            body.put("parentCommentUuid", parentCommentUuid.toString());
        }
        byte[] response = mockMvc.perform(post("/api/posts/{postUuid}/comments", postUuid)
                        .header("X-Account-Id", accountUuid.toString()).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsByteArray();
        return UUID.fromString(objectMapper.readTree(response).get("data").get("commentUuid").asString());
    }

    private void assertReply(JsonNode event, UUID authorUuid, UUID parentUuid, UUID parentAuthorUuid) {
        assertThat(event.get("commentAuthorUuid").asString()).isEqualTo(authorUuid.toString());
        assertThat(event.get("parentCommentUuid").asString()).isEqualTo(parentUuid.toString());
        assertThat(event.get("parentCommentAuthorUuid").asString()).isEqualTo(parentAuthorUuid.toString());
        assertThat(event.has("postAuthorUuid")).isFalse();
    }
}
