package com.social.postservice.service;

import com.social.common.security.UserPrincipal;
import com.social.postservice.dto.request.CreatePostRequest;
import com.social.postservice.dto.response.PostResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface PostService {

    PostResponse create(UserPrincipal principal, CreatePostRequest request);

    PostResponse get(UUID postId, UserPrincipal viewer);

    PostResponse update(UserPrincipal principal, UUID postId, CreatePostRequest request);

    void delete(UserPrincipal principal, UUID postId);

    Page<PostResponse> byAuthor(UUID authorId, int page, int size, UserPrincipal viewer);

    Page<PostResponse> publicTimeline(int page, int size, UserPrincipal viewer);

    void like(UserPrincipal principal, UUID postId);

    void unlike(UserPrincipal principal, UUID postId);
}
