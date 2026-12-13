package com.louiekury.comment.adapter.out.mysql;

import com.louiekury.comment.adapter.out.mysql.entity.CommentEntity;
import com.louiekury.comment.adapter.out.mysql.entity.CommentLikeEntity;
import com.louiekury.comment.adapter.out.mysql.entity.CommentOutboxEntity;
import com.louiekury.comment.adapter.out.mysql.entity.ReactionRequestEntity;
import com.louiekury.comment.adapter.out.mysql.entity.ReactionRequestId;
import com.louiekury.comment.adapter.out.mysql.repository.CommentReadRepository;
import com.louiekury.comment.adapter.out.mysql.repository.CommentRepository;
import com.louiekury.comment.adapter.out.mysql.repository.PostRepository;
import com.louiekury.comment.application.port.in.dto.CommentLikeCommand;
import com.louiekury.comment.application.port.out.CommentLikeRepositoryPort;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Repository
public class CommentLikeRepositoryAdapter implements CommentLikeRepositoryPort {

    private final CommentReadRepository commentReadRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final ObjectMapper objectMapper;
    private final EntityManager entityManager;

    public CommentLikeRepositoryAdapter(CommentReadRepository commentReadRepository, PostRepository postRepository,
                                        CommentRepository commentRepository, EntityManager entityManager, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.commentReadRepository = commentReadRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isAccessible(UUID commentUuid) {
        return commentReadRepository.isActiveOnVisiblePost(commentUuid);
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void applyBatch(List<CommentLikeCommand> commentLikeCommandList) {
        // 서로 다른 파티션의 배치도 같은 순서로 댓글을 잠근다. 한 댓글 안에서는 Kafka 순서를 유지한다.
        Map<UUID, List<CommentLikeCommand>> commandsByComment = new TreeMap<>();
        for (CommentLikeCommand commentLikeCommand : commentLikeCommandList) {
            commandsByComment.computeIfAbsent(commentLikeCommand.getCommentUuid(), (UUID uuid) -> new ArrayList<>())
                    .add(commentLikeCommand);
        }
        UUID batchUuid = UUID.randomUUID();
        for (Map.Entry<UUID, List<CommentLikeCommand>> entry : commandsByComment.entrySet()) {
            UUID commentUuid = entry.getKey();
            if (postRepository.findForCommentLike(commentUuid).isPresent()) {
                Optional<CommentEntity> commentEntityOptional = commentRepository.findByUuidAndDeletedAtIsNull(commentUuid);
                commentEntityOptional.ifPresent((CommentEntity commentEntity) ->
                        applyToComment(commentEntity, entry.getValue(), batchUuid));
            }
        }
    }

    private void applyToComment(CommentEntity commentEntity, List<CommentLikeCommand> commentLikeCommandList, UUID batchUuid) {
        Map<ReactionRequestId, CommentLikeCommand> newCommands = new LinkedHashMap<>();
        for (CommentLikeCommand commentLikeCommand : commentLikeCommandList) {
            ReactionRequestId reactionRequestId = new ReactionRequestId(commentLikeCommand.reactionKey(),
                    commentLikeCommand.getRequestUuid().toString());
            newCommands.putIfAbsent(reactionRequestId, commentLikeCommand);
        }
        List<ReactionRequestId> reactionRequestIdList = entityManager.createQuery("""
                select r.reactionRequestId from ReactionRequestEntity r where r.reactionRequestId in :requests
                """, ReactionRequestId.class).setParameter("requests", newCommands.keySet()).getResultList();
        newCommands.keySet().removeAll(reactionRequestIdList);
        if (newCommands.isEmpty()) {
            return;
        }
        Map<UUID, Boolean> targetByActor = new LinkedHashMap<>();
        newCommands.forEach((ReactionRequestId reactionRequestId, CommentLikeCommand commentLikeCommand) -> {
            entityManager.persist(new ReactionRequestEntity(reactionRequestId, batchUuid));
            targetByActor.put(commentLikeCommand.getActorUuid(), commentLikeCommand.isRequestedLiked());
        });

        UUID commentUuid = commentEntity.getUuid();
        List<CommentLikeEntity> commentLikeEntityList = entityManager.createQuery("""
                select l from CommentLikeEntity l where l.commentUuid = :commentUuid and l.actorUuid in :actors
                """, CommentLikeEntity.class).setParameter("commentUuid", commentUuid)
                .setParameter("actors", targetByActor.keySet()).getResultList();
        Map<UUID, CommentLikeEntity> likesByActor = new HashMap<>();
        for (CommentLikeEntity commentLikeEntity : commentLikeEntityList) {
            likesByActor.put(commentLikeEntity.getActorUuid(), commentLikeEntity);
        }
        int delta = 0;
        for (Map.Entry<UUID, Boolean> entry : targetByActor.entrySet()) {
            CommentLikeEntity commentLikeEntity = likesByActor.get(entry.getKey());
            if (entry.getValue() && commentLikeEntity == null) {
                entityManager.persist(new CommentLikeEntity(commentUuid, entry.getKey()));
                entityManager.persist(new CommentOutboxEntity(commentEntity, entry.getKey(), objectMapper));
                delta++;
            } else if (!entry.getValue() && commentLikeEntity != null) {
                entityManager.remove(commentLikeEntity);
                delta--;
            }
        }
        commentEntity.adjustLikeCount(delta);
    }
}
