package com.social.postservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.postservice.dto.response.PostResponse;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;

import java.time.Duration;

/**
 * Redis-backed cache configuration. Only frequently-read, rarely-changing
 * data is cached: single-post lookups ({@code postById}) with a 10 minute
 * TTL. Mutating paths evict entries through {@code @CacheEvict}.
 */
@Configuration
public class CacheConfig {

    /** Cache holding single post payloads. */
    public static final String POST_BY_ID = "postById";

    private static final Duration POST_TTL = Duration.ofMinutes(10);

    /**
     * Builds the cache manager. Values are serialized as JSON typed to
     * {@link PostResponse} using the application ObjectMapper so that
     * {@code Instant} fields round-trip correctly.
     *
     * @param connectionFactory Redis connection factory
     * @param objectMapper      application JSON mapper
     * @return the Redis cache manager
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory, ObjectMapper objectMapper) {
        Jackson2JsonRedisSerializer<PostResponse> serializer =
                new Jackson2JsonRedisSerializer<>(objectMapper, PostResponse.class);
        RedisCacheConfiguration cacheConfiguration = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(POST_TTL)
                .disableCachingNullValues()
                .serializeValuesWith(
                        org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair
                                .fromSerializer(serializer));
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(cacheConfiguration)
                .withCacheConfiguration(POST_BY_ID, cacheConfiguration.entryTtl(POST_TTL))
                .build();
    }
}
