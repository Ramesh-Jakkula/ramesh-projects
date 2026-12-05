package com.social.postservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Declarative HTTP client for user-service internal endpoints. The base URL
 * is externalized through {@code app.user-service-url}; connect/read timeouts
 * are configured under {@code feign.client.config.user-service}. Internal
 * endpoints are network-protected; no auth header is attached here.
 */
@FeignClient(name = "user-service")
public interface UserServiceFeign {

    /**
     * Fetches a user projection by id.
     *
     * @param id user id
     * @return the user payload
     */
    @GetMapping("/internal/users/{id}")
    UserDto getUser(@PathVariable("id") UUID id);

    /**
     * Asks which of the candidate authors the viewer must not see
     * (PRIVATE accounts the viewer does not follow). {@code viewerId} is
     * omitted from the request for anonymous viewers.
     *
     * @param viewerId  viewer id, optional
     * @param authorIds candidate author ids
     * @return ids to hide from the viewer
     */
    @GetMapping("/internal/users/visibility/restricted")
    List<UUID> restrictedAuthors(@RequestParam(value = "viewerId", required = false) UUID viewerId,
                                 @RequestParam("authorIds") List<UUID> authorIds);

    /**
     * Minimal projection of the user-service user payload.
     */
    record UserDto(UUID id, String email, String username, Instant createdAt) {
    }
}
