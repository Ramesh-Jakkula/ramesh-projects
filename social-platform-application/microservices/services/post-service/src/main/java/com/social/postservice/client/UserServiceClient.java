package com.social.postservice.client;

import com.social.postservice.client.UserServiceFeign.UserDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resilient facade for user-service reads in post-service. Wraps the
 * OpenFeign interface with a circuit breaker, retries and an in-memory cache
 * so rendering a post never fails just because user-service is slow or down.
 */
@Slf4j
@Component
public class UserServiceClient {

    private final UserServiceFeign userServiceFeign;
    private final Map<UUID, String> usernameCache = new ConcurrentHashMap<>();

    /**
     * Creates the wrapper.
     *
     * @param userServiceFeign OpenFeign client towards user-service
     */
    public UserServiceClient(UserServiceFeign userServiceFeign) {
        this.userServiceFeign = userServiceFeign;
    }

    /**
     * Resolves the display name of a user. Successful lookups are cached;
     * failures degrade to {@code "unknown"} after the circuit breaker opens.
     *
     * @param userId author id
     * @return username, never {@code null}
     */
    @CircuitBreaker(name = "userService", fallbackMethod = "usernameFallback")
    @Retry(name = "userService")
    public String getUsernameById(UUID userId) {
        String cached = usernameCache.get(userId);
        if (cached != null) {
            return cached;
        }
        UserDto user = userServiceFeign.getUser(userId);
        String username = user != null ? user.username() : "unknown";
        usernameCache.put(userId, username);
        return username;
    }

    /**
     * Asks user-service which authors are restricted for the viewer
     * (PRIVATE accounts the viewer does not follow).
     *
     * @param viewerId  authenticated viewer, or {@code null} when anonymous
     * @param authorIds candidate author ids
     * @return ids to hide; empty when user-service is unavailable (fail-open)
     */
    @CircuitBreaker(name = "userService", fallbackMethod = "restrictedFallback")
    @Retry(name = "userService")
    public List<UUID> restrictedAuthors(UUID viewerId, List<UUID> authorIds) {
        if (authorIds == null || authorIds.isEmpty()) {
            return Collections.emptyList();
        }
        return userServiceFeign.restrictedAuthors(viewerId, authorIds);
    }

    /**
     * Fallback used when user-service is unavailable.
     *
     * @param userId original lookup id
     * @param cause  the triggering failure
     * @return degraded username value
     */
    private String usernameFallback(UUID userId, Throwable cause) {
        log.warn("Username resolution degraded for {}: {}", userId, cause.getMessage());
        return "unknown";
    }

    /**
     * Fail-closed fallback for restricted-author lookups.
     * If user-service is unavailable, the visibility check must fail
     * rather than exposing potentially private content.
     *
     * @param viewerId  viewer id, may be {@code null}
     * @param authorIds original candidate ids
     * @param cause     the triggering failure
     * @throws ResponseStatusException when visibility cannot be verified
     */
    private List<UUID> restrictedFallback(
            UUID viewerId,
            List<UUID> authorIds,
            Throwable cause) {

        log.error(
                "Visibility check failed for viewer {}. Blocking content access.",
                viewerId,
                cause
        );

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Unable to verify account visibility. Please try again later.",
                cause
        );
    }
}