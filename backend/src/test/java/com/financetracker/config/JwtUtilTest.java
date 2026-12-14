package com.financetracker.config;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.io.Encoders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private static final String SECRET = Encoders.BASE64.encode(
            "a-long-enough-secret-key-for-jwt-signing-32-bytes".getBytes());
    private JwtUtil jwtUtil;
    private UserDetails user;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secretKey", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "jwtExpiration", 60_000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpiration", 7 * 24 * 60 * 60 * 1000L);
        user = User.withUsername("ada@example.com").password("encoded").authorities("ROLE_USER").build();
    }

    @Test
    void generatesAccessAndRefreshTokensForTheUsername() {
        String access = jwtUtil.generateAccessToken(user);
        String refresh = jwtUtil.generateRefreshToken(user);

        assertEquals(user.getUsername(), jwtUtil.extractUsername(access));
        assertEquals(user.getUsername(), jwtUtil.extractUsername(refresh));
        assertTrue(jwtUtil.isTokenValid(access, user));
        assertTrue(jwtUtil.isTokenValid(refresh, user));
        assertTrue(jwtUtil.isAccessToken(access));
        assertFalse(jwtUtil.isAccessToken(refresh));
        assertTrue(jwtUtil.isRefreshToken(refresh));
        assertFalse(jwtUtil.isRefreshToken(access));
        assertEquals(60_000L, jwtUtil.getJwtExpiration());
    }

    @Test
    void rejectsExpiredTokensAndTokensForAnotherUser() {
        String expired = signedToken(user.getUsername(), System.currentTimeMillis() - 2_000);
        String valid = jwtUtil.generateAccessToken(user);
        UserDetails anotherUser = User.withUsername("other@example.com")
                .password("encoded").authorities("ROLE_USER").build();

        assertTrue(jwtUtil.isTokenExpired(expired));
        assertFalse(jwtUtil.isTokenValid(expired, user));
        assertFalse(jwtUtil.isTokenValid(valid, anotherUser));
    }

    @Test
    void rejectsTamperedOrMalformedToken() {
        String valid = jwtUtil.generateAccessToken(user);
        String tampered = valid.substring(0, valid.length() - 2) + "xx";

        assertThrows(RuntimeException.class, () -> jwtUtil.extractUsername("not-a-jwt"));
        assertThrows(RuntimeException.class, () -> jwtUtil.extractUsername(tampered));
    }

    private String signedToken(String subject, long expirationMillis) {
        SecretKey key = Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET));
        return Jwts.builder()
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis() - 10_000))
                .expiration(new Date(expirationMillis))
                .signWith(key)
                .compact();
    }
}
