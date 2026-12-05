package com.social.userservice.service.impl;

import com.social.common.enums.AccountVisibility;
import com.social.common.exception.DuplicateResourceException;
import com.social.common.exception.ForbiddenException;
import com.social.common.exception.ResourceNotFoundException;
import com.social.common.security.UserPrincipal;
import com.social.userservice.dto.request.ChangePasswordRequest;
import com.social.userservice.dto.request.UpdatePrivacyRequest;
import com.social.userservice.dto.request.UpdateProfileRequest;
import com.social.userservice.dto.response.BasicProfileResponse;
import com.social.userservice.dto.response.SimpleUserResponse;
import com.social.userservice.dto.response.UserProfileResponse;
import com.social.userservice.dto.response.UserResponse;
import com.social.userservice.entity.Follow;
import com.social.userservice.entity.User;
import com.social.userservice.entity.UserProfile;
import com.social.userservice.entity.UserSettings;
import com.social.userservice.kafka.UserEventPublisher;
import com.social.userservice.mapper.UserMapper;
import com.social.userservice.repository.FollowRepository;
import com.social.userservice.repository.RefreshTokenRepository;
import com.social.userservice.repository.UserProfileRepository;
import com.social.userservice.repository.UserRepository;
import com.social.userservice.repository.UserSettingsRepository;
import com.social.userservice.service.PublicProfileCatalog;
import com.social.userservice.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Profile, privacy and follow-graph use cases. Public profile data is
 * cached in Redis (publicProfiles); follow-state overlays are computed per
 * request and never cached. PRIVATE account visibility is enforced here:
 * non-followers see neither profile details (bio) nor, via the internal
 * restricted-author endpoint, the account's posts. Follow/unfollow emit
 * FollowEvents through the transactional outbox.
 */
@Slf4j
@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final FollowRepository followRepository;
    private final PublicProfileCatalog publicProfileCatalog;
    private final PasswordEncoder passwordEncoder;
    private final UserEventPublisher userEventPublisher;
    private final UserMapper userMapper;

    /**
     * Creates the service.
     *
     * @param userRepository         account repository
     * @param userProfileRepository  profile repository
     * @param userSettingsRepository settings repository
     * @param refreshTokenRepository refresh-token repository
     * @param followRepository       follow-graph repository
     * @param publicProfileCatalog   cached profile projection loader
     * @param passwordEncoder        BCrypt encoder
     * @param userEventPublisher     outbox-backed event publisher
     * @param userMapper             entity/response mapper
     */
    public UserServiceImpl(UserRepository userRepository,
                           UserProfileRepository userProfileRepository,
                           UserSettingsRepository userSettingsRepository,
                           RefreshTokenRepository refreshTokenRepository,
                           FollowRepository followRepository,
                           PublicProfileCatalog publicProfileCatalog,
                           PasswordEncoder passwordEncoder,
                           UserEventPublisher userEventPublisher,
                           UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.followRepository = followRepository;
        this.publicProfileCatalog = publicProfileCatalog;
        this.passwordEncoder = passwordEncoder;
        this.userEventPublisher = userEventPublisher;
        this.userMapper = userMapper;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public UserResponse getMe(UserPrincipal principal) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toUserResponse(user);
    }

    /** {@inheritDoc} Internal API used by other services. */
    @Override
    @Transactional(readOnly = true)
    public UserResponse getMeInternal(UUID userId) {
        return userRepository.findById(userId)
                .map(userMapper::toUserResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /**
     * {@inheritDoc}
     * Cache holds only viewer-independent fields; followsYou/youFollow and
     * PRIVATE-account restriction are appended afterwards so per-viewer state
     * can never be poisoned.
     */
    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getPublicProfile(String username, UserPrincipal viewer) {
        BasicProfileResponse base = publicProfileCatalog.get(username);

        boolean self = viewer != null && viewer.id().equals(base.userId());
        boolean youFollow = !self && viewer != null
                && followRepository.existsByFollowerIdAndFolloweeId(viewer.id(), base.userId());
        boolean followsYou = !self && viewer != null
                && followRepository.existsByFollowerIdAndFolloweeId(base.userId(), viewer.id());

        boolean restricted = !self && base.visibility() == AccountVisibility.PRIVATE
                && (viewer == null || !youFollow);

        return new UserProfileResponse(
                base.userId(),
                base.username(),
                base.firstName(),
                base.lastName(),
                restricted ? null : base.bio(),
                base.avatarUrl(),
                base.visibility().name(),
                base.followerCount(),
                base.followingCount(),
                followsYou,
                youFollow);
    }

    /** {@inheritDoc} Evicts the publicProfiles cache on profile change. */
    @Override
    @Transactional
    @CacheEvict(cacheNames = "publicProfiles", allEntries = true)
    public UserProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest request) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserProfile profile = userProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    UserProfile created = new UserProfile();
                    created.setUser(user);
                    return created;
                });

        if (request.firstName() != null) {
            profile.setFirstName(request.firstName());
        }
        if (request.lastName() != null) {
            profile.setLastName(request.lastName());
        }
        if (request.bio() != null) {
            profile.setBio(request.bio());
        }
        if (request.avatarUrl() != null) {
            profile.setAvatarUrl(request.avatarUrl());
        }
        if (request.dateOfBirth() != null) {
            profile.setDateOfBirth(request.dateOfBirth());
        }
        profile = userProfileRepository.save(profile);
        log.info("Updated profile for userId={}", user.getId());

        AccountVisibility visibility = userSettingsRepository.findByUserId(user.getId())
                .map(UserSettings::getVisibility)
                .orElse(AccountVisibility.PUBLIC);

        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                profile.getFirstName(),
                profile.getLastName(),
                profile.getBio(),
                profile.getAvatarUrl(),
                visibility.name(),
                followRepository.countByFolloweeId(user.getId()),
                followRepository.countByFollowerId(user.getId()),
                false,
                false);
    }

    /** {@inheritDoc} Evicts the publicProfiles cache on privacy change. */
    @Override
    @Transactional
    @CacheEvict(cacheNames = "publicProfiles", allEntries = true)
    public void updatePrivacy(UserPrincipal principal, UpdatePrivacyRequest request) {
        UserSettings settings = userSettingsRepository.findByUserId(principal.id())
                .orElseGet(() -> {
                    User user = userRepository.findById(principal.id())
                            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
                    UserSettings created = new UserSettings();
                    created.setUser(user);
                    return created;
                });
        if (request.visibility() != null) {
            settings.setVisibility(request.visibility());
        }
        if (request.emailNotifications() != null) {
            settings.setEmailNotifications(request.emailNotifications());
        }
        userSettingsRepository.save(settings);
        log.info("Updated privacy for userId={} visibility={}", principal.id(), settings.getVisibility());
    }

    /**
     * {@inheritDoc}
     * Revokes every refresh token so other device sessions are forced to
     * re-authenticate with the new password.
     */
    @Override
    @Transactional
    public void changePassword(UserPrincipal principal, ChangePasswordRequest request) {
        User user = userRepository.findById(principal.id())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ForbiddenException("Current password is incorrect");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.deleteByUserId(user.getId());
        log.info("Password changed, sessions invalidated for userId={}", user.getId());
    }

    /**
     * {@inheritDoc}
     * Idempotent: re-following an already-followed user is accepted and
     * returns 204 without publishing a duplicate event. Self-follow is 400.
     */
    @Override
    @Transactional
    public void follow(UserPrincipal principal, UUID targetUserId) {
        if (principal.id().equals(targetUserId)) {
            throw new IllegalArgumentException("You cannot follow yourself");
        }
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (followRepository.existsByFollowerIdAndFolloweeId(principal.id(), targetUserId)) {
            return;
        }
        Follow follow = new Follow();
        follow.setFollowerId(principal.id());
        follow.setFolloweeId(target.getId());
        followRepository.save(follow);
        userEventPublisher.publishFollow(principal.id(), principal.username(),
                target.getId(), target.getUsername(), false);
        log.info("userId={} followed userId={}", principal.id(), target.getId());
    }

    /** {@inheritDoc} Publishing UNFOLLOWED only when a follow row existed. */
    @Override
    @Transactional
    public void unfollow(UserPrincipal principal, UUID targetUserId) {
        followRepository.findByFollowerIdAndFolloweeId(principal.id(), targetUserId)
                .ifPresent(follow -> {
                    followRepository.delete(follow);
                    userRepository.findById(targetUserId).ifPresent(target ->
                            userEventPublisher.publishFollow(principal.id(), principal.username(),
                                    target.getId(), target.getUsername(), true));
                    log.info("userId={} unfollowed userId={}", principal.id(), targetUserId);
                });
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public Page<SimpleUserResponse> followers(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending());
        Page<UUID> ids = followRepository.findFollowerIdsPaged(userId, pageable);
        return toSimpleUserPage(ids, pageable);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public Page<SimpleUserResponse> following(UUID userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending());
        Page<UUID> ids = followRepository.findFolloweeIds(userId, pageable);
        return toSimpleUserPage(ids, pageable);
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<UUID> followerIdsInternal(UUID userId) {
        return followRepository.findFollowerIds(userId);
    }

    /**
     * Materializes a page of user ids as simple responses.
     *
     * @param idPage   paged user ids
     * @param pageable original paging request
     * @return paged simple user list
     */
    private Page<SimpleUserResponse> toSimpleUserPage(Page<UUID> idPage, Pageable pageable) {
        Map<UUID, User> usersById = new HashMap<>();
        userRepository.findAllById(idPage.getContent()).forEach(user -> usersById.put(user.getId(), user));
        List<SimpleUserResponse> content = idPage.getContent().stream()
                .map(usersById::get)
                .filter(java.util.Objects::nonNull)
                .map(user -> new SimpleUserResponse(user.getId(), user.getUsername(), null))
                .toList();
        return new PageImpl<>(content, pageable, idPage.getTotalElements());
    }
}
