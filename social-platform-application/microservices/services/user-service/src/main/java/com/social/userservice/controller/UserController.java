package com.social.userservice.controller;

import com.social.common.security.CurrentUser;
import com.social.common.security.UserPrincipal;
import com.social.userservice.dto.request.ChangePasswordRequest;
import com.social.userservice.dto.request.UpdatePrivacyRequest;
import com.social.userservice.dto.request.UpdateProfileRequest;
import com.social.userservice.dto.response.SimpleUserResponse;
import com.social.userservice.dto.response.UserProfileResponse;
import com.social.userservice.dto.response.UserResponse;
import com.social.userservice.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * User-facing API: own-account management and the follow graph. Identity is
 * resolved from the bearer token via @link CurrentUser; anonymous viewers
 * on public GETs are passed as {@code null}.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    /**
     * Creates the controller.
     *
     * @param userService user business logic
     */
    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * Returns the caller's own account.
     *
     * @return the account payload
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        return ResponseEntity.ok(userService.getMe(CurrentUser.require()));
    }

    /**
     * Updates the caller's profile fields.
     *
     * @param request profile fields to change
     * @return the updated account payload
     */
    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(CurrentUser.require(), request));
    }

    /**
     * Updates account visibility and notification preferences.
     *
     * @param request privacy fields to change
     * @return 204
     */
    @PutMapping("/me/privacy")
    public ResponseEntity<Void> updatePrivacy(@Valid @RequestBody UpdatePrivacyRequest request) {
        userService.updatePrivacy(CurrentUser.require(), request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Changes the caller's password and revokes all sessions.
     *
     * @param request current + new password
     * @return 204
     */
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(CurrentUser.require(), request);
        return ResponseEntity.noContent().build();
    }

    /**
     * Returns a profile decorated with viewer-specific follow state.
     *
     * @param username profile owner
     * @return the profile payload
     */
    @GetMapping("/{username}")
    public ResponseEntity<UserProfileResponse> profile(@PathVariable String username) {
        UserPrincipal viewer = CurrentUser.optional().orElse(null);
        return ResponseEntity.ok(userService.getPublicProfile(username, viewer));
    }

    /**
     * The caller follows the target user.
     *
     * @param userId target user
     * @return 204
     */
    @PostMapping("/{userId}/follow")
    public ResponseEntity<Void> follow(@PathVariable UUID userId) {
        userService.follow(CurrentUser.require(), userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * The caller unfollows the target user.
     *
     * @param userId target user
     * @return 204
     */
    @DeleteMapping("/{userId}/follow")
    public ResponseEntity<Void> unfollow(@PathVariable UUID userId) {
        userService.unfollow(CurrentUser.require(), userId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Lists a user's followers.
     *
     * @param userId owner of the follower list
     * @param page   zero-based page index
     * @param size   page size
     * @return paged follower list
     */
    @GetMapping("/{userId}/followers")
    public ResponseEntity<Page<SimpleUserResponse>> followers(@PathVariable UUID userId,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(userService.followers(userId, page, size));
    }

    /**
     * Lists the users a user follows.
     *
     * @param userId owner of the follow list
     * @param page   zero-based page index
     * @param size   page size
     * @return paged follow list
     */
    @GetMapping("/{userId}/following")
    public ResponseEntity<Page<SimpleUserResponse>> following(@PathVariable UUID userId,
                                                              @RequestParam(defaultValue = "0") int page,
                                                              @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(userService.following(userId, page, size));
    }
}
