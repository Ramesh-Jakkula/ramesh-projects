package com.social.postservice.service;

import com.social.common.security.UserPrincipal;
import com.social.postservice.dto.request.CreateCommentRequest;
import com.social.postservice.dto.response.CommentResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface CommentService {

    CommentResponse create(UserPrincipal principal, UUID postId, CreateCommentRequest request);

    Page<CommentResponse> byPost(UUID postId, int page, int size);

    void delete(UserPrincipal principal, UUID postId, UUID commentId);
}
