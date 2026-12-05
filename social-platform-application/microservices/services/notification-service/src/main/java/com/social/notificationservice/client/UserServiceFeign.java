package com.social.notificationservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Instant;
import java.util.UUID;

/**
 * Declarative HTTP client for user-service internal endpoints used to
 * resolve actor display names. Timeouts are configured under
 * {@code feign.client.config.user-service}. Internal endpoints are
 * network-protected; no auth header is attached here.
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
     * Minimal projection of the user-service user payload.
     */
    record UserDto(UUID id, String email, String username, Instant createdAt) {
    }
}
