package com.social.userservice.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.common.events.FollowEvent;
import com.social.common.events.Topics;
import com.social.common.events.UserEvent;
import com.social.userservice.outbox.OutboxEvent;
import com.social.userservice.outbox.OutboxRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class UserEventPublisher {

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public UserEventPublisher(OutboxRepository outboxRepository, ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    public void publishUserCreated(UUID userId, String username) {
        UserEvent event = UserEvent.created(userId, username, Instant.now());
        save(event.getClass().getSimpleName(), Topics.USERS, userId.toString(), event);
    }

    public void publishFollow(UUID followerId, String followerUsername,
                              UUID followeeId, String followeeUsername, boolean unfollow) {
        FollowEvent event = unfollow
                ? FollowEvent.unfollowed(followerId, followerUsername, followeeId, followeeUsername, Instant.now())
                : FollowEvent.followed(followerId, followerUsername, followeeId, followeeUsername, Instant.now());
        save(event.getClass().getSimpleName(), Topics.USERS, followerId.toString(), event);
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
