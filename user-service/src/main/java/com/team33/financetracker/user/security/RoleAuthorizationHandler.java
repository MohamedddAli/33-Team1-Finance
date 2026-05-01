package com.team33.financetracker.user.security;

import jakarta.servlet.http.HttpServletResponse;

public class RoleAuthorizationHandler extends AuthHandler {
    @Override
    public void handle(AuthContext ctx) {
        if (ctx.getRequiredRole() == null || ctx.getRequiredRole().isBlank()) {
            next(ctx);
            return;
        }

        if (ctx.getUser() == null || !ctx.getRequiredRole().equals(ctx.getUser().getRole().name())) {
            ctx.setError(HttpServletResponse.SC_FORBIDDEN, "Insufficient role");
            return;
        }

        next(ctx);
    }
}
