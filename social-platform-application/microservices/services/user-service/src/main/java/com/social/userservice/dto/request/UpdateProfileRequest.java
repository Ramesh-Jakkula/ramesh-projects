package com.social.userservice.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Builder;

import java.time.LocalDate;

@Builder
public record UpdateProfileRequest(
        @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @Size(max = 500) String bio,
        @Size(max = 500) String avatarUrl,
        LocalDate dateOfBirth
) {
}
