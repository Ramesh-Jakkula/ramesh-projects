package com.social.notificationservice.service.impl;

import com.social.common.exception.ForbiddenException;
import com.social.common.exception.ResourceNotFoundException;
import com.social.common.security.UserPrincipal;
import com.social.notificationservice.dto.NotificationResponse;
import com.social.notificationservice.entity.Notification;
import com.social.notificationservice.repository.NotificationRepository;
import com.social.notificationservice.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final ActorNameResolver actorNameResolver;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   ActorNameResolver actorNameResolver) {
        this.notificationRepository = notificationRepository;
        this.actorNameResolver = actorNameResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> forCurrentUser(UserPrincipal principal, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(principal.id(), pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(UserPrincipal principal) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(principal.id());
    }

    @Override
    @Transactional
    public void markAllRead(UserPrincipal principal) {
        notificationRepository.markAllRead(principal.id());
    }

    @Override
    @Transactional
    public void markRead(UserPrincipal principal, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipientId().equals(principal.id())) {
            throw new ForbiddenException("Not your notification");
        }
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipientId(),
                notification.getActorId(),
                notification.getActorId() != null
                        ? actorNameResolver.getUsername(notification.getActorId())
                        : null,
                notification.getType(),
                notification.getPostId(),
                notification.getCommentId(),
                notification.getMessage(),
                notification.getReadAt() != null,
                notification.getCreatedAt());
    }
}
