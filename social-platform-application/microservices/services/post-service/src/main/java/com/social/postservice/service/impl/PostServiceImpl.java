package com.social.postservice.service.impl;

import com.social.common.exception.DuplicateResourceException;
import com.social.common.exception.ForbiddenException;
import com.social.common.exception.ResourceNotFoundException;
import com.social.common.security.UserPrincipal;
import com.social.postservice.client.UserServiceClient;
import com.social.postservice.config.CacheConfig;
import com.social.postservice.dto.request.CreatePostRequest;
import com.social.postservice.dto.response.PostResponse;
import com.social.postservice.entity.Post;
import com.social.postservice.entity.PostVisibility;
import com.social.postservice.kafka.PostEventPublisher;
import com.social.postservice.repository.LikeRepository;
import com.social.postservice.repository.PostRepository;
import com.social.postservice.service.PostService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Post business logic: CRUD with ownership checks, like/unlike with
 * denormalized counters, Redis caching of single-post reads, optimistic
 * locking surfaced as 409 on concurrent modification, and account-level
 * PRIVATE visibility enforced on list endpoints via user-service.
 */
@Slf4j
@Service
public class PostServiceImpl implements PostService {

    private final PostRepository postRepository;
    private final LikeRepository likeRepository;
    private final PostEventPublisher postEventPublisher;
    private final UserServiceClient userServiceClient;

    /**
     * Creates the service.
     *
     * @param postRepository     post repository
     * @param likeRepository     like repository
     * @param postEventPublisher outbox-backed event publisher
     * @param userServiceClient  resilient user lookup facade
     */
    public PostServiceImpl(PostRepository postRepository,
                           LikeRepository likeRepository,
                           PostEventPublisher postEventPublisher,
                           UserServiceClient userServiceClient) {
        this.postRepository = postRepository;
        this.likeRepository = likeRepository;
        this.postEventPublisher = postEventPublisher;
        this.userServiceClient = userServiceClient;
    }

    /**
     * Creates and publishes a post.
     */
    @Override
    @Transactional
    public PostResponse create(UserPrincipal principal, CreatePostRequest request) {
        Post post = new Post();
        post.setAuthorId(principal.id());
        post.setContent(request.content());
        post.setVisibility(parseVisibility(request.visibility()));
        post = postRepository.save(post);

        postEventPublisher.publishPostCreated(post.getId(), post.getAuthorId(), post.getContent());
        log.info("Post {} created by {}", post.getId(), principal.id());
        return toResponse(post, principal.id(), principal.username());
    }

    /**
     * Reads a single post. Anonymous reads (the frequent case) are served
     * from the {@code postById} Redis cache.
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.POST_BY_ID, key = "#postId", condition = "#viewer == null")
    public PostResponse get(UUID postId, UserPrincipal viewer) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        UUID viewerId = viewer != null ? viewer.id() : null;
        return toResponse(post, viewerId, null);
    }

    /**
     * Updates a post owned by the caller. A concurrent modification of the
     * same post is rejected with 409 via optimistic locking.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public PostResponse update(UserPrincipal principal, UUID postId, CreatePostRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        if (!post.getAuthorId().equals(principal.id())) {
            throw new ForbiddenException("You can only edit your own posts");
        }
        post.setContent(request.content());
        if (request.visibility() != null) {
            post.setVisibility(parseVisibility(request.visibility()));
        }
        try {
            post = postRepository.saveAndFlush(post);
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new DuplicateResourceException("Post was modified concurrently, please retry");
        }
        log.info("Post {} updated by {}", postId, principal.id());
        return toResponse(post, principal.id(), principal.username());
    }

    /**
     * Deletes a post owned by the caller.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public void delete(UserPrincipal principal, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        if (!post.getAuthorId().equals(principal.id())) {
            throw new ForbiddenException("You can only delete your own posts");
        }
        postRepository.delete(post);
        log.info("Post {} deleted by {}", postId, principal.id());
    }

    /**
     * Lists one author's posts. Posts of PRIVATE accounts are hidden from
     * viewers who do not follow the author (and from anonymous viewers).
     */
    @Override
    @Transactional(readOnly = true)
    public Page<PostResponse> byAuthor(UUID authorId, int page, int size, UserPrincipal viewer) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        UUID viewerId = viewer != null ? viewer.id() : null;
        List<UUID> hidden = userServiceClient.restrictedAuthors(viewerId, List.of(authorId));
        if (!hidden.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, 0);
        }
        Page<Post> posts = postRepository.findByAuthorIdOrderByCreatedAtDesc(authorId, pageable);
        return posts.map(post -> toResponse(post, viewerId, null));
    }

    /**
     * Lists all public posts, newest first, with posts of PRIVATE accounts
     * the viewer cannot see filtered out. Total counts remain page-based and
     * may include hidden entries acceptable for a listing endpoint.
     */
    @Override
    @Transactional(readOnly = true)
    public Page<PostResponse> publicTimeline(int page, int size, UserPrincipal viewer) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50));
        Page<Post> posts = postRepository.findAllByOrderByCreatedAtDesc(pageable);
        UUID viewerId = viewer != null ? viewer.id() : null;

        List<UUID> authorIds = posts.getContent().stream()
                .map(Post::getAuthorId)
                .distinct()
                .toList();
        Set<UUID> hidden = new HashSet<>(userServiceClient.restrictedAuthors(viewerId, authorIds));

        List<PostResponse> visible = posts.getContent().stream()
                .filter(post -> !hidden.contains(post.getAuthorId()))
                .map(post -> toResponse(post, viewerId, null))
                .toList();
        return new PageImpl<>(visible, pageable, posts.getTotalElements());
    }

    /**
     * Likes a post once per user and notifies the author.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public void like(UserPrincipal principal, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        if (likeRepository.existsByPostIdAndUserId(postId, principal.id())) {
            return;
        }
        com.social.postservice.entity.Like like = new com.social.postservice.entity.Like();
        like.setPostId(postId);
        like.setUserId(principal.id());
        likeRepository.save(like);
        postRepository.incrementLikeCount(postId);

        if (!post.getAuthorId().equals(principal.id())) {
            postEventPublisher.publishPostLiked(postId, post.getAuthorId(), principal.id(), principal.username());
        }
        log.info("Post {} liked by {}", postId, principal.id());
    }

    /**
     * Removes the caller's like from a post.
     */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.POST_BY_ID, key = "#postId")
    public void unlike(UserPrincipal principal, UUID postId) {
        likeRepository.findByPostIdAndUserId(postId, principal.id()).ifPresent(like -> {
            likeRepository.delete(like);
            postRepository.decrementLikeCount(postId);
            log.info("Post {} unliked by {}", postId, principal.id());
        });
    }

    /**
     * Parses a visibility string with {@code PUBLIC} as the default.
     */
    private PostVisibility parseVisibility(String value) {
        if (value == null || value.isBlank()) {
            return PostVisibility.PUBLIC;
        }
        return PostVisibility.valueOf(value.toUpperCase());
    }

    /**
     * Maps a post to its API response, resolving the author name when no
     * fallback is supplied.
     */
    private PostResponse toResponse(Post post, UUID viewerId, String fallbackUsername) {
        boolean likedByMe = viewerId != null && likeRepository.existsByPostIdAndUserId(post.getId(), viewerId);
        String authorUsername = fallbackUsername != null
                ? fallbackUsername
                : userServiceClient.getUsernameById(post.getAuthorId());
        return new PostResponse(
                post.getId(),
                post.getAuthorId(),
                authorUsername,
                post.getContent(),
                post.getVisibility().name(),
                post.getLikeCount(),
                post.getCommentCount(),
                likedByMe,
                post.getCreatedAt());
    }
}
