package com.social.feedservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Entry point of the feed-service. Maintains per-user home timelines in Redis
 * from Kafka events (POST_CREATED / USER_FOLLOWED) and backfills timelines
 * with synchronous OpenFeign reads against user-service and post-service.
 */
@SpringBootApplication
@EnableFeignClients(basePackages = "com.social.feedservice.client")
public class FeedServiceApplication {

    /**
     * Boots the feed-service Spring context.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(FeedServiceApplication.class, args);
    }
}
