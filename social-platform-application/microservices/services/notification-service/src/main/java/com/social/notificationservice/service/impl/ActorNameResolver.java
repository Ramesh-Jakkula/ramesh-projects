package com.social.notificationservice.service.impl;

import com.social.notificationservice.client.UserServiceFeign;
import com.social.notificationservice.client.UserServiceFeign.UserDto;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resolves actor display names for notification messages. Wraps the OpenFeign
 * interface with a circuit breaker, retries and an in-memory cache so message
 * enrichment degrades to {@code "unknown"} instead of failing the consumer.
 */
@Slf4j
@Component
public class ActorNameResolver {

    private final UserServiceFeign userServiceFeign;
    private final Map<UUID, String> cache = new ConcurrentHashMap<>();

    /**
     * Creates the resolver.
     *
     * @param userServiceFeign OpenFeign client towards user-service
     */
    public ActorNameResolver(UserServiceFeign userServiceFeign) {
        this.userServiceFeign = userServiceFeign;
    }

    /**
     * Resolves the display name of a user, caching successful lookups.
     *
     * @param userId actor id
     * @return username, never {@code null}
     */
    @CircuitBreaker(name = "userService", fallbackMethod = "usernameFallback")
    @Retry(name = "userService")
    public String getUsername(UUID userId) {
        return cache.computeIfAbsent(userId, id -> {
            UserDto user = userServiceFeign.getUser(id);
            return user != null ? user.username() : "unknown";
        });
    }

    /**
     * Fallback used when user-service is unavailable.
     */
    private String usernameFallback(UUID userId, Throwable cause) {
        log.warn("Username resolution degraded for {}: {}", userId, cause.getMessage());
        return "unknown";
    }
}
