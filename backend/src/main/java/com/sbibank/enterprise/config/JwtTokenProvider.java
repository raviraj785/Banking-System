package com.sbibank.enterprise.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private static final String ISSUER = "alder-banking-simulator";
    private final SecretKey key;
    private final JwtParser parser;

    public JwtTokenProvider(@Value("${jwt.secret}") String secret) {
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        parser = Jwts.parser().verifyWith(key).requireIssuer(ISSUER).build();
    }

    public String issue(String username, UUID sessionId, String type, Instant expiresAt) {
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(username)
                .id(UUID.randomUUID().toString())
                .claim("sid", sessionId.toString())
                .claim("type", type)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(expiresAt))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token, String type) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        if (!type.equals(claims.get("type", String.class)) || claims.getSubject() == null
                || claims.getExpiration() == null || claims.getId() == null) {
            throw new JwtException("Invalid token claims");
        }
        sessionId(claims);
        return claims;
    }

    public UUID sessionId(Claims claims) {
        return UUID.fromString(claims.get("sid", String.class));
    }
}
