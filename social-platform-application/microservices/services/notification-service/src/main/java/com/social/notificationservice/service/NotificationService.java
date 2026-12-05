package com.social.notificationservice.service;

import com.social.common.security.UserPrincipal;
import com.social.notificationservice.dto.NotificationResponse;
import org.springframework.data.domain.Page;

public interface NotificationService {

    Page<NotificationResponse> forCurrentUser(UserPrincipal principal, int page, int size);

    long unreadCount(UserPrincipal principal);

    void markAllRead(UserPrincipal principal);

    void markRead(UserPrincipal principal, java.util.UUID notificationId);
}
