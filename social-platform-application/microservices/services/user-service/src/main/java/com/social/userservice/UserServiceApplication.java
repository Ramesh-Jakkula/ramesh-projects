package com.social.userservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point of user-service: authentication, profiles, privacy and the
 * follow graph. Enables JPA auditing, Redis caching and the outbox relay
 * scheduler.
 */
@SpringBootApplication
@EnableCaching
@EnableJpaAuditing
@EnableScheduling
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
    }
}
