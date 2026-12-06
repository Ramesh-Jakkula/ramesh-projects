package com.social.userservice.repository;


import com.social.common.enums.AccountVisibility;
import com.social.userservice.entity.UserSettings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSettingsRepository extends JpaRepository<UserSettings, UUID> {

    Optional<UserSettings> findByUserId(UUID userId);

    List<UserSettings> findByVisibilityAndUserIdIn(AccountVisibility visibility, Collection<UUID> userIds);
}
