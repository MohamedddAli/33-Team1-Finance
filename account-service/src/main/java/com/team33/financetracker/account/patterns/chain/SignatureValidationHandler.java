package com.team33.financetracker.account.patterns.chain;

import io.jsonwebtoken.Jwts;
import com.team33.financetracker.account.patterns.singleton.JwtConfigurationManager;

public class SignatureValidationHandler extends AuthHandler {

    @Override
    public boolean handle(String token) {
        try {
            String secret = JwtConfigurationManager.getInstance().getSecret();

            Jwts.parserBuilder()
                    .setSigningKey(secret.getBytes())
                    .build()
                    .parseClaimsJws(token);

            return next == null || next.handle(token);

        } catch (Exception e) {
            return false;
        }
    }
}