package com.social.common.events;

import java.time.Instant;
import java.util.UUID;

public record UserEvent(
        UUID eventId,
        Instant occurredAt,
        String type,
        UUID userId,
        String username
) {
    public static UserEvent created(UUID userId, String username, Instant at) {
        return new UserEvent(UUID.randomUUID(), at, "USER_CREATED", userId, username);
    }
}
