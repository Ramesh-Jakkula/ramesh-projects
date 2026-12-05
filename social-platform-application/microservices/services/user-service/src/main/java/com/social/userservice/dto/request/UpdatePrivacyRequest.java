package com.social.userservice.dto.request;

import com.social.common.enums.AccountVisibility;

/**
 * Partial update of the caller's privacy settings; omitted (null) fields keep
 * their current value.
 */
public record UpdatePrivacyRequest(
        AccountVisibility visibility,
        Boolean emailNotifications
) {
    public boolean hasAnyChange() {
        return visibility != null || emailNotifications != null;
    }
}