CREATE TABLE notifications (
    id          BINARY(16) NOT NULL,
    recipient_id BINARY(16) NOT NULL,
    actor_id    BINARY(16) NULL,
    type        VARCHAR(30)  NOT NULL,
    post_id     BINARY(16) NULL,
    comment_id  BINARY(16) NULL,
    message     VARCHAR(500) NOT NULL,
    read_at     TIMESTAMP(6) NULL,
    created_at  TIMESTAMP(6) NOT NULL,
    updated_at  TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_notifications_recipient (recipient_id, created_at DESC),
    KEY idx_notifications_unread (recipient_id, read_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
