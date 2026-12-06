package com.social.userservice.service;


import com.social.common.enums.AccountVisibility;
import com.social.common.exception.ResourceNotFoundException;
import com.social.userservice.dto.response.BasicProfileResponse;
import com.social.userservice.entity.User;
import com.social.userservice.entity.UserSettings;
import com.social.userservice.entity.UserProfile;
import com.social.userservice.repository.FollowRepository;
import com.social.userservice.repository.UserProfileRepository;
import com.social.userservice.repository.UserRepository;
import com.social.userservice.repository.UserSettingsRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Loads and caches the viewer-independent part of a public profile in Redis.
 * Per-viewer overlays (follow flags, restriction) are applied later, so the
 * cache can never leak one viewer's state to another.
 */
@Component
public class PublicProfileCatalog {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final FollowRepository followRepository;

    /**
     * Creates the catalog.
     *
     * @param userRepository         user repository
     * @param userProfileRepository  profile repository
     * @param userSettingsRepository settings repository (visibility source)
     * @param followRepository       follow-graph repository
     */
    public PublicProfileCatalog(UserRepository userRepository,
                                UserProfileRepository userProfileRepository,
                                UserSettingsRepository userSettingsRepository,
                                FollowRepository followRepository) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.followRepository = followRepository;
    }

    /**
     * Loads the cacheable projection for a username.
     *
     * @param username profile owner
     * @return the viewer-independent profile projection
     */
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "publicProfiles", key = "#username.toLowerCase()")
    public BasicProfileResponse get(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        UserProfile profile = userProfileRepository.findByUserId(user.getId()).orElse(null);
        AccountVisibility visibility = userSettingsRepository.findByUserId(user.getId())
                .map(UserSettings::getVisibility)
                .orElse(AccountVisibility.PUBLIC);
        return new BasicProfileResponse(
                user.getId(),
                user.getUsername(),
                profile != null ? profile.getFirstName() : null,
                profile != null ? profile.getLastName() : null,
                profile != null ? profile.getBio() : null,
                profile != null ? profile.getAvatarUrl() : null,
                visibility,
                followRepository.countByFolloweeId(user.getId()),
                followRepository.countByFollowerId(user.getId()));
    }
}
