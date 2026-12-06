package com.social.postservice.controller;

import com.social.common.security.CurrentUser;
import com.social.postservice.dto.request.CreateCommentRequest;
import com.social.postservice.dto.response.CommentResponse;
import com.social.postservice.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST API for post comments. Identity comes from the bearer token via the
 * common-lib {@link CurrentUser}.
 */
@RestController
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {

    private final CommentService commentService;

    /**
     * Creates the controller.
     *
     * @param commentService comment business logic
     */
    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * Adds a comment to a post.
     *
     * @param postId  post id
     * @param request comment payload
     * @return 201 with the created comment
     */
    @PostMapping
    public ResponseEntity<CommentResponse> create(@PathVariable UUID postId,
                                                  @Valid @RequestBody CreateCommentRequest request) {
        CommentResponse response = commentService.create(CurrentUser.require(), postId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lists a post's comments chronologically.
     *
     * @param postId post id
     * @param page   zero-based page index
     * @param size   page size
     * @return paged comment list
     */
    @GetMapping
    public ResponseEntity<Page<CommentResponse>> byPost(@PathVariable UUID postId,
                                                        @RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(commentService.byPost(postId, page, size));
    }

    /**
     * Deletes a comment (author or post author only).
     *
     * @param postId    post id
     * @param commentId comment id
     * @return 204
     */
    @DeleteMapping("/{commentId}")
    public ResponseEntity<Void> delete(@PathVariable UUID postId, @PathVariable UUID commentId) {
        commentService.delete(CurrentUser.require(), postId, commentId);
        return ResponseEntity.noContent().build();
    }
}
