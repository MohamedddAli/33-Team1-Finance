package com.team33.financetracker.budget.security;

import io.jsonwebtoken.JwtException;

public class SignatureValidationHandler extends AuthHandler {

    private final JwtService jwtService;

    public SignatureValidationHandler(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doHandle(AuthContext ctx) {
        try {
            JwtService.ParsedToken parsedToken = jwtService.validateAndExtract(ctx.getToken());
            ctx.setSubject(parsedToken.subject());
            ctx.setUid(parsedToken.uid());
            ctx.setRole(parsedToken.role());
        } catch (JwtException | IllegalArgumentException exception) {
            ctx.unauthorized("Invalid or expired JWT token");
        }
    }
}
