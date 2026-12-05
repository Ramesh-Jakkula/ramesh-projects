package com.social.postservice.outbox;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.common.events.PostEvent;
import com.social.common.events.SocialActionEvent;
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
    private final KafkaTemplate<String, PostEvent> postEventKafkaTemplate;
    private final KafkaTemplate<String, SocialActionEvent> socialActionEventKafkaTemplate;
    private final ObjectMapper objectMapper;

    public OutboxRelay(OutboxRepository outboxRepository,
                       KafkaTemplate<String, PostEvent> postEventKafkaTemplate,
                       KafkaTemplate<String, SocialActionEvent> socialActionEventKafkaTemplate,
                       ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.postEventKafkaTemplate = postEventKafkaTemplate;
        this.socialActionEventKafkaTemplate = socialActionEventKafkaTemplate;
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
            case "PostEvent" -> postEventKafkaTemplate.send(row.getTopic(), row.getEventKey(),
                            objectMapper.readValue(row.getPayload(), PostEvent.class))
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to relay outbox event {}: {}", row.getId(), ex.getMessage());
                        } else {
                            outboxRepository.markPublished(row.getId(), Instant.now());
                        }
                    });
            case "SocialActionEvent" -> socialActionEventKafkaTemplate.send(row.getTopic(), row.getEventKey(),
                            objectMapper.readValue(row.getPayload(), SocialActionEvent.class))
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
