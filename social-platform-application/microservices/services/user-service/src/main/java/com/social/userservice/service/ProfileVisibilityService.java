package com.social.userservice.service;


import com.social.common.enums.AccountVisibility;
import com.social.userservice.entity.UserSettings;
import com.social.userservice.repository.FollowRepository;
import com.social.userservice.repository.UserSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Answers which of these accounts may this viewer NOT see? the single
 * source of visibility policy for cross-service enforcement. An account is
 * restricted for a viewer exactly when it is PRIVATE and the viewer is
 * neither the owner nor a follower.
 */
@Service
public class ProfileVisibilityService {

    private final UserSettingsRepository userSettingsRepository;
    private final FollowRepository followRepository;

    /**
     * Creates the service.
     *
     * @param userSettingsRepository settings repository
     * @param followRepository       follow-graph repository
     */
    public ProfileVisibilityService(UserSettingsRepository userSettingsRepository,
                                    FollowRepository followRepository) {
        this.userSettingsRepository = userSettingsRepository;
        this.followRepository = followRepository;
    }

    /**
     * Filters the candidate ids down to those hidden from the viewer.
     *
     * @param candidateUserIds ids to check (bounded, at most one page of them)
     * @param viewerId         authenticated viewer, or {@code null} for anonymous
     * @return subset of candidates the viewer must not see
     */
    @Transactional(readOnly = true)
    public List<UUID> restrictedAmong(List<UUID> candidateUserIds, UUID viewerId) {
        List<UUID> privateIds = userSettingsRepository
                .findByVisibilityAndUserIdIn(AccountVisibility.PRIVATE, candidateUserIds)
                .stream()
                .map(UserSettings::getUser)
                .map(user -> user.getId())
                .toList();
        return privateIds.stream()
                .filter(id -> viewerId == null
                        || (!id.equals(viewerId)
                            && !followRepository.existsByFollowerIdAndFolloweeId(viewerId, id)))
                .toList();
    }
}
