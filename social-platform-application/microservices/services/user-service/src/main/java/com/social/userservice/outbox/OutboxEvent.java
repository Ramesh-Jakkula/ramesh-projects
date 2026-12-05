package com.social.userservice.outbox;

import com.social.userservice.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * One pending (or published) Kafka event row in the transactional outbox.
 * Written in the same DB transaction as the business change, then relayed
 * by {@link OutboxRelay}. Auditing is inherited from BaseAuditableEntity.
 */
@Entity
@Table(name = "outbox_events")
@Getter
@Setter
public class OutboxEvent extends BaseAuditableEntity {

    @Column(name = "topic", nullable = false, length = 64)
    private String topic;

    @Column(name = "payload_type", nullable = false, length = 64)
    private String payloadType;

    @Column(name = "event_key", nullable = false, length = 64)
    private String eventKey;

    @Column(name = "payload", nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "published_at")
    private java.time.Instant publishedAt;
}
