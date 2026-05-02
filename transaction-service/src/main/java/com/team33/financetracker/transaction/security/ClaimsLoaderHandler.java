package com.team33.financetracker.transaction.security;

import jakarta.servlet.http.HttpServletResponse;

public class ClaimsLoaderHandler extends AuthHandler {

    private final JwtService jwtService;

    public ClaimsLoaderHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void handle(AuthContext ctx) {
        try {
            JwtService.ParsedToken parsed = jwtService.validateAndExtract(ctx.getToken());
            ctx.setUserId(parsed.uid());
            ctx.setRole(parsed.role());
            next(ctx);
        } catch (Exception e) {
            ctx.setError(HttpServletResponse.SC_UNAUTHORIZED, "Failed to extract token claims");
        }
    }
}
