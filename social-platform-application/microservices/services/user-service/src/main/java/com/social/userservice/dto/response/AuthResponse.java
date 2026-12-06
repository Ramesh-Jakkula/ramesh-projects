package com.social.userservice.dto.response;

public record AuthResponse(
        String tokenType,
        String accessToken,
        String refreshToken,
        long expiresIn,
        UserResponse user
) {
}
