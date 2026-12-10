package com.louiekury.comment.adapter.out.kafka;

import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.application.port.out.CommentLikePublisherPort;
import com.louiekury.comment.domain.exception.CommentException;
import com.louiekury.comment.domain.exception.CommentException.Reason;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class CommentLikePublisher implements CommentLikePublisherPort {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public CommentLikePublisher(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper,
                                @Value("${comment.like-topic}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Override
    public void publish(CommentLikeCommand commentLikeCommand) {
        String json = objectMapper.writeValueAsString(commentLikeCommand);
        try {
            kafkaTemplate.send(topic, commentLikeCommand.reactionKey(), json).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw unavailable(exception);
        } catch (ExecutionException | TimeoutException | RuntimeException exception) {
            throw unavailable(exception);
        }
    }

    private CommentException unavailable(Exception cause) {
        return new CommentException(Reason.SERVICE_UNAVAILABLE, "좋아요 요청의 접수를 확인하지 못했습니다.", cause);
    }
}
