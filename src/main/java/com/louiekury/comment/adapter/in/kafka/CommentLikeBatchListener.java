package com.louiekury.comment.adapter.in.kafka;

import com.louiekury.comment.application.port.in.command.ApplyCommentLikeBatchUseCase;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import java.util.ArrayList;
import java.util.List;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
public class CommentLikeBatchListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(CommentLikeBatchListener.class);
    private final ObjectMapper objectMapper;
    private final ApplyCommentLikeBatchUseCase applyCommentLikeBatchUseCase;

    public CommentLikeBatchListener(ObjectMapper objectMapper, ApplyCommentLikeBatchUseCase applyCommentLikeBatchUseCase) {
        this.objectMapper = objectMapper;
        this.applyCommentLikeBatchUseCase = applyCommentLikeBatchUseCase;
    }

    @KafkaListener(id = "comment-like-batch", topics = "${comment.like-topic}", batch = "true")
    public void consume(List<ConsumerRecord<String, String>> consumerRecordList) {
        List<CommentLikeCommand> commentLikeCommandList = new ArrayList<>(consumerRecordList.size());
        for (ConsumerRecord<String, String> consumerRecord : consumerRecordList) {
            try {
                CommentLikeCommand commentLikeCommand = consumerRecord.value() == null ? null
                        : objectMapper.readValue(consumerRecord.value(), CommentLikeCommand.class);
                if (commentLikeCommand != null && commentLikeCommand.reactionKey().equals(consumerRecord.key())) {
                    commentLikeCommandList.add(commentLikeCommand);
                    continue;
                }
            } catch (JacksonException exception) {
                // 이 레코드는 다시 읽어도 복구할 수 없다. DB 장애는 아래 트랜잭션에서 호출자에게 전달한다.
            }
            LOGGER.error("잘못된 댓글 좋아요 이벤트를 건너뜁니다. partition={}, offset={}",
                    consumerRecord.partition(), consumerRecord.offset());
        }
        if (!commentLikeCommandList.isEmpty()) {
            applyCommentLikeBatchUseCase.apply(commentLikeCommandList);
        }
    }
}
