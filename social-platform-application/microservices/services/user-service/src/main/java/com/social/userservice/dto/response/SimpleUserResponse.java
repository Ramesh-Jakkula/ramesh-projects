package com.social.userservice.dto.response;

import java.util.UUID;

public record SimpleUserResponse(
        UUID id,
        String username,
        String avatarUrl
) {
}
