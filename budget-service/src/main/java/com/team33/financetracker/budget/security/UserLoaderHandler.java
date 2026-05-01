package com.team33.financetracker.budget.security;

public class UserLoaderHandler extends AuthHandler {

    @Override
    protected void doHandle(AuthContext ctx) {
        if (ctx.getUid() == null || ctx.getRole() == null || ctx.getRole().isBlank()) {
            ctx.unauthorized("JWT token is missing required user claims");
        }
    }
}
