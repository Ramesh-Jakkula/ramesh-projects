package com.social.userservice.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Follow edge between two accounts (followerId -> followeeId). Auditing
 * (createdAt/updatedAt) is inherited from BaseAuditableEntity and its
 * AuditingEntityListener; no per-entity listener declaration is needed.
 */
@Entity
@Table(name = "follows", uniqueConstraints = {
        @UniqueConstraint(name = "uk_follows_pair", columnNames = {"follower_id", "followee_id"})
})
@Getter
@Setter
public class Follow extends BaseAuditableEntity {

    @Column(name = "follower_id", nullable = false)
    private UUID followerId;

    @Column(name = "followee_id", nullable = false)
    private UUID followeeId;
}
