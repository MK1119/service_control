package com.sc.common.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT utility using the jjwt library.
 * <p>
 * All methods accept/return raw {@code String} tokens and work with a
 * symmetric HMAC key derived from the configured secret string.
 */
@Slf4j
public final class JwtUtils {

    /** Default token expiration in milliseconds (24 hours) */
    private static final long DEFAULT_EXPIRATION_MS = 24 * 60 * 60 * 1000L;

    private JwtUtils() {
    }

    /**
     * Generates a JWT token for the given subject using the default expiration.
     *
     * @param secret the signing secret (must be at least 32 bytes for HS256)
     * @param subject the token subject (typically user ID)
     * @return the signed JWT string
     */
    public static String generateToken(String secret, String subject) {
        return generateToken(secret, subject, DEFAULT_EXPIRATION_MS);
    }

    /**
     * Generates a JWT token with a custom expiration.
     *
     * @param secret        the signing secret
     * @param subject       the token subject
     * @param expirationMs  expiration time in milliseconds
     * @return the signed JWT string
     */
    public static String generateToken(String secret, String subject, long expirationMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey(secret))
                .compact();
    }

    /**
     * Generates a JWT token that includes custom claims.
     *
     * @param secret        the signing secret
     * @param subject       the token subject
     * @param claims        additional claims to embed
     * @param expirationMs  expiration time in milliseconds
     * @return the signed JWT string
     */
    public static String generateToken(String secret, String subject,
                                       Map<String, Object> claims, long expirationMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey(secret))
                .compact();
    }

    /**
     * Parses and validates the token, returning its claims.
     *
     * @param secret the signing secret
     * @param token  the JWT string
     * @return the parsed claims
     * @throws io.jsonwebtoken.JwtException if the token is invalid or expired
     */
    public static Claims parseToken(String secret, String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey(secret))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Returns the subject (user ID) from the token.
     *
     * @param secret the signing secret
     * @param token  the JWT string
     * @return the token subject
     */
    public static String getSubject(String secret, String token) {
        return parseToken(secret, token).getSubject();
    }

    /**
     * Validates a token by attempting to parse it.
     * <p>
     * Returns {@code true} if parsing succeeds, {@code false} on any error
     * (expired, malformed, signature mismatch, etc.).
     *
     * @param secret the signing secret
     * @param token  the JWT string
     * @return {@code true} if the token is valid and not expired
     */
    public static boolean validateToken(String secret, String token) {
        try {
            parseToken(secret, token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("JWT token expired: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.warn("JWT validation failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks whether the token is expired without throwing an exception.
     *
     * @param secret the signing secret
     * @param token  the JWT string
     * @return {@code true} if the token is expired
     */
    public static boolean isTokenExpired(String secret, String token) {
        try {
            Claims claims = parseToken(secret, token);
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        } catch (Exception e) {
            log.warn("Error checking token expiration: {}", e.getMessage());
            return true;
        }
    }

    /**
     * Derives a symmetric HMAC key from the secret string.
     * <p>
     * The secret must be at least 32 bytes (256 bits) for HS256.
     */
    private static SecretKey getSigningKey(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
