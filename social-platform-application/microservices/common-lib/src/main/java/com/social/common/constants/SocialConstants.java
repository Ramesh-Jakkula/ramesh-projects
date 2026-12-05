package com.social.common.constants;

/**
 * Cross-service constant values shared by all microservices.
 * Single source of truth for header names, security roles and Kafka event
 * type discriminators so producers and consumers can never drift apart.
 */
public final class SocialConstants {

    /** Standard Authorization header name. */
    public static final String AUTHORIZATION_HEADER = "Authorization";

    /** Bearer scheme prefix for the Authorization header. */
    public static final String BEARER_PREFIX = "Bearer ";

    /** Idempotency-Key header accepted on unsafe POST endpoints. */
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    /** Authority granted to every authenticated end user. */
    public static final String ROLE_USER = "ROLE_USER";

    /** UserEvent type: a new account was created. */
    public static final String EVENT_USER_CREATED = "USER_CREATED";

    /** FollowEvent type: user A started following user B. */
    public static final String EVENT_USER_FOLLOWED = "USER_FOLLOWED";

    /** FollowEvent type: user A unfollowed user B. */
    public static final String EVENT_USER_UNFOLLOWED = "USER_UNFOLLOWED";

    /** PostEvent type: a new post was published. */
    public static final String EVENT_POST_CREATED = "POST_CREATED";

    /** SocialActionEvent type: a post received a like. */
    public static final String EVENT_POST_LIKED = "POST_LIKED";

    /** SocialActionEvent type: a post received a comment. */
    public static final String EVENT_POST_COMMENTED = "POST_COMMENTED";

    private SocialConstants() {
    }
}
