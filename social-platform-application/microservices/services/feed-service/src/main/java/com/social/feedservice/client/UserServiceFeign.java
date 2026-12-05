package com.social.feedservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Instant;
import java.util.UUID;

/**
 * Declarative HTTP client for user-service internal endpoints used by the
 * feed fanout. Timeouts are configured under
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
     * Fetches the ids of all users following the given user, used to fan a
     * new post into follower timelines.
     *
     * @param id user id
     * @return array of follower ids
     */
    @GetMapping("/internal/users/{id}/follower-ids")
    UUID[] getFollowerIds(@PathVariable("id") UUID id);

    /**
     * Minimal projection of the user-service user payload.
     */
    record UserDto(UUID id, String email, String username, Instant createdAt) {
    }
}
