package com.hotel.chain.security.jwt;

import com.hotel.chain.security.CustomUserDetails;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.stream.Collectors;

@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long accessTokenExpirationMs;
    private final long refreshTokenExpirationMs;
    private final String cookieName;

    public JwtTokenProvider(
        @Value("${app.jwt.secret}") String jwtSecret,
        @Value("${app.jwt.access-token-expiration-ms:86400000}") long accessTokenExpirationMs,
        @Value("${app.jwt.refresh-token-expiration-ms:604800000}") long refreshTokenExpirationMs,
        @Value("${app.jwt.cookie-name:ACCESS_TOKEN}") String cookieName
    ) {
        this.secretKey = buildSigningKey(jwtSecret);
        this.accessTokenExpirationMs = accessTokenExpirationMs;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
        this.cookieName = cookieName;
    }

    public String generateToken(Authentication authentication, boolean rememberMe) {
        String username = authentication.getName();
        String roles = authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .collect(Collectors.joining(","));
        Integer tokenVersion = authentication.getPrincipal() instanceof CustomUserDetails custom
            ? custom.getTokenVersion()
            : null;
        long ttl = rememberMe ? refreshTokenExpirationMs : accessTokenExpirationMs;
        return buildJwt(username, roles, tokenVersion, ttl);
    }

    public String generateToken(String username, String role, boolean rememberMe) {
        long ttl = rememberMe ? refreshTokenExpirationMs : accessTokenExpirationMs;
        return buildJwt(username, role, null, ttl);
    }

    private String buildJwt(String subject, String roles, Integer tokenVersion, long ttlMs) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + ttlMs);
        var builder = Jwts.builder()
            .subject(subject)
            .claim("roles", roles)
            .issuedAt(now)
            .expiration(expiry);
        if (tokenVersion != null) {
            builder.claim("tv", tokenVersion);
        }
        return builder.signWith(secretKey).compact();
    }

    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
        return claims.getSubject();
    }

    public Integer getTokenVersionFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
        Object rawTv = claims.get("tv");
        return rawTv instanceof Number num ? num.intValue() : null;
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public long getAccessTokenExpirationMs() {
        return accessTokenExpirationMs;
    }

    public long getRefreshTokenExpirationMs() {
        return refreshTokenExpirationMs;
    }

    public String getCookieName() {
        return cookieName;
    }

    private SecretKey buildSigningKey(String rawSecret) {
        byte[] keyBytes = rawSecret != null ? rawSecret.getBytes(StandardCharsets.UTF_8) : new byte[0];
        if (keyBytes.length < 32) {
            try {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(keyBytes);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException("Không thể khởi tạo khóa ký JWT", e);
            }
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
