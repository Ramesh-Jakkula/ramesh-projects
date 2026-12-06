package com.social.postservice.repository;

import com.social.postservice.entity.Like;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LikeRepository extends JpaRepository<Like, UUID> {

    boolean existsByPostIdAndUserId(UUID postId, UUID userId);

    Optional<Like> findByPostIdAndUserId(UUID postId, UUID userId);
}
