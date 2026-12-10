package com.eventpro.service;

import com.eventpro.entity.RefreshToken;
import com.eventpro.entity.User;
import com.eventpro.exception.InvalidTokenException;
import com.eventpro.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
public class RefreshTokenService {

    private static final long MIN_EXPIRATION_MS = Duration.ofDays(7).toMillis();
    private static final long MAX_EXPIRATION_MS = Duration.ofDays(14).toMillis();
    private static final int TOKEN_BYTES = 64;

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshExpirationMs;
    private final SecureRandom secureRandom = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, @Value("${jwt.refresh-expiration-ms}") long refreshExpirationMs) {
        if (refreshExpirationMs < MIN_EXPIRATION_MS || refreshExpirationMs > MAX_EXPIRATION_MS) {
            throw new IllegalStateException("JWT_REFRESH_EXPIRATION_MS must be between 7 and 14 days (604800000 - 1209600000 ms)");
        }
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshExpirationMs = refreshExpirationMs;
    }

    @Transactional
    public String createRefreshToken(User user) {
        return createRefreshToken(user, UUID.randomUUID().toString());
    }

    @Transactional(noRollbackFor = InvalidTokenException.class)
    public RotationResult rotate(String rawToken) {
        RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(hash(rawToken)).orElseThrow(() -> new InvalidTokenException("Refresh token invalide"));

        User user = current.getUser();

        // Reuse of a revoked token = probable theft: kill the whole session chain.
        if (current.isRevoked()) {
            log.warn("Revoked refresh token reused (user id={}, family={}), revoking the family", user.getId(), current.getFamilyId());
            refreshTokenRepository.revokeFamily(current.getFamilyId(), Instant.now());
            throw new InvalidTokenException("Refresh token révoqué");
        }

        if (current.isExpired()) {
            current.revoke();
            throw new InvalidTokenException("Refresh token expiré");
        }

        if (!user.isEnabled()) {
            refreshTokenRepository.revokeFamily(current.getFamilyId(), Instant.now());
            throw new InvalidTokenException("Compte désactivé");
        }

        current.revoke();
        String newRawToken = createRefreshToken(user, current.getFamilyId());
        return new RotationResult(user, newRawToken);
    }

    @Transactional
    public void revoke(String rawToken) {
        refreshTokenRepository.findByTokenHash(hash(rawToken)).ifPresent(token -> refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now()));
    }

    @Transactional
    public void revokeAllForUser(Long userId) {
        refreshTokenRepository.revokeAllActiveForUser(userId, Instant.now());
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeOldTokens() {
        int deleted = refreshTokenRepository.deleteExpiredOrRevokedBefore(Instant.now().minus(Duration.ofDays(1)));
        if (deleted > 0) {
            log.info("Purged {} expired/revoked refresh tokens", deleted);
        }
    }

    public long getRefreshExpirationMs() {
        return refreshExpirationMs;
    }

    private String createRefreshToken(User user, String familyId) {
        String rawToken = generateRawToken();
        RefreshToken entity = RefreshToken.builder().tokenHash(hash(rawToken)).familyId(familyId).user(user).expiresAt(Instant.now().plusMillis(refreshExpirationMs)).build();
        refreshTokenRepository.save(entity);
        return rawToken;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public record RotationResult(User user, String refreshToken) {
    }
}