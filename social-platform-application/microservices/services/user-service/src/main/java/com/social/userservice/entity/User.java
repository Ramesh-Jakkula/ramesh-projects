package com.social.userservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;
import com.social.common.enums.UserStatus;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
/**
 * Credential owner account. The optimistic-lock version column detects
 * concurrent password/profile mutations: two overlapping transactions
 * touching the same user row cannot silently overwrite each other
 * second flush fails with ObjectOptimisticLockingFailureException.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
public class User extends BaseAuditableEntity {

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "password", nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status = UserStatus.ACTIVE;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
