
package com.social.common.jwt;

import com.social.common.security.UserPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder()
            .encodeToString(
                    "local-dev-secret-key-for-social-platform-must-be-at-least-256-bits-long!"
                            .getBytes(StandardCharsets.UTF_8)
            );

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, 900));
    }

    @Test
    void issuesAndParsesAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.issueAccessToken(userId, "ramesh");

        Optional<UserPrincipal> principal = jwtService.parseAccessToken(token);

        assertThat(principal).isPresent();
        assertThat(principal.get().id()).isEqualTo(userId);
        assertThat(principal.get().username()).isEqualTo("ramesh");
    }

    @Test
    void rejectsGarbageToken() {
        Optional<UserPrincipal> principal =
                jwtService.parseAccessToken("not-a-jwt");

        assertThat(principal).isEmpty();
    }

    @Test
    void rejectsTamperedToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.issueAccessToken(userId, "ramesh");
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertThat(jwtService.parseAccessToken(tampered)).isEmpty();
    }
}
