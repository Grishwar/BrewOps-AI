
package com.brewops.backend.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final long CLOCK_SKEW_MILLIS = 60_000L;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    // Generate signing key
    private SecretKey getSigningKey() {

        return Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret)
        );
    }

    // Generate JWT with token version
    public String generateToken(
            String email,
            String role,
            Long tokenVersion) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be empty");
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "Role cannot be empty");
        }

        if (tokenVersion == null || tokenVersion < 0) {
            throw new IllegalArgumentException(
                    "Invalid token version");
        }

        if (expiration <= 0) {
            throw new IllegalStateException(
                    "JWT expiration must be greater than zero");
        }

        Date now = new Date();

        Date expiryDate = new Date(
                now.getTime() + expiration
        );

        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("tokenVersion", tokenVersion)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    // Backward-compatible method for existing tests
    public String generateToken(String email, String role) {

        return generateToken(email, role, 0L);
    }

    // Extract and verify JWT claims
    public Claims extractClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT token cannot be empty");
        }

        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (claims.getSubject() == null ||
                claims.getSubject().isBlank()) {

            throw new JwtException(
                    "JWT subject is missing");
        }

        String role = claims.get("role", String.class);

        if (role == null || role.isBlank()) {
            throw new JwtException(
                    "JWT role claim is missing");
        }

        Date issuedAt = claims.getIssuedAt();
        Date expiryDate = claims.getExpiration();

        if (issuedAt == null || expiryDate == null) {
            throw new JwtException(
                    "JWT issued-at or expiration claim is missing");
        }

        // Reject tokens issued too far in the future
        long currentTime = System.currentTimeMillis();

        if (issuedAt.getTime() >
                currentTime + CLOCK_SKEW_MILLIS) {

            throw new JwtException(
                    "JWT issued-at time is in the future");
        }

        // Expiration must be after the issued-at timestamp
        if (!expiryDate.after(issuedAt)) {
            throw new JwtException(
                    "JWT expiration must be after issued-at time");
        }

        Long tokenVersion =
                claims.get("tokenVersion", Long.class);

        if (tokenVersion == null || tokenVersion < 0) {
            throw new JwtException(
                    "JWT token version is missing or invalid");
        }

        return claims;
    }

    // Validate JWT token
    public boolean isTokenValid(String token, String email) {

        try {

            if (email == null || email.isBlank()) {
                return false;
            }

            Claims claims = extractClaims(token);

            return email.equals(claims.getSubject())
                    && claims.getExpiration().after(new Date());

        } catch (JwtException | IllegalArgumentException exception) {

            return false;
        }
    }
}
