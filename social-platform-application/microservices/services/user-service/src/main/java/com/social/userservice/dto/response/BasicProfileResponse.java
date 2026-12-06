package com.social.userservice.dto.response;

import com.social.common.enums.AccountVisibility;

import java.util.UUID;

/**
 * Viewer-independent profile projection, cached in Redis under
 * {@code publicProfiles}. Includes the account's visibility so view
 * restriction can be applied per request without another read.
 */
public record BasicProfileResponse(
        UUID userId,
        String username,
        String firstName,
        String lastName,
        String bio,
        String avatarUrl,
        AccountVisibility visibility,
        long followerCount,
        long followingCount
) {
}
