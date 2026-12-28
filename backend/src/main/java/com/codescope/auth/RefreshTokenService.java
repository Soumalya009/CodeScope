package com.codescope.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    static final Duration LIFETIME = Duration.ofDays(7);

    record Rotated(UUID userId, String token) {
    }

    private final RefreshTokenRepository tokens;
    private final SecureRandom random = new SecureRandom();

    RefreshTokenService(RefreshTokenRepository tokens) {
        this.tokens = tokens;
    }

    @Transactional
    public String issue(UUID userId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new RefreshToken(userId, hash(raw), Instant.now().plus(LIFETIME)));
        return raw;
    }

    @Transactional
    public Optional<Rotated> rotate(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        RefreshToken token = tokens.findByTokenHash(hash(raw)).orElse(null);
        Instant now = Instant.now();
        if (token == null || token.getExpiresAt().isBefore(now)) {
            return Optional.empty();
        }
        if (tokens.revoke(token.getId(), now) == 0) {
            tokens.revokeAll(token.getUserId(), now);
            return Optional.empty();
        }
        return Optional.of(new Rotated(token.getUserId(), issue(token.getUserId())));
    }

    @Transactional
    public void revoke(String raw) {
        if (raw != null) {
            tokens.findByTokenHash(hash(raw))
                    .ifPresent(t -> tokens.revoke(t.getId(), Instant.now()));
        }
    }

    private static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
