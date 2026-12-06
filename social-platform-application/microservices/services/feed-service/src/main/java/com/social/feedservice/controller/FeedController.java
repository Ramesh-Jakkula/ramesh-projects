package com.social.feedservice.controller;

import com.social.common.security.CurrentUser;
import com.social.common.security.UserPrincipal;
import com.social.feedservice.dto.TimelinePostResponse;
import com.social.feedservice.service.TimelineService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for the authenticated user's home timeline.
 */
@RestController
@RequestMapping("/api/feed")
public class FeedController {

    private final TimelineService timelineService;

    public FeedController(TimelineService timelineService) {
        this.timelineService = timelineService;
    }

    /**
     * Returns the home timeline for the authenticated user.
     *
     * @param limit maximum number of timeline entries to return
     * @return the timeline posts, newest first
     */
    @GetMapping
    public ResponseEntity<List<TimelinePostResponse>> homeFeed(
            @RequestParam(defaultValue = "50") int limit) {
        UserPrincipal user = CurrentUser.require();
        return ResponseEntity.ok(timelineService.getTimeline(user.id(), limit));
    }
}
