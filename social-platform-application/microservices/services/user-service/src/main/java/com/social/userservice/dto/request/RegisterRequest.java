package com.social.userservice.dto.request;

import com.social.common.enums.AccountVisibility;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Registration payload. {@code visibility} is optional and accepts only
 * {@code PUBLIC} (default) or {@code PRIVATE}, so the caller can start a
 * private account at creation time instead of flipping it afterwards.
 */
public record RegisterRequest(

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(
                regexp = "^[a-zA-Z0-9._-]+$",
                message = "only letters, digits, dot, underscore and dash allowed"
        )
        String username,

        @NotBlank
        @Size(min = 8, max = 72)
        String password,

        @Size(max = 100)
        String firstName,

        @Size(max = 100)
        String lastName,

        @Size(max = 500)
        String avatarUrl,

        @Size(max = 500)
        String bio,

        LocalDate dateOfBirth,

        AccountVisibility visibility

) {
}
