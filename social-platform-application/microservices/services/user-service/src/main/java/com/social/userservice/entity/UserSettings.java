package com.social.userservice.entity;

import com.social.common.enums.AccountVisibility;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import lombok.Getter;
import lombok.Setter;

/**
 * Privacy and notification preferences for a user (1:1). The account-level
 * {@link AccountVisibility} controls who may see profile details and posts.
 * Auditing is inherited from BaseAuditableEntity.
 */
@Entity
@Table(name = "user_settings")
@Getter
@Setter
public class UserSettings extends BaseAuditableEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private AccountVisibility visibility = AccountVisibility.PUBLIC;

    @Column(name = "email_notifications", nullable = false)
    private boolean emailNotifications = true;
}
