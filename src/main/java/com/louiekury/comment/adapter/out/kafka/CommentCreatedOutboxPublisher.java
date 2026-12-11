package com.louiekury.comment.adapter.out.kafka;

import com.louiekury.comment.adapter.out.mysql.entity.CommentCreatedOutboxEntity;
import com.louiekury.comment.adapter.out.mysql.repository.CommentCreatedOutboxRepository;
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
public class CommentCreatedOutboxPublisher {

    private final CommentCreatedOutboxRepository commentCreatedOutboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final TransactionTemplate transactionTemplate;
    private static final String LEGACY_TYPE = "COMMENT_CREATED";
    private final String legacyTopic;
    private final String topic;

    public CommentCreatedOutboxPublisher(CommentCreatedOutboxRepository commentCreatedOutboxRepository,
                                         KafkaTemplate<String, String> kafkaTemplate,
                                         PlatformTransactionManager platformTransactionManager,
                                         @Value("${comment.created-topic}") String legacyTopic,
                                         @Value("${comment.created-v2-topic}") String topic) {
        this.commentCreatedOutboxRepository = commentCreatedOutboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.legacyTopic = legacyTopic;
        this.topic = topic;
        this.transactionTemplate = new TransactionTemplate(platformTransactionManager);
        this.transactionTemplate.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Scheduled(cron = "${comment.created-publish-cron:* * * * * *}")
    public void publishPending() {
        for (int count = 0; count < 100; count++) {
            if (!Boolean.TRUE.equals(transactionTemplate.execute((TransactionStatus status) -> publishNext()))) {
                return;
            }
        }
    }

    private boolean publishNext() {
        Optional<CommentCreatedOutboxEntity> commentCreatedOutboxEntityOptional =
                commentCreatedOutboxRepository.findFirstByEventTypeInAndPublishedAtIsNullOrderByIdAsc(
                        List.of(LEGACY_TYPE, CommentCreatedEvent.TYPE));
        if (commentCreatedOutboxEntityOptional.isEmpty()) {
            return false;
        }
        CommentCreatedOutboxEntity commentCreatedOutboxEntity = commentCreatedOutboxEntityOptional.get();
        try {
            String destination = LEGACY_TYPE.equals(commentCreatedOutboxEntity.getEventType()) ? legacyTopic : topic;
            kafkaTemplate.send(destination, commentCreatedOutboxEntity.getAggregateUuid().toString(),
                    commentCreatedOutboxEntity.getPayload()).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("댓글 생성 이벤트 전송이 중단되었습니다.", exception);
        } catch (ExecutionException | TimeoutException exception) {
            throw new IllegalStateException("댓글 생성 이벤트의 Kafka 기록을 확인하지 못했습니다.", exception);
        }
        commentCreatedOutboxEntity.markPublished();
        return true;
    }
}
