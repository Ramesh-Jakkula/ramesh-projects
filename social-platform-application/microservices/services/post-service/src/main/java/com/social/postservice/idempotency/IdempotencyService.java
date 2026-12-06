
package com.social.postservice.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis-backed idempotency guard for unsafe endpoints.
 * Idempotency keys are scoped by user and operation to prevent
 * different users or endpoints from sharing stored responses.
 * In-flight locks prevent duplicate concurrent requests, while
 * completed responses are stored for replay for 24 hours.
 */
@Slf4j
@Service
public class IdempotencyService {

    private static final String KEY_PREFIX = "idempotency:post-service:";
    private static final Duration LOCK_TTL = Duration.ofSeconds(30);
    private static final Duration RESPONSE_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * Creates the service.
     *
     * @param redisTemplate string-oriented Redis template
     * @param objectMapper  JSON mapper used to store responses
     */
    public IdempotencyService(
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * Builds a Redis key scoped to the user, operation and idempotency key.
     *
     * @param userId         identifier of the requesting user
     * @param operation      name of the operation being performed
     * @param idempotencyKey client-supplied idempotency key
     * @return namespaced Redis key
     */
    private String buildKey(
            String userId,
            String operation,
            String idempotencyKey) {
        return KEY_PREFIX + userId + ":" + operation + ":" + idempotencyKey;
    }

    /**
     * Reserves the given key for an in-flight request.
     *
     * @param userId         identifier of the requesting user
     * @param operation      name of the operation being performed
     * @param idempotencyKey client-supplied idempotency key
     * @return {@code true} if the caller owns the operation,
     *         {@code false} if a duplicate is already in flight
     */
    public boolean tryBegin(
            String userId,
            String operation,
            String idempotencyKey) {

        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                buildKey(userId, operation, idempotencyKey) + ":lock",
                "1",
                LOCK_TTL
        );

        return Boolean.TRUE.equals(acquired);
    }

    /**
     * Stores the first response for later replay.
     * Storage failures are logged and swallowed so that a response-storage
     * failure does not turn a successful business operation into a failure.
     *
     * @param userId         identifier of the requesting user
     * @param operation      name of the operation being performed
     * @param idempotencyKey client-supplied idempotency key
     * @param response       response produced by the first execution
     */
    public void complete(
            String userId,
            String operation,
            String idempotencyKey,
            Object response) {

        try {
            redisTemplate.opsForValue().set(
                    buildKey(userId, operation, idempotencyKey) + ":response",
                    objectMapper.writeValueAsString(response),
                    RESPONSE_TTL
            );
        } catch (JsonProcessingException ex) {
            log.warn("Could not store idempotent response for key {}: {}",
                    idempotencyKey, ex.getMessage());
        }
    }

    /**
     * Looks up a previously stored response for the given user and operation.
     *
     * @param userId         identifier of the requesting user
     * @param operation      name of the operation being performed
     * @param idempotencyKey client-supplied idempotency key
     * @param type           target response type
     * @param <T>            response type
     * @return the stored response, or {@code null} when absent or unreadable
     */
    public <T> T find(
            String userId,
            String operation,
            String idempotencyKey,
            Class<T> type) {

        String stored = redisTemplate.opsForValue().get(
                buildKey(userId, operation, idempotencyKey) + ":response"
        );

        if (stored == null) {
            return null;
        }

        try {
            return objectMapper.readValue(stored, type);
        } catch (JsonProcessingException ex) {
            log.warn("Could not read idempotent response for key {}: {}",
                    idempotencyKey, ex.getMessage());
            return null;
        }
    }
}
