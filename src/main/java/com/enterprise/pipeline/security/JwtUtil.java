package com.enterprise.pipeline.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Utility class for JWT token generation, validation, and claim extraction.
 *
 * <p>The signing key is resolved from the {@code jwt.secret} property, which in turn
 * reads from the {@code JWT_SECRET} environment variable. If no secret is provided
 * (e.g. a fresh checkout with no {@code .env} file), a cryptographically secure
 * random key is generated at startup so the app still runs out-of-the-box — while
 * ensuring <b>no secret is ever committed to source control.</b> Set a stable
 * {@code JWT_SECRET} in production so tokens survive restarts.
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.expiration-ms:86400000}")
    private long expirationMs;

    private SecretKey signingKey;

    @PostConstruct
    void init() {
        if (secret == null || secret.isBlank()) {
            // No secret configured — generate a secure random one for this run only.
            this.signingKey = Jwts.SIG.HS256.key().build();
            log.warn("No 'jwt.secret' (JWT_SECRET) configured — generated a random key for this session. "
                    + "Tokens will be invalidated on restart. Set JWT_SECRET for a stable secret in production.");
        } else {
            byte[] keyBytes = decodeSecret(secret);
            this.signingKey = Keys.hmacShaKeyFor(keyBytes);
            log.info("JWT signing key loaded from configuration.");
        }
    }

    private SecretKey getSigningKey() {
        return signingKey;
    }

    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("roles", userDetails.getAuthorities().stream()
                .map(Object::toString).toList());
        return createToken(claims, userDetails.getUsername());
    }

    private String createToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return username.equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * Decodes the configured secret. Accepts a hex-encoded string (legacy format)
     * and falls back to raw UTF-8 bytes for convenience. The key must be at least
     * 256 bits (32 bytes / 64 hex chars) to satisfy HS256.
     */
    private static byte[] decodeSecret(String value) {
        String trimmed = value.trim();
        if (trimmed.length() % 2 == 0 && trimmed.matches("[0-9a-fA-F]+")) {
            return hexStringToByteArray(trimmed);
        }
        return trimmed.getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }

    private static byte[] hexStringToByteArray(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }
}
