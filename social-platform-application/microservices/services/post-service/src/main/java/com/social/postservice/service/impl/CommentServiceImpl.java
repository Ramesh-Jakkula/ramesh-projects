package com.social.postservice.service.impl;

import com.social.common.exception.ForbiddenException;
import com.social.common.exception.ResourceNotFoundException;
import com.social.common.security.UserPrincipal;
import com.social.postservice.client.UserServiceClient;
import com.social.postservice.config.CacheConfig;
import com.social.postservice.dto.request.CreateCommentRequest;
import com.social.postservice.dto.response.CommentResponse;
import com.social.postservice.entity.Comment;
import com.social.postservice.entity.Post;
import com.social.postservice.kafka.PostEventPublisher;
import com.social.postservice.repository.CommentRepository;
import com.social.postservice.repository.PostRepository;
import com.social.postservice.service.CommentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Comment business logic: creation, per-post listing and deletion with
 * author/post-author checks. Counter changes evict the affected
 * {@code postById} cache entry so cached counters stay fresh.
 */
@Slf4j
@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final PostEventPublisher postEventPublisher;
    private final UserServiceClient userServiceClient;

    /**
     * Creates the service.
     *
     * @param commentRepository  comment repository
     * @param postRepository     post repository
     * @param postEventPublisher outbox-backed event publisher
     * @param userServiceClient  resilient user lookup facade
     */
    public CommentServiceImpl(CommentRepository commentRepository,
                              PostRepository postRepository,
                              PostEventPublisher postEventPublisher,
                              UserServiceClient userServiceClient) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.postEventPublisher = postEventPublisher;
        this.userServiceClient = userServiceClient;
    }

    /**
     * Adds a comment to a post and notifies the post author.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public CommentResponse create(UserPrincipal principal, UUID postId, CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(principal.id());
        comment.setContent(request.content());
        comment = commentRepository.save(comment);

        postRepository.incrementCommentCount(postId);
        postEventPublisher.publishPostCommented(postId, post.getAuthorId(), principal.id(),
                principal.username(), comment.getId(), comment.getContent());
        log.info("Comment {} created on post {} by {}", comment.getId(), postId, principal.id());

        return new CommentResponse(
                comment.getId(),
                comment.getPostId(),
                comment.getAuthorId(),
                principal.username(),
                comment.getContent(),
                comment.getCreatedAt());
    }

    /**
     * Lists a post's comments in chronological order.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<CommentResponse> byPost(UUID postId, int page, int size) {
        postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").ascending());
        Page<Comment> comments = commentRepository.findByPostIdOrderByCreatedAtAsc(postId, pageable);
        return comments.map(comment -> new CommentResponse(
                comment.getId(),
                comment.getPostId(),
                comment.getAuthorId(),
                userServiceClient.getUsernameById(comment.getAuthorId()),
                comment.getContent(),
                comment.getCreatedAt()));
    }

    /**
     * Deletes a comment; allowed for the comment author or the post author.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public void delete(UserPrincipal principal, UUID postId, UUID commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
        if (!comment.getPostId().equals(postId)) {
            throw new ResourceNotFoundException("Comment not found on this post");
        }
        boolean isCommentAuthor = comment.getAuthorId().equals(principal.id());
        boolean isPostAuthor = postRepository.findById(postId)
                .map(post -> post.getAuthorId().equals(principal.id()))
                .orElse(false);
        if (!isCommentAuthor && !isPostAuthor) {
            throw new ForbiddenException("You can only delete your own comments");
        }
        commentRepository.delete(comment);
        postRepository.decrementCommentCount(postId);
        log.info("Comment {} deleted on post {} by {}", commentId, postId, principal.id());
    }
}
