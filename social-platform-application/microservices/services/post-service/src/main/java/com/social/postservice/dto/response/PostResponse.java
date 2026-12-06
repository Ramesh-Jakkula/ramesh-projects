package com.social.postservice.dto.response;

import java.time.Instant;
import java.util.UUID;

public record PostResponse(
        UUID id,
        UUID authorId,
        String authorUsername,
        String content,
        String visibility,
        long likeCount,
        long commentCount,
        boolean likedByMe,
        Instant createdAt
) {
}
