package com.social.postservice.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.common.events.PostEvent;
import com.social.common.events.SocialActionEvent;
import com.social.common.events.Topics;
import com.social.postservice.outbox.OutboxEvent;
import com.social.postservice.outbox.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class PostEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PostEventPublisher.class);

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public PostEventPublisher(OutboxRepository outboxRepository, ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    public void publishPostCreated(UUID postId, UUID authorId, String content) {
        PostEvent event = PostEvent.created(postId, authorId, content, Instant.now());
        save(event.getClass().getSimpleName(), Topics.POSTS, postId.toString(), event);
    }

    public void publishPostLiked(UUID postId, UUID postAuthorId, UUID actorId, String actorUsername) {
        SocialActionEvent event = SocialActionEvent.liked(postId, postAuthorId, actorId, actorUsername, Instant.now());
        save(event.getClass().getSimpleName(), Topics.SOCIAL_ACTIONS, postId.toString(), event);
    }

    public void publishPostCommented(UUID postId, UUID postAuthorId, UUID actorId, String actorUsername,
                                     UUID commentId, String content) {
        SocialActionEvent event = SocialActionEvent.commented(postId, postAuthorId, actorId, actorUsername,
                commentId, content, Instant.now());
        save(event.getClass().getSimpleName(), Topics.SOCIAL_ACTIONS, commentId.toString(), event);
    }

    private void save(String payloadType, String topic, String eventKey, Object event) {
        try {
            OutboxEvent row = new OutboxEvent();
            row.setTopic(topic);
            row.setPayloadType(payloadType);
            row.setEventKey(eventKey);
            row.setPayload(objectMapper.writeValueAsString(event));
            outboxRepository.save(row);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialize outbox event", ex);
        }
    }
}
