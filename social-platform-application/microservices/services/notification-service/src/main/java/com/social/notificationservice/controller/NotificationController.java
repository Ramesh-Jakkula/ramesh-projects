package com.social.notificationservice.controller;

import com.social.common.security.CurrentUser;
import com.social.common.security.UserPrincipal;
import com.social.notificationservice.dto.NotificationResponse;
import com.social.notificationservice.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/**
 * REST endpoints for reading and managing the authenticated user's notifications.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    /**
     * Returns a page of notifications belonging to the authenticated user, newest first.
     */
    @GetMapping
    public ResponseEntity<Page<NotificationResponse>> list(@RequestParam(defaultValue = "0") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        UserPrincipal user = CurrentUser.require();
        return ResponseEntity.ok(notificationService.forCurrentUser(user, page, size));
    }

    /**
     * Returns the number of unread notifications for the authenticated user.
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> unreadCount() {
        UserPrincipal user = CurrentUser.require();
        return ResponseEntity.ok(Map.of("unread", notificationService.unreadCount(user)));
    }

    /**
     * Marks every notification of the authenticated user as read.
     */
    @PostMapping("/read")
    public ResponseEntity<Void> markAllRead() {
        UserPrincipal user = CurrentUser.require();
        notificationService.markAllRead(user);
        return ResponseEntity.noContent().build();
    }

    /**
     * Marks a single notification of the authenticated user as read.
     *
     * @param id the notification id
     */
    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable UUID id) {
        UserPrincipal user = CurrentUser.require();
        notificationService.markRead(user, id);
        return ResponseEntity.noContent().build();
    }
}
