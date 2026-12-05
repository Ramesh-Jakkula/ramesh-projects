package com.social.userservice.dto.response;

import java.util.UUID;

/**
 * Public profile API payload. For PRIVATE accounts viewed by non-followers
 * {@code bio} is {@code null}; {@code visibility} lets the client render a
 * locked/limited view.
 */
public record UserProfileResponse(
        UUID userId,
        String username,
        String firstName,
        String lastName,
        String bio,
        String avatarUrl,
        String visibility,
        long followerCount,
        long followingCount,
        boolean followsYou,
        boolean youFollow
) {
}
