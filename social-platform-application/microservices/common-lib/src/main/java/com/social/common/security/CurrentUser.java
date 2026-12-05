package com.social.common.security;

import com.social.common.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/**
 * Resolves the authenticated caller in any service that registers the
 * common-lib {@link JwtAuthenticationFilter}. Each service's JWT filter
 * populates the security context from the bearer token's claims, so no
 * HTTP hop or user-service round trip is needed to know "who is calling".
 *
 * <p>Usage:
 * <pre>
 *     UserPrincipal me = CurrentUser.require();
 *     UserPrincipal viewer = CurrentUser.optional().orElse(null);
 * </pre>
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    /**
     * Returns the authenticated caller or throws 401-shaped
     * {@link UnauthorizedException} when unauthenticated, for endpoints the
     * security chain already protects.
     *
     * @return the current principal
     */
    public static UserPrincipal require() {
        return optional().orElseThrow(() -> new UnauthorizedException("Authentication required"));
    }

    /**
     * Returns the authenticated caller as an {@link Optional}; empty for
     * anonymous requests on permitAll endpoints.
     *
     * @return optional current principal
     */
    public static Optional<UserPrincipal> optional() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return Optional.of(principal);
        }
        return Optional.empty();
    }
}
