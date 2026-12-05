package com.social.postservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Post aggregate root. Carries denormalized like/comment counters and an
 * optimistic-locking {@code version} column that detects concurrent edits.
 */
@Entity
@Table(name = "posts")
@Getter
@Setter
public class Post extends AuditableEntity {

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private PostVisibility visibility = PostVisibility.PUBLIC;

    @Column(name = "like_count", nullable = false)
    private long likeCount = 0;

    @Column(name = "comment_count", nullable = false)
    private long commentCount = 0;

    /** Optimistic lock; incremented on every update to detect lost updates. */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
