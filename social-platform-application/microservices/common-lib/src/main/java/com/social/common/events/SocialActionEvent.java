package com.social.common.events;

import java.time.Instant;
import java.util.UUID;

public record SocialActionEvent(
        UUID eventId,
        Instant occurredAt,
        String type,
        UUID postId,
        UUID postAuthorId,
        UUID actorId,
        String actorUsername,
        UUID commentId,
        String contentPreview
) {
    public static SocialActionEvent liked(UUID postId, UUID postAuthorId, UUID actorId,
                                          String actorUsername, Instant at) {
        return new SocialActionEvent(UUID.randomUUID(), at, "POST_LIKED",
                postId, postAuthorId, actorId, actorUsername, null, null);
    }

    public static SocialActionEvent commented(UUID postId, UUID postAuthorId, UUID actorId, String actorUsername,
                                              UUID commentId, String content, Instant at) {
        String preview = content != null && content.length() > 140 ? content.substring(0, 140) : content;
        return new SocialActionEvent(UUID.randomUUID(), at, "POST_COMMENTED",
                postId, postAuthorId, actorId, actorUsername, commentId, preview);
    }
}
