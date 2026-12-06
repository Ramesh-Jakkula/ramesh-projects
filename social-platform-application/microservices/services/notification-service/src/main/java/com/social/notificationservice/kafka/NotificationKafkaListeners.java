package com.social.notificationservice.kafka;

import com.social.common.constants.SocialConstants;
import com.social.common.enums.NotificationType;
import com.social.common.events.FollowEvent;
import com.social.common.events.SocialActionEvent;
import com.social.common.events.Topics;
import com.social.notificationservice.entity.Notification;
import com.social.notificationservice.repository.NotificationRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Kafka listeners that turn social events (likes, comments, follows) into
 * persisted notifications. Self-actions (actor equals recipient) are skipped.
 */
@Slf4j
@Component
public class NotificationKafkaListeners {

    private final NotificationRepository notificationRepository;

    /**
     * Creates the listeners.
     *
     * @param notificationRepository notification repository
     */
    public NotificationKafkaListeners(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    /**
     * Handles like and comment events.
     *
     * @param event social action event on the social-actions topic
     */
    @KafkaListener(topics = Topics.SOCIAL_ACTIONS,
            groupId = "notification-service",
            containerFactory = "socialActionListenerContainerFactory")
    @Transactional
    public void onSocialAction(SocialActionEvent event) {
        if (SocialConstants.EVENT_POST_LIKED.equals(event.type())) {
            save(NotificationType.LIKE.name(), event.postAuthorId(), event.actorId(), event.postId(), null,
                    event.actorUsername() + " liked your post");
        } else if (SocialConstants.EVENT_POST_COMMENTED.equals(event.type())) {
            save(NotificationType.COMMENT.name(), event.postAuthorId(), event.actorId(), event.postId(),
                    event.commentId(), event.actorUsername() + " commented on your post");
        }
    }

    /**
     * Handles follow events.
     *
     * @param event follow event on the users topic
     */
    @KafkaListener(topics = Topics.USERS,
            groupId = "notification-service",
            containerFactory = "followListenerContainerFactory")
    @Transactional
    public void onFollow(FollowEvent event) {
        if (SocialConstants.EVENT_USER_FOLLOWED.equals(event.type())) {
            save(NotificationType.FOLLOW.name(), event.followeeId(), event.followerId(), null, null,
                    event.followerUsername() + " started following you");
        }
    }

    /**
     * Persists a notification unless the actor is the recipient.
     */
    private void save(String type, UUID recipientId, UUID actorId, UUID postId, UUID commentId, String message) {
        if (actorId != null && actorId.equals(recipientId)) {
            return;
        }
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setActorId(actorId);
        notification.setType(type);
        notification.setPostId(postId);
        notification.setCommentId(commentId);
        notification.setMessage(message);
        notificationRepository.save(notification);
        log.debug("Saved {} notification for {}", type, recipientId);
    }
}
