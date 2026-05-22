package com.team33.financetracker.user.security;

import com.team33.financetracker.user.config.JwtConfigurationManager;
import com.team33.financetracker.user.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

    private final JwtConfigurationManager configurationManager;

    public JwtService() {
        this.configurationManager = JwtConfigurationManager.getInstance();
    }

    public String generateToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", user.getEmail());
        claims.put("uid", user.getId());
        claims.put("role", user.getRole().name());

        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + configurationManager.getExpirationMs()))
                .signWith(signingKey())
                .compact();
    }

    public ParsedToken validateAndExtract(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new ParsedToken(
                subject(claims),
                firstLongClaim(claims, "uid", "userId", "user_id", "id"),
                readStringClaim(claims, "role")
        );
    }

    public long getExpirationMs() {
        return configurationManager.getExpirationMs();
    }

    private SecretKey signingKey() {
        byte[] keyBytes = decodeSecret(configurationManager.getSecret());
        return Keys.hmacShaKeyFor(keyBytes);
    }

    private byte[] decodeSecret(String secret) {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (IllegalArgumentException exception) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }

        if (keyBytes.length < 32) {
            keyBytes = Arrays.copyOf(keyBytes, 32);
        }

        return keyBytes;
    }

    private String subject(Claims claims) {
        String subject = claims.getSubject();
        return subject == null || subject.isBlank() ? readStringClaim(claims, "email") : subject;
    }

    private String readStringClaim(Claims claims, String name) {
        Object value = claims.get(name);
        return value == null ? null : value.toString();
    }

    private Long readLongClaim(Claims claims, String name) {
        Object value = claims.get(name);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }

        return Long.parseLong(value.toString());
    }

    private Long firstLongClaim(Claims claims, String... names) {
        for (String name : names) {
            Long value = readLongClaim(claims, name);
            if (value != null) {
                return value;
            }
        }
        String subject = claims.getSubject();
        if (subject != null && subject.matches("\\d+")) {
            return Long.parseLong(subject);
        }
        return null;
    }

    public record ParsedToken(String subject, Long uid, String role) {
    }
}
