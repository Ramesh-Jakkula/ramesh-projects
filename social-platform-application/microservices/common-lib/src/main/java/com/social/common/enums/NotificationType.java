package com.social.common.enums;

/**
 * Notification types persisted by notification-service and produced from
 * Kafka social events. The enum name is stored in the notifications.type
 * column and drives the client-side rendering of each notification row.
 */
public enum NotificationType {

    /** The actor liked the recipient's post. */
    LIKE,

    /** The actor commented on the recipient's post. */
    COMMENT,

    /** The actor started following the recipient. */
    FOLLOW
}
