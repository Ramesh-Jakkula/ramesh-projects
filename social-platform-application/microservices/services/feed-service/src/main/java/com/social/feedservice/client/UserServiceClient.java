package com.social.feedservice.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.feedservice.dto.TimelinePostResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resilient facade for feed-service's synchronous reads. Wraps the OpenFeign
 * interfaces with circuit breakers, retries and fallbacks so fanout and
 * backfill degrade gracefully instead of cascading failures.
 */
@Slf4j
@Component
public class UserServiceClient {

    private final UserServiceFeign userServiceFeign;
    private final PostServiceFeign postServiceFeign;
    private final ObjectMapper objectMapper;

    /**
     * Creates the wrapper.
     *
     * @param userServiceFeign OpenFeign client towards user-service
     * @param postServiceFeign OpenFeign client towards post-service
     * @param objectMapper     application JSON mapper used for payload conversion
     */
    public UserServiceClient(UserServiceFeign userServiceFeign,
                             PostServiceFeign postServiceFeign,
                             ObjectMapper objectMapper) {
        this.userServiceFeign = userServiceFeign;
        this.postServiceFeign = postServiceFeign;
        this.objectMapper = objectMapper;
    }

    /**
     * Resolves the display name of a user, degrading to {@code "unknown"}.
     *
     * @param userId user id
     * @return username, never {@code null}
     */
    @CircuitBreaker(name = "userService", fallbackMethod = "usernameFallback")
    @Retry(name = "userService")
    public String getUsername(UUID userId) {
        UserServiceFeign.UserDto user = userServiceFeign.getUser(userId);
        return user != null ? user.username() : "unknown";
    }

    /**
     * Fallback when user-service cannot be reached.
     */
    private String usernameFallback(UUID userId, Throwable cause) {
        log.warn("Username resolution degraded for {}: {}", userId, cause.getMessage());
        return "unknown";
    }

    /**
     * Fetches the follower ids used to fan a new post into timelines.
     * Returns an empty list when user-service is unavailable, skipping the
     * fanout for this event instead of failing the consumer.
     *
     * @param userId author id
     * @return follower ids, never {@code null}
     */
    @CircuitBreaker(name = "userService", fallbackMethod = "followerIdsFallback")
    public List<UUID> getFollowerIds(UUID userId) {
        UUID[] ids = userServiceFeign.getFollowerIds(userId);
        return ids != null ? List.of(ids) : List.of();
    }

    /**
     * Fallback when follower lookup fails.
     */
    private List<UUID> followerIdsFallback(UUID userId, Throwable cause) {
        log.error("Follower fanout skipped for {}: {}", userId, cause.getMessage());
        return List.of();
    }

    /**
     * Fetches an author's most recent posts to backfill a new follower's
     * timeline. Returns an empty list when post-service is unavailable.
     *
     * @param authorId author id
     * @return recent posts, never {@code null}
     */
    @CircuitBreaker(name = "postService", fallbackMethod = "recentPostsFallback")
    public List<TimelinePostResponse> recentPosts(UUID authorId) {
        Map<String, Object> page = postServiceFeign.getAuthorPosts(authorId, 0, 20);
        if (page == null || !(page.get("content") instanceof List<?> raw)) {
            return List.of();
        }
        return raw.stream()
                .map(item -> objectMapper.convertValue(item, TimelinePostResponse.class))
                .toList();
    }

    /**
     * Fallback when backfill lookup fails.
     */
    private List<TimelinePostResponse> recentPostsFallback(UUID authorId, Throwable cause) {
        log.warn("Backfill skipped for {}: {}", authorId, cause.getMessage());
        return List.of();
    }
}
