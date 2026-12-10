package com.eventpro.service;

import com.eventpro.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private static final int MIN_SECRET_BYTES = 32; // 256 bits
    private static final String ALGORITHM = "HS256";
    public static final String CLAIM_USER_ID = "uid";
    public static final String CLAIM_ROLE = "role";

    private final SecretKey signingKey;
    private final long accessExpirationMs;
    private final String issuer;

    public JwtService(@Value("${jwt.secret}") String secret, @Value("${jwt.access-expiration-ms}") long accessExpirationMs, @Value("${jwt.issuer:eventpro-api}") String issuer) {

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET is not defined");
        }

        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET must be Base64-encoded (generate it with: openssl rand -base64 64)", e);
        }

        if (keyBytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must contain at least 256 bits (32 bytes), got " + (keyBytes.length * 8) + " bits");
        }
        if (accessExpirationMs <= 0) {
            throw new IllegalStateException("JWT_ACCESS_EXPIRATION_MS must be positive");
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessExpirationMs = accessExpirationMs;
        this.issuer = issuer;
    }

    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        return Jwts.builder().id(UUID.randomUUID().toString()).issuer(issuer).subject(principal.getUsername()).claim(CLAIM_USER_ID, principal.getId()).claim(CLAIM_ROLE, principal.getRole().name()).issuedAt(Date.from(now)).expiration(Date.from(now.plusMillis(accessExpirationMs))).signWith(signingKey, Jwts.SIG.HS256).compact();
    }

    public Claims parseAndValidate(String token) {
        Jws<Claims> jws = Jwts.parser().verifyWith(signingKey).requireIssuer(issuer).clockSkewSeconds(30).build().parseSignedClaims(token);

        if (!ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
            throw new UnsupportedJwtException("Unexpected JWT algorithm");
        }
        return jws.getPayload();
    }

    public String extractUsername(String token) {
        return parseAndValidate(token).getSubject();
    }

    public long getAccessExpirationMs() {
        return accessExpirationMs;
    }
}