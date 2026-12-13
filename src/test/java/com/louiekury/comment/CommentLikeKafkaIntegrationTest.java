package com.louiekury.comment;

import com.louiekury.comment.adapter.out.kafka.CommentOutboxPublisher;
import com.louiekury.comment.application.port.in.command.ApplyCommentLikeBatchUseCase;
import com.louiekury.comment.application.port.in.command.CreateCommentUseCase;
import com.louiekury.comment.application.port.in.command.DeleteCommentUseCase;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.application.port.in.dto.CreateCommentRequestDto;
import jakarta.persistence.EntityManager;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.TimeoutException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {CommentLikeKafkaIntegrationTest.TOPIC, CommentLikeKafkaIntegrationTest.CONFIRMED})
@DirtiesContext
class CommentLikeKafkaIntegrationTest {

    static final String CONFIRMED = "comment.comment-like.v1";
    @Autowired private CommentOutboxPublisher commentOutboxPublisher;
    @Autowired private EmbeddedKafkaBroker embeddedKafkaBroker;
    @Autowired private ObjectMapper objectMapper;
    static final String TOPIC = "community.comment.like.v1";
    private static final String PATH = "/api/comments/{commentUuid}/like";
    private final UUID postUuid = UUID.randomUUID();
    private final UUID authorUuid = UUID.randomUUID();
    private final UUID actorUuid = UUID.randomUUID();

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private KafkaListenerEndpointRegistry kafkaListenerEndpointRegistry;
    @Autowired private CreateCommentUseCase createCommentUseCase;
    @Autowired private DeleteCommentUseCase deleteCommentUseCase;
    @Autowired private ApplyCommentLikeBatchUseCase applyCommentLikeBatchUseCase;
    @MockitoSpyBean(name = "kafkaTemplate") private KafkaTemplate<?, ?> kafkaTemplate;

    @BeforeEach
    void insertPost() {
        transactionTemplate.executeWithoutResult((TransactionStatus status) ->
                entityManager.createNativeQuery("insert into post (uuid, author_uuid) values (:uuid, :author)")
                        .setParameter("uuid", postUuid.toString()).setParameter("author", authorUuid.toString()).executeUpdate());
    }

    @Test
    void appliesAcceptedLikesAndUnlikesToRootsAndRepliesWithoutReplayingOldActions() throws Exception {
        UUID rootUuid = create(null);
        UUID replyUuid = create(rootUuid);
        UUID deletedUuid = create(rootUuid);
        UUID firstLikeUuid = UUID.randomUUID();
        UUID otherActorUuid = UUID.randomUUID();
        accept(put(PATH, rootUuid), actorUuid, firstLikeUuid, true);
        accept(put(PATH, rootUuid), actorUuid, firstLikeUuid, true);
        accept(put(PATH, rootUuid), actorUuid, UUID.randomUUID(), true);
        accept(put(PATH, rootUuid), otherActorUuid, firstLikeUuid, true);
        accept(put(PATH, replyUuid), actorUuid, firstLikeUuid, true);
        accept(put(PATH, deletedUuid), actorUuid, UUID.randomUUID(), true);
        deleteCommentUseCase.deleteComment(deletedUuid, authorUuid);
        assertCounts(rootUuid, 0);
        assertCounts(replyUuid, 0);

        kafkaListenerEndpointRegistry.getListenerContainer("comment-like-batch").start();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> {
            assertCounts(rootUuid, 2);
            assertCounts(replyUuid, 1);
        });
        mockMvc.perform(login(get("/api/comments/{uuid}/replies", rootUuid), actorUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].likedByMe").value(true))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(1));

        UUID cancelUuid = UUID.randomUUID();
        accept(delete(PATH, rootUuid), actorUuid, cancelUuid, false);
        accept(delete(PATH, rootUuid), actorUuid, cancelUuid, false);
        accept(delete(PATH, rootUuid), actorUuid, UUID.randomUUID(), false);
        accept(put(PATH, rootUuid), actorUuid, firstLikeUuid, true);
        accept(delete(PATH, replyUuid), actorUuid, UUID.randomUUID(), false);
        // The final reply receipt marks progress past every preceding record in this single-partition test.
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertCounts(replyUuid, 0));
        assertCounts(rootUuid, 1);
        assertCounts(deletedUuid, 0);
        assertThat(likeEvents(rootUuid)).hasSize(2);
        assertThat(likeEvents(deletedUuid)).isEmpty();
        List<String> payloadList = likeEvents(replyUuid);
        assertThat(payloadList).hasSize(1);
        String payload = payloadList.get(0);
        JsonNode jsonNode = objectMapper.readTree(payload);
        assertThat(jsonNode.path("aggregateUuid").asString()).isEqualTo(replyUuid.toString());
        assertThat(jsonNode.at("/payload/actorUuid").asString()).isEqualTo(actorUuid.toString());
        assertThat(jsonNode.at("/payload/authorUuid").asString()).isEqualTo(authorUuid.toString());
        assertThat(jsonNode.at("/payload/postUuid").asString()).isEqualTo(postUuid.toString());
        assertThat(UUID.fromString(jsonNode.path("eventId").asString())).isNotNull();
        doReturn(CompletableFuture.failedFuture(new TimeoutException("no acknowledgement")))
                .doCallRealMethod().when(kafkaTemplate).send(eq(CONFIRMED), any(), any());
        assertThatThrownBy(commentOutboxPublisher::publishLikes).isInstanceOf(IllegalStateException.class);
        assertThat(entityManager.createQuery("""
                select count(e) from CommentOutboxEntity e
                where e.eventType = 'comment.comment-like.confirmed' and e.publishedAt is not null
                """, Long.class).getSingleResult()).isZero();
        commentOutboxPublisher.publishLikes();
        commentOutboxPublisher.publishLikes();
        int total = entityManager.createQuery("select count(e) from CommentOutboxEntity e where e.eventType = 'comment.comment-like.confirmed' and e.publishedAt is not null", Long.class)
                .getSingleResult().intValue();
        Map<String, Object> consumerProperties = KafkaTestUtils.consumerProps(embeddedKafkaBroker, "confirmed-test", false);
        try (KafkaConsumer<String, String> kafkaConsumer = new KafkaConsumer<>(consumerProperties,
                new StringDeserializer(), new StringDeserializer())) {
            TopicPartition topicPartition = new TopicPartition(CONFIRMED, 0);
            kafkaConsumer.assign(List.of(topicPartition));
            kafkaConsumer.seek(topicPartition, 0L);
            ConsumerRecords<String, String> consumerRecords = KafkaTestUtils.getRecords(kafkaConsumer, Duration.ofSeconds(30), total);
            assertThat(consumerRecords.count()).isEqualTo(total);
            assertThat(consumerRecords).anyMatch((ConsumerRecord<String, String> consumerRecord) ->
                    replyUuid.toString().equals(consumerRecord.key()) && payload.equals(consumerRecord.value()));
        }
        assertThat(receipts(rootUuid, actorUuid)).isEqualTo(4);
        assertThat(receipts(deletedUuid, actorUuid)).isZero();
        mockMvc.perform(login(get("/api/posts/{uuid}/comments", postUuid).param("sort", "popular"), actorUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].likedByMe").value(false))
                .andExpect(jsonPath("$.data.content[0].likeCount").value(1));
        mockMvc.perform(login(get("/api/posts/{uuid}/comments", postUuid), otherActorUuid))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content[0].likedByMe").value(true));
    }

    @Test
    void rejectsAnonymousRequestsInvalidKeysAndDeletedTargetsBeforePublishing() throws Exception {
        UUID rootUuid = create(null);
        UUID replyUuid = create(rootUuid);
        String key = UUID.randomUUID().toString();
        mockMvc.perform(put(PATH, rootUuid).header("Idempotency-Key", key)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(PATH, replyUuid).header("Idempotency-Key", key))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(login(put(PATH, rootUuid), actorUuid)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        mockMvc.perform(login(delete(PATH, replyUuid), actorUuid).header("Idempotency-Key", "1-1-1-1-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(login(put(PATH, UUID.randomUUID()), actorUuid).header("Idempotency-Key", key))
                .andExpect(status().isNotFound());
        deleteCommentUseCase.deleteComment(rootUuid, authorUuid);
        mockMvc.perform(login(put(PATH, rootUuid), actorUuid).header("Idempotency-Key", key))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        transactionTemplate.executeWithoutResult((TransactionStatus status) ->
                entityManager.createNativeQuery("update post set deleted_at = current_timestamp where uuid = :uuid")
                        .setParameter("uuid", postUuid.toString()).executeUpdate());
        mockMvc.perform(login(delete(PATH, replyUuid), actorUuid).header("Idempotency-Key", key))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsServiceUnavailableWhenKafkaDoesNotAcknowledge() throws Exception {
        UUID rootUuid = create(null);
        doReturn(CompletableFuture.failedFuture(new TimeoutException("no acknowledgement")))
                .when(kafkaTemplate).send(eq(TOPIC), any(), any());
        mockMvc.perform(login(put(PATH, rootUuid), actorUuid).header("Idempotency-Key", UUID.randomUUID()))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));
        assertCounts(rootUuid, 0);
    }

    @Test
    void rollsBackMembershipCountAndReceiptsTogetherAndReplaysTheBatchOnce() {
        UUID rootUuid = create(null);
        CommentLikeCommand likeCommentLikeCommand = new CommentLikeCommand(UUID.randomUUID(), rootUuid, actorUuid, true);
        CommentLikeCommand unlikeCommentLikeCommand = new CommentLikeCommand(UUID.randomUUID(), rootUuid, actorUuid, false);
        List<CommentLikeCommand> commentLikeCommandList = List.of(likeCommentLikeCommand, unlikeCommentLikeCommand,
                likeCommentLikeCommand, new CommentLikeCommand(UUID.randomUUID(), rootUuid, authorUuid, true));
        transactionTemplate.executeWithoutResult((TransactionStatus transactionStatus) -> {
            applyCommentLikeBatchUseCase.apply(commentLikeCommandList);
            transactionStatus.setRollbackOnly();
        });
        assertCounts(rootUuid, 0);
        assertThat(likeEvents(rootUuid)).isEmpty();
        assertThat(receipts(rootUuid, actorUuid)).isZero();
        applyCommentLikeBatchUseCase.apply(commentLikeCommandList);
        applyCommentLikeBatchUseCase.apply(commentLikeCommandList);
        assertCounts(rootUuid, 1);
        assertThat(receipts(rootUuid, actorUuid)).isEqualTo(2);
        assertThat(receipts(rootUuid, authorUuid)).isOne();
        assertThat(likeEvents(rootUuid)).hasSize(1);
    }

    private List<String> likeEvents(UUID commentUuid) {
        return entityManager.createQuery("""
                select e.payload from CommentOutboxEntity e
                where e.eventType = 'comment.comment-like.confirmed' and e.aggregateUuid = :uuid
                """, String.class).setParameter("uuid", commentUuid).getResultList();
    }

    private UUID create(UUID parentCommentUuid) {
        return createCommentUseCase.createComment(new CreateCommentRequestDto(postUuid, parentCommentUuid, authorUuid,
                "좋아요 테스트")).getCommentUuid();
    }

    private void accept(MockHttpServletRequestBuilder request, UUID accountUuid, UUID requestUuid, boolean liked)
            throws Exception {
        mockMvc.perform(login(request, accountUuid).header("Idempotency-Key", requestUuid.toString()))
                .andExpect(status().isAccepted()).andExpect(jsonPath("$.data.requestUuid").value(requestUuid.toString()))
                .andExpect(jsonPath("$.data.requestedLiked").value(liked))
                .andExpect(jsonPath("$.data.likeCount").doesNotExist());
    }

    private MockHttpServletRequestBuilder login(MockHttpServletRequestBuilder request, UUID accountUuid) {
        return request.header("X-Account-Id", accountUuid.toString());
    }

    private void assertCounts(UUID commentUuid, long expected) {
        assertThat(entityManager.createQuery("select c.likeCount from CommentEntity c where c.uuid = :uuid", Long.class)
                .setParameter("uuid", commentUuid).getSingleResult()).isEqualTo(expected);
        assertThat(entityManager.createQuery(
                "select count(l) from CommentLikeEntity l where l.commentUuid = :uuid", Long.class)
                .setParameter("uuid", commentUuid).getSingleResult()).isEqualTo(expected);
    }

    private long receipts(UUID commentUuid, UUID accountUuid) {
        return entityManager.createQuery("""
                select count(r) from ReactionRequestEntity r where r.reactionRequestId.reactionKey = :key
                """, Long.class).setParameter("key", "comment:" + commentUuid + ":" + accountUuid).getSingleResult();
    }
}
