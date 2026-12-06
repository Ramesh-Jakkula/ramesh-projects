package com.social.common.events;

import java.time.Instant;
import java.util.UUID;

public record FollowEvent(
        UUID eventId,
        Instant occurredAt,
        String type,
        UUID followerId,
        String followerUsername,
        UUID followeeId,
        String followeeUsername
) {
    public static FollowEvent followed(UUID followerId, String followerUsername,
                                       UUID followeeId, String followeeUsername, Instant at) {
        return new FollowEvent(UUID.randomUUID(), at, "USER_FOLLOWED",
                followerId, followerUsername, followeeId, followeeUsername);
    }

    public static FollowEvent unfollowed(UUID followerId, String followerUsername,
                                         UUID followeeId, String followeeUsername, Instant at) {
        return new FollowEvent(UUID.randomUUID(), at, "USER_UNFOLLOWED",
                followerId, followerUsername, followeeId, followeeUsername);
    }
}
