package com.social.userservice.service.impl;

import com.social.common.enums.UserStatus;
import com.social.common.exception.DuplicateResourceException;
import com.social.common.exception.ResourceNotFoundException;
import com.social.common.exception.UnauthorizedException;
import com.social.common.jwt.JwtProperties;
import com.social.common.jwt.JwtService;
import com.social.common.security.UserPrincipal;
import com.social.userservice.dto.request.LoginRequest;
import com.social.userservice.dto.request.RefreshTokenRequest;
import com.social.userservice.dto.request.RegisterRequest;
import com.social.userservice.dto.response.AuthResponse;
import com.social.userservice.dto.response.UserResponse;
import com.social.userservice.entity.RefreshToken;
import com.social.userservice.entity.User;
import com.social.userservice.entity.UserProfile;
import com.social.userservice.entity.UserSettings;
import com.social.userservice.kafka.UserEventPublisher;
import com.social.userservice.repository.RefreshTokenRepository;
import com.social.userservice.repository.UserProfileRepository;
import com.social.userservice.repository.UserRepository;
import com.social.userservice.repository.UserSettingsRepository;
import com.social.userservice.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Authentication use cases: registration, login, refresh-token rotation
 * and logout. Access tokens are stateless JWTs; refresh tokens are opaque,
 * stored in MySQL and rotated on every refresh so a replayed token tears
 * down the whole grant.
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final UserEventPublisher userEventPublisher;
    private final long refreshTtlDays;

    /**
     * Creates the auth service.
     *
     * @param userRepository         account repository
     * @param userProfileRepository  profile repository
     * @param userSettingsRepository settings repository (default visibility)
     * @param refreshTokenRepository refresh-token repository
     * @param passwordEncoder        BCrypt encoder
     * @param jwtService             access-token issuer
     * @param jwtProperties          JWT configuration
     * @param userEventPublisher     outbox-backed event publisher
     * @param refreshTtlDays         refresh-token lifetime in days
     */
    public AuthServiceImpl(UserRepository userRepository,
                           UserProfileRepository userProfileRepository,
                           UserSettingsRepository userSettingsRepository,
                           RefreshTokenRepository refreshTokenRepository,
                           PasswordEncoder passwordEncoder,
                           JwtService jwtService,
                           JwtProperties jwtProperties,
                           UserEventPublisher userEventPublisher,
                           @Value("${app.refresh-ttl-days}") long refreshTtlDays) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.userEventPublisher = userEventPublisher;
        this.refreshTtlDays = refreshTtlDays;
    }

    /**
     * {@inheritDoc}
     * Publishes USER_CREATED through the transactional outbox: the event row
     * commits atomically together with the account, so a crash between save
     * and broker publish can produce at most a delayed event, never a lost one.
     */

    @Override
    @Transactional
    public UserResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Email already registered");
        }

        if (userRepository.existsByUsername(request.username())) {
            throw new DuplicateResourceException("Username already taken");
        }

        // 1. Create user
        User user = new User();
        user.setEmail(request.email().toLowerCase());
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        // Status defaults to ACTIVE in the User entity.
        user = userRepository.save(user);

        // 2. Create user profile
        UserProfile profile = new UserProfile();
        profile.setUser(user);
        profile.setFirstName(request.firstName());
        profile.setLastName(request.lastName());
        profile.setBio(request.bio());
        profile.setAvatarUrl(request.avatarUrl());
        profile.setDateOfBirth(request.dateOfBirth());

        userProfileRepository.save(profile);

        // 3. Create default user settings
        UserSettings settings = new UserSettings();
        settings.setUser(user);

        if (request.visibility() != null) {
            settings.setVisibility(request.visibility());
        }

        userSettingsRepository.save(settings);

        // 4. Publish USER_CREATED event
        userEventPublisher.publishUserCreated(
                user.getId(),
                user.getUsername()
        );

        log.info(
                "Registered user id={} username={} visibility={}",
                user.getId(),
                user.getUsername(),
                settings.getVisibility()
        );

        // 5. Return user details only.
        // Do not generate access or refresh tokens during registration.
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getCreatedAt()
        );
    }

    /**
     * {@inheritDoc}
     * Identifies the account by email or username and validates the password
     * with BCrypt. Logs only the outcome, never the credentials.
     */
    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {

        String identifier = request.identifier().toLowerCase();

        User user = userRepository.findByEmail(identifier)
                .or(() -> userRepository.findByUsername(request.identifier()))
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invalid credentials"));

        // Validate password
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            log.warn("Failed login attempt for identifier={}", request.identifier());
            throw new UnauthorizedException("Invalid credentials");
        }

        // Validate account status
        if (user.getStatus() != UserStatus.ACTIVE) {
            log.warn(
                    "Login rejected for userId={} status={}",
                    user.getId(),
                    user.getStatus()
            );
            throw new UnauthorizedException("User account is not active");
        }

        log.info("User logged in id={} username={}", user.getId(), user.getUsername());

        return buildAuthResponse(user);
    }

    /**
     * {@inheritDoc}
     * Rotation: the presented refresh token is revoked and a fresh access +
     * refresh pair is issued. Replaying a stolen token invalidates the grant.
     */
    @Override
    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {

        RefreshToken stored = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            log.warn(
                    "Rejected refresh with expired/revoked token for userId={}",
                    stored.getUserId()
            );
            throw new UnauthorizedException("Refresh token expired or revoked");
        }

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("User no longer exists"));

        // Validate account status before issuing new tokens.
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UnauthorizedException("User account is not active");
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        log.info("Rotated refresh token for userId={}", user.getId());

        return buildAuthResponse(user);
    }

    /**
     * {@inheritDoc}
     * Revokes the refresh token if it is still known; idempotent by design.
     */
    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByToken(refreshToken).ifPresent(token -> {
            token.setRevoked(true);
            refreshTokenRepository.save(token);
            log.info("Revoked refresh token for userId={}", token.getUserId());
        });
    }

    /**
     * Issues the access + refresh pair used by every auth flow.
     *
     * @param user the authenticated account
     * @return the full auth response
     */
    private AuthResponse buildAuthResponse(User user) {
        String accessToken = jwtService.issueAccessToken(user.getId(), user.getUsername());
        String refreshToken = issueRefreshToken(user.getId());
        UserResponse userResponse = new UserResponse(
                user.getId(), user.getEmail(), user.getUsername(), user.getCreatedAt());
        return new AuthResponse("Bearer", accessToken, refreshToken,
                jwtProperties.accessTtlSeconds(), userResponse);
    }

    /**
     * Creates and stores a fresh opaque refresh token.
     *
     * @param userId account id
     * @return the raw token value handed to the client
     */
    private String issueRefreshToken(UUID userId) {
        RefreshToken token = new RefreshToken();
        token.setUserId(userId);
        token.setToken(UUID.randomUUID() + "." + UUID.randomUUID());
        token.setExpiresAt(Instant.now().plus(Duration.ofDays(refreshTtlDays)));
        token.setRevoked(false);
        refreshTokenRepository.save(token);
        return token.getToken();
    }
}
