package com.team33.financetracker.budget.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Arrays;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtConfigurationManager configurationManager;

    public JwtService() {
        this.configurationManager = JwtConfigurationManager.getInstance();
    }

    public ParsedToken validateAndExtract(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return new ParsedToken(
                subject(claims),
                readLongClaim(claims, "uid"),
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

    public record ParsedToken(String subject, Long uid, String role) {
    }
}
