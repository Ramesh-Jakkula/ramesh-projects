package com.social.postservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of the post-service. Owns posts, likes and comments, publishes
 * domain events through the transactional outbox, caches single-post reads in
 * Redis, and resolves synchronous user lookups through OpenFeign.
 */
@SpringBootApplication
@EnableCaching
@EnableJpaAuditing
@EnableFeignClients(basePackages = "com.social.postservice.client")
@EnableScheduling
public class PostServiceApplication {

    /**
     * Boots the post-service Spring context.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(PostServiceApplication.class, args);
    }
}
