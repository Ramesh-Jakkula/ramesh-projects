package com.social.feedservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.social.common.exception.ResourceNotFoundException;
import com.social.feedservice.dto.TimelinePostResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class TimelineService {

    private static final String TIMELINE_KEY_PREFIX = "feed:timeline:";
    private static final String POST_KEY_PREFIX = "feed:post:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final int timelineMaxSize;

    public TimelineService(StringRedisTemplate redisTemplate,
                           ObjectMapper objectMapper,
                           @Value("${app.feed.timeline-max-size}") int timelineMaxSize) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.timelineMaxSize = timelineMaxSize;
    }

    public void addToTimeline(UUID followerId, UUID postId, TimelinePostResponse post) {
        redisTemplate.opsForList().leftPush(key(followerId), postId.toString());
        redisTemplate.opsForList().trim(key(followerId), 0, timelineMaxSize - 1L);
        storePost(post);
    }

    public void removeFromTimelines(UUID postId) {
        redisTemplate.delete(POST_KEY_PREFIX + postId);
    }

    public List<TimelinePostResponse> getTimeline(UUID userId, int limit) {
        List<String> postIds = redisTemplate.opsForList().range(key(userId), 0, Math.max(0, limit - 1L));
        List<TimelinePostResponse> posts = new ArrayList<>();
        if (postIds == null) {
            return posts;
        }
        for (String postId : postIds) {
            try {
                String json = redisTemplate.opsForValue().get(POST_KEY_PREFIX + postId);
                if (json != null) {
                    posts.add(objectMapper.readValue(json, TimelinePostResponse.class));
                }
            } catch (Exception ex) {
                throw new ResourceNotFoundException("Could not read feed entry");
            }
        }
        return posts;
    }

    private void storePost(TimelinePostResponse post) {
        try {
            redisTemplate.opsForValue().set(POST_KEY_PREFIX + post.id(), objectMapper.writeValueAsString(post));
        } catch (Exception ex) {
            throw new IllegalStateException("Could not serialize feed item", ex);
        }
    }

    private String key(UUID userId) {
        return TIMELINE_KEY_PREFIX + userId;
    }
}
