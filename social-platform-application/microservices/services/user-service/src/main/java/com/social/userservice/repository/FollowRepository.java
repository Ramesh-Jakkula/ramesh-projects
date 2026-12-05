package com.social.userservice.repository;

import com.social.userservice.entity.Follow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FollowRepository extends JpaRepository<Follow, UUID> {

    boolean existsByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    Optional<Follow> findByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    @Query("select f.followerId from Follow f where f.followeeId = :followeeId")
    List<UUID> findFollowerIds(@Param("followeeId") UUID followeeId);

    @Query("select f.followeeId from Follow f where f.followerId = :followerId")
    Page<UUID> findFolloweeIds(@Param("followerId") UUID followerId, Pageable pageable);

    @Query("select f.followerId from Follow f where f.followeeId = :followeeId")
    Page<UUID> findFollowerIdsPaged(@Param("followeeId") UUID followeeId, Pageable pageable);

    long countByFolloweeId(UUID followeeId);

    long countByFollowerId(UUID followerId);
}
