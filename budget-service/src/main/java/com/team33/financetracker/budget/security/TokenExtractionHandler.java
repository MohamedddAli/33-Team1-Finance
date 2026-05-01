package com.team33.financetracker.budget.security;

public class TokenExtractionHandler extends AuthHandler {

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doHandle(AuthContext ctx) {
        String authorization = ctx.getRequest().getHeader("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            ctx.unauthorized("Missing or invalid Authorization header");
            return;
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (token.isBlank()) {
            ctx.unauthorized("Missing JWT token");
            return;
        }

        ctx.setToken(token);
    }
}
