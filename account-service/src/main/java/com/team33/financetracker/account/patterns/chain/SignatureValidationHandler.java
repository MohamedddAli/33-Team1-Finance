package com.team33.financetracker.account.patterns.chain;

import com.team33.financetracker.account.patterns.singleton.JwtConfigurationManager;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

public class SignatureValidationHandler extends AuthHandler {

    @Override
    public boolean handle(String token) {
        try {
            String secret = JwtConfigurationManager.getInstance().getSecret();

            Jwts.parserBuilder()
                    .setSigningKey(signingKey(secret))
                    .build()
                    .parseClaimsJws(token);

            return next == null || next.handle(token);

        } catch (Exception e) {
            return false;
        }
    }

    private SecretKey signingKey(String secret) {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret);
        } catch (IllegalArgumentException exception) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
