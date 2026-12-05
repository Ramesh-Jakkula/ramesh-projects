package com.social.postservice.controller;

import com.social.common.constants.SocialConstants;
import com.social.common.security.CurrentUser;
import com.social.common.security.UserPrincipal;
import com.social.postservice.dto.request.CreatePostRequest;
import com.social.postservice.dto.response.PostResponse;
import com.social.postservice.idempotency.IdempotencyService;
import com.social.postservice.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST API for posts. Post creation honors an optional
 * {@link SocialConstants#IDEMPOTENCY_KEY_HEADER}: retries return the original
 * response, concurrent duplicates receive 409 Conflict.
 */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;
    private final IdempotencyService idempotencyService;

    /**
     * Creates the controller.
     *
     * @param postService        post business logic
     * @param idempotencyService Redis-backed idempotency guard
     */
    public PostController(PostService postService, IdempotencyService idempotencyService) {
        this.postService = postService;
        this.idempotencyService = idempotencyService;
    }


    /**
     * Creates a post, guarded by the optional idempotency key.
     * The key is scoped to the requesting user and operation so that
     * different users cannot share or replay each other's responses.
     *
     * @param request        post payload
     * @param idempotencyKey optional client-generated idempotency key
     * @return 201 with the created or replayed post; 409 when a duplicate is in flight
     */
    @PostMapping
    public ResponseEntity<PostResponse> create(
            @Valid @RequestBody CreatePostRequest request,
            @RequestHeader(
                    name = SocialConstants.IDEMPOTENCY_KEY_HEADER,
                    required = false
            ) String idempotencyKey) {

        UserPrincipal principal = CurrentUser.require();
        String userId = principal.id().toString();
        String operation = "create-post";
        String key = normalized(idempotencyKey);

        if (key != null) {
            PostResponse replayed = idempotencyService.find(
                    userId, operation, key, PostResponse.class
            );

            if (replayed != null) {
                return ResponseEntity.status(HttpStatus.CREATED).body(replayed);
            }

            if (!idempotencyService.tryBegin(userId, operation, key)) {
                return ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
        }

        PostResponse response = postService.create(principal, request);

        if (key != null) {
            idempotencyService.complete(userId, operation, key, response);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Returns a single post. Anonymous reads are served from the cache.
     *
     * @param postId post id
     * @return the post
     */
    @GetMapping("/{postId}")
    public ResponseEntity<PostResponse> get(@PathVariable UUID postId) {
        UserPrincipal viewer = CurrentUser.optional().orElse(null);
        return ResponseEntity.ok(postService.get(postId, viewer));
    }

    /**
     * Updates a post owned by the caller.
     *
     * @param postId  post id
     * @param request new content/visibility
     * @return the updated post; 409 when concurrently modified elsewhere
     */
    @PutMapping("/{postId}")
    public ResponseEntity<PostResponse> update(@PathVariable UUID postId,
                                               @Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.ok(postService.update(CurrentUser.require(), postId, request));
    }

    /**
     * Deletes a post owned by the caller.
     *
     * @param postId post id
     * @return 204 on success
     */
    @DeleteMapping("/{postId}")
    public ResponseEntity<Void> delete(@PathVariable UUID postId) {
        postService.delete(CurrentUser.require(), postId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lists a user's posts, newest first.
     */
    @GetMapping("/author/{authorId}")
    public ResponseEntity<Page<PostResponse>> byAuthor(@PathVariable UUID authorId,
                                                       @RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        UserPrincipal viewer = CurrentUser.optional().orElse(null);
        return ResponseEntity.ok(postService.byAuthor(authorId, page, size, viewer));
    }

    /**
     * Lists all public posts, newest first.
     */
    @GetMapping("/timeline")
    public ResponseEntity<Page<PostResponse>> timeline(@RequestParam(defaultValue = "0") int page,
                                                       @RequestParam(defaultValue = "20") int size) {
        UserPrincipal viewer = CurrentUser.optional().orElse(null);
        return ResponseEntity.ok(postService.publicTimeline(page, size, viewer));
    }

    /**
     * Likes a post on behalf of the caller.
     */
    @PostMapping("/{postId}/like")
    public ResponseEntity<Void> like(@PathVariable UUID postId) {
        postService.like(CurrentUser.require(), postId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Removes the caller's like from a post.
     */
    @DeleteMapping("/{postId}/like")
    public ResponseEntity<Void> unlike(@PathVariable UUID postId) {
        postService.unlike(CurrentUser.require(), postId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Normalizes a blank-prone idempotency key.
     *
     * @param raw header value, may be null
     * @return trimmed key, or {@code null} when absent/blank
     */
    private String normalized(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return raw.trim();
    }
}
