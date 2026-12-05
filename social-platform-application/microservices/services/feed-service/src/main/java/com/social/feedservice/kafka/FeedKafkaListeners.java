package com.social.feedservice.kafka;

import com.social.common.constants.SocialConstants;
import com.social.common.events.FollowEvent;
import com.social.common.events.PostEvent;
import com.social.common.events.Topics;
import com.social.feedservice.client.UserServiceClient;
import com.social.feedservice.dto.TimelinePostResponse;
import com.social.feedservice.service.TimelineService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Kafka listeners that drive the timeline fanout: new posts are pushed to
 * every follower timeline, and a new follow backfills the follower timeline
 * with the followee's recent posts.
 */
@Slf4j
@Component
public class FeedKafkaListeners {

    private final TimelineService timelineService;
    private final UserServiceClient userServiceClient;

    /**
     * Creates the listeners.
     *
     * @param timelineService   Redis timeline writer
     * @param userServiceClient resilient facade for user/post reads
     */
    public FeedKafkaListeners(TimelineService timelineService, UserServiceClient userServiceClient) {
        this.timelineService = timelineService;
        this.userServiceClient = userServiceClient;
    }

    /**
     * Fans a newly created post out to all follower timelines.
     *
     * @param event post-created event
     */
    @KafkaListener(topics = Topics.POSTS, groupId = "feed-service",
            containerFactory = "postListenerContainerFactory")
    public void onPostCreated(PostEvent event) {
        if (!SocialConstants.EVENT_POST_CREATED.equals(event.type())) {
            return;
        }
        List<UUID> followerIds = userServiceClient.getFollowerIds(event.authorId());
        TimelinePostResponse post = new TimelinePostResponse(
                event.postId(),
                event.authorId(),
                userServiceClient.getUsername(event.authorId()),
                event.contentPreview(),
                0,
                0,
                event.occurredAt());
        for (UUID followerId : followerIds) {
            timelineService.addToTimeline(followerId, event.postId(), post);
        }
        log.debug("Fanout of post {} to {} followers", event.postId(), followerIds.size());
    }

    /**
     * Backfills a new follower's timeline with the followee's recent posts.
     *
     * @param event user-followed event
     */
    @KafkaListener(topics = Topics.USERS, groupId = "feed-service",
            containerFactory = "followListenerContainerFactory")
    public void onFollow(FollowEvent event) {
        if (!SocialConstants.EVENT_USER_FOLLOWED.equals(event.type())) {
            return;
        }
        userServiceClient.recentPosts(event.followeeId())
                .forEach(post -> timelineService.addToTimeline(event.followerId(), post.id(), post));
        log.debug("Backfilled timeline of {} after follow of {}", event.followerId(), event.followeeId());
    }
}
