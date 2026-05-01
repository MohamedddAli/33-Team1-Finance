package com.team33.financetracker.account.patterns.chain;

public class TokenExtractionHandler extends AuthHandler {

    @Override
    public boolean handle(String token) {
        if (token == null || token.isEmpty()) {
            return false;
        }
        return next == null || next.handle(token);
    }
}