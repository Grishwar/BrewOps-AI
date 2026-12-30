
package com.brewops.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private SecretKey signingKey;

    private static final String TEST_SECRET =
            "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @BeforeEach
    void setUp() {

        jwtService = new JwtService();

        ReflectionTestUtils.setField(
                jwtService, "secret", TEST_SECRET);

        ReflectionTestUtils.setField(
                jwtService, "expiration", 86400000L);

        signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(TEST_SECRET));
    }

    @Test
    void expiredTokenShouldBeRejected() {

        Date now = new Date();

        Date issuedAt = new Date(now.getTime() - 120000);
        Date expiryDate = new Date(now.getTime() - 60000);

        String expiredToken = Jwts.builder()
                .subject("test@example.com")
                .claim("role", "STAFF")
                .issuedAt(issuedAt)
                .expiration(expiryDate)
                .signWith(signingKey)
                .compact();

        assertThrows(
                ExpiredJwtException.class,
                () -> jwtService.extractClaims(expiredToken)
        );

        assertFalse(
                jwtService.isTokenValid(
                        expiredToken,
                        "test@example.com")
        );
    }

    @Test
    void validTokenShouldBeAccepted() {

        String token = jwtService.generateToken(
                "test@example.com", "STAFF");

        Claims claims = jwtService.extractClaims(token);

        assertEquals(
                "test@example.com",
                claims.getSubject());

        assertTrue(
                jwtService.isTokenValid(
                        token,
                        "test@example.com"));
    }
}
