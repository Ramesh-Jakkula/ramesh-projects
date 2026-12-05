package com.social.common.events;

import java.time.Instant;
import java.util.UUID;

public record PostEvent(
        UUID eventId,
        Instant occurredAt,
        String type,
        UUID postId,
        UUID authorId,
        String contentPreview
) {
    public static PostEvent created(UUID postId, UUID authorId, String content, Instant at) {
        String preview = content != null && content.length() > 140 ? content.substring(0, 140) : content;
        return new PostEvent(UUID.randomUUID(), at, "POST_CREATED", postId, authorId, preview);
    }
}
