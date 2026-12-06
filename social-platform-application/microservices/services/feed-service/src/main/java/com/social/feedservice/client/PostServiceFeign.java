package com.social.feedservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;
import java.util.UUID;

/**
 * Declarative HTTP client for post-service read endpoints used to backfill
 * timelines. The raw page map keeps the conversion logic in one place; time
 * and unknown fields are handled by the {@code TimelinePostResponse} mapper.
 */
@FeignClient(name = "post-service")
public interface PostServiceFeign {

    /**
     * Fetches one page of an author's posts.
     *
     * @param id   author id
     * @param page zero-based page index
     * @param size page size
     * @return the Spring Page JSON as a raw map (key {@code content}
     *         holds the post list)
     */
    @GetMapping("/api/posts/author/{id}")
    Map<String, Object> getAuthorPosts(@PathVariable("id") UUID id,
                                       @RequestParam("page") int page,
                                       @RequestParam("size") int size);
}
