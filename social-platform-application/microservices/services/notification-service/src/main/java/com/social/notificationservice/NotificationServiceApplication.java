package com.social.notificationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Entry point of the notification-service. Persists notifications generated
 * from Kafka social events (likes, comments, follows), enriches them with
 * actor names resolved over OpenFeign, and serves them over a read API.
 */
@SpringBootApplication
@EnableJpaAuditing
@EnableFeignClients(basePackages = "com.social.notificationservice.client")
public class NotificationServiceApplication {

    /**
     * Boots the notification-service Spring context.
     *
     * @param args standard command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
