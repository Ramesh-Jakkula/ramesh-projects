package com.social.feedservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TimelinePostResponse(
        UUID id,
        UUID authorId,
        String authorUsername,
        String content,
        long likeCount,
        long commentCount,
        Instant createdAt
) {
}
