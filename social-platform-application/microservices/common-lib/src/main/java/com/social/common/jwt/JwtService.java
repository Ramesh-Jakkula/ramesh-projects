package com.social.common.jwt;

import com.social.common.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

public class JwtService {

    private final SecretKey key;
    private final long accessTtlSeconds;

    public JwtService(JwtProperties properties) {
        byte[] keyBytes = decodeSecret(properties.secret());
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.accessTtlSeconds = properties.accessTtlSeconds();
    }

    public String issueAccessToken(UUID userId, String username) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plusSeconds(accessTtlSeconds)))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Optional<UserPrincipal> parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return buildPrincipal(claims);
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private Optional<UserPrincipal> buildPrincipal(Claims claims) {
        try {
            UUID userId = UUID.fromString(claims.getSubject());
            String username = claims.get("username", String.class);
            if (username == null) {
                return Optional.empty();
            }
            return Optional.of(new UserPrincipal(userId, username));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static byte[] decodeSecret(String secret) {
        byte[] decoded = Decoders.BASE64.decode(secret);
        if (decoded.length >= 32) {
            return decoded;
        }
        return secret.getBytes(StandardCharsets.UTF_8);
    }
}
