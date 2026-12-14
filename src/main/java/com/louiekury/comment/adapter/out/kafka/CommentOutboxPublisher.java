package com.louiekury.comment.adapter.out.kafka;

import com.louiekury.comment.adapter.out.mysql.entity.CommentOutboxEntity;
import com.louiekury.comment.adapter.out.mysql.repository.CommentOutboxRepository;
import com.louiekury.comment.application.port.out.CommentCreatedEvent;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class CommentOutboxPublisher {

    private final CommentOutboxRepository commentOutboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private static final String LEGACY_TYPE = "COMMENT_CREATED";
    private final String legacyTopic;
    private final String topic;
    private final String likeTopic;

    public CommentOutboxPublisher(CommentOutboxRepository commentOutboxRepository,
                                         KafkaTemplate<String, String> kafkaTemplate,
                                         PlatformTransactionManager platformTransactionManager,
                                         @Value("${comment.created-topic}") String legacyTopic,
                                         @Value("${comment.created-v2-topic}") String topic,
                                         @Value("${comment.like-confirmed-topic}") String likeTopic) {
        this.likeTopic = likeTopic;
        this.commentOutboxRepository = commentOutboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.legacyTopic = legacyTopic;
        this.topic = topic;
        this.transactionTemplate = new TransactionTemplate(platformTransactionManager);
        this.transactionTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Scheduled(cron = "${comment.created-publish-cron:* * * * * *}")
    public void publishPending() {
        publish(List.of(LEGACY_TYPE, CommentCreatedEvent.TYPE), topic);
    }

    @Scheduled(cron = "${comment.like-confirmed-cron:* * * * * *}", zone = "UTC")
    public void publishLikes() {
        publish(List.of(CommentOutboxEntity.LIKE_TYPE), likeTopic);
    }

    private void publish(List<String> eventTypes, String destinationTopic) {
        for (int count = 0; count < 100; count++) {
            if (!Boolean.TRUE.equals(transactionTemplate.execute((TransactionStatus transactionStatus) ->
                    publishNext(eventTypes, destinationTopic)))) {
                return;
            }
        }
    }

    private boolean publishNext(List<String> eventTypes, String destinationTopic) {
        Optional<CommentOutboxEntity> commentOutboxEntityOptional =
                commentOutboxRepository.findFirstByEventTypeInAndPublishedAtIsNullOrderByIdAsc(
                        eventTypes);
        if (commentOutboxEntityOptional.isEmpty()) {
            return false;
        }
        CommentOutboxEntity commentOutboxEntity = commentOutboxEntityOptional.get();
        try {
            String destination = LEGACY_TYPE.equals(commentOutboxEntity.getEventType()) ? legacyTopic : destinationTopic;
            kafkaTemplate.send(destination, commentOutboxEntity.getAggregateUuid().toString(),
                    commentOutboxEntity.getPayload()).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("댓글 이벤트 전송이 중단되었습니다.", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("댓글 이벤트의 Kafka 기록을 확인하지 못했습니다.", exception);
        }
        commentOutboxEntity.markPublished();
        return true;
    }
}
