package com.team33.financetracker.user.security;

import jakarta.servlet.http.HttpServletResponse;

public class SignatureValidationHandler extends AuthHandler {
    private final JwtService jwtService;

    public SignatureValidationHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public void handle(AuthContext ctx) {
        try {
            jwtService.validateAndExtract(ctx.getToken());
            next(ctx);
        } catch (Exception e) {
            ctx.setError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid or expired token");
        }
    }
}
