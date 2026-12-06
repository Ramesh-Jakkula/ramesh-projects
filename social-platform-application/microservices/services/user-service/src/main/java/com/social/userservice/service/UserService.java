package com.social.userservice.service;

import com.social.common.security.UserPrincipal;
import com.social.userservice.dto.request.ChangePasswordRequest;
import com.social.userservice.dto.request.UpdatePrivacyRequest;
import com.social.userservice.dto.request.UpdateProfileRequest;
import com.social.userservice.dto.response.SimpleUserResponse;
import com.social.userservice.dto.response.UserProfileResponse;
import com.social.userservice.dto.response.UserResponse;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface UserService {

    UserResponse getMe(UserPrincipal principal);

    UserResponse getMeInternal(UUID userId);

    UserProfileResponse getPublicProfile(String username, UserPrincipal viewer);

    UserProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest request);

    void updatePrivacy(UserPrincipal principal, UpdatePrivacyRequest request);

    void changePassword(UserPrincipal principal, ChangePasswordRequest request);

    void follow(UserPrincipal principal, UUID targetUserId);

    void unfollow(UserPrincipal principal, UUID targetUserId);

    Page<SimpleUserResponse> followers(UUID userId, int page, int size);

    Page<SimpleUserResponse> following(UUID userId, int page, int size);

    List<UUID> followerIdsInternal(UUID userId);
}
