package com.social.postservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record CreatePostRequest(
        @NotBlank @Size(max = 5000) String content,
        String visibility
) {
}
