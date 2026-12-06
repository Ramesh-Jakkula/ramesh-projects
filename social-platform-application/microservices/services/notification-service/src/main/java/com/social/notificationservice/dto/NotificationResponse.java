package com.social.notificationservice.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID recipientId,
        UUID actorId,
        String actorUsername,
        String type,
        UUID postId,
        UUID commentId,
        String message,
        boolean read,
        Instant createdAt
) {
}
