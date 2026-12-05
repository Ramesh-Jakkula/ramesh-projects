CREATE TABLE outbox_events (
    id           BINARY(16) NOT NULL,
    topic        VARCHAR(64)  NOT NULL,
    payload_type VARCHAR(64)  NOT NULL,
    event_key    VARCHAR(64)  NOT NULL,
    payload      LONGTEXT     NOT NULL,
    created_at   TIMESTAMP(6) NOT NULL,
    updated_at   TIMESTAMP(6) NOT NULL,
    published_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    KEY idx_outbox_pending (published_at, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
