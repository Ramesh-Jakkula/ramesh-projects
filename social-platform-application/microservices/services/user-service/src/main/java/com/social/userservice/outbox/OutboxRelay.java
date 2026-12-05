package com.social.userservice.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.common.events.FollowEvent;
import com.social.common.events.UserEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository outboxRepository;
    private final KafkaTemplate<String, UserEvent> userEventKafkaTemplate;
    private final KafkaTemplate<String, FollowEvent> followEventKafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxRelay(OutboxRepository outboxRepository,
                       KafkaTemplate<String, UserEvent> userEventKafkaTemplate,
                       KafkaTemplate<String, FollowEvent> followEventKafkaTemplate,
                       ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.userEventKafkaTemplate = userEventKafkaTemplate;
        this.followEventKafkaTemplate = followEventKafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedDelay = 500)
    public void relay() {
        for (OutboxEvent row : outboxRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()) {
            try {
                send(row);
            } catch (JsonProcessingException ex) {
                log.error("Outbox row {} has an unserializable payload, dropping: {}", row.getId(), ex.getMessage());
                outboxRepository.markPublished(row.getId(), Instant.now());
            }
        }
    }

    private void send(OutboxEvent row) throws JsonProcessingException {
        switch (row.getPayloadType()) {
            case "UserEvent" -> userEventKafkaTemplate.send(row.getTopic(), row.getEventKey(),
                            objectMapper.readValue(row.getPayload(), UserEvent.class))
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to relay outbox event {}: {}", row.getId(), ex.getMessage());
                        } else {
                            outboxRepository.markPublished(row.getId(), Instant.now());
                        }
                    });
            case "FollowEvent" -> followEventKafkaTemplate.send(row.getTopic(), row.getEventKey(),
                            objectMapper.readValue(row.getPayload(), FollowEvent.class))
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to relay outbox event {}: {}", row.getId(), ex.getMessage());
                        } else {
                            outboxRepository.markPublished(row.getId(), Instant.now());
                        }
                    });
            default -> {
                log.error("Unknown outbox payload type {} on row {}, dropping", row.getPayloadType(), row.getId());
                outboxRepository.markPublished(row.getId(), Instant.now());
            }
        }
    }
}
