package com.social.userservice.controller;

import com.social.userservice.dto.response.UserResponse;
import com.social.userservice.service.ProfileVisibilityService;
import com.social.userservice.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Internal endpoints used by other services (post-service, feed-service,
 * notification-service) for machine-to-machine reads. They are deliberately
 * NOT routed by the API gateway and are protected by network isolation:
 * nothing outside the service network should be able to reach port 8081.
 */
@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserService userService;
    private final ProfileVisibilityService profileVisibilityService;

    /**
     * Creates the controller.
     *
     * @param userService              user business logic
     * @param profileVisibilityService account visibility policy
     */
    public InternalUserController(UserService userService,
                                  ProfileVisibilityService profileVisibilityService) {
        this.userService = userService;
        this.profileVisibilityService = profileVisibilityService;
    }

    /**
     * Fetches a user projection by id.
     *
     * @param userId user id
     * @return the user payload
     */
    @GetMapping("/{userId}")
    public UserResponse user(@PathVariable UUID userId) {
        return userService.getMeInternal(userId);
    }

    /**
     * Fetches the follower ids of a user.
     *
     * @param userId user id
     * @return follower ids
     */
    @GetMapping("/{userId}/follower-ids")
    public List<UUID> followerIds(@PathVariable UUID userId) {
        return userService.followerIdsInternal(userId);
    }

    /**
     * Returns the subset of author ids whose content the viewer must NOT
     * see (PRIVATE accounts the viewer does not follow). Callers omit the
     * viewerId for anonymous viewers.
     *
     * @param viewerId  viewer id, optional
     * @param authorIds candidate author ids
     * @return ids to hide from the viewer
     */
    @GetMapping("/visibility/restricted")
    public List<UUID> restricted(@RequestParam(value = "viewerId", required = false) UUID viewerId,
                                 @RequestParam("authorIds") List<UUID> authorIds) {
        return profileVisibilityService.restrictedAmong(authorIds, viewerId);
    }
}
