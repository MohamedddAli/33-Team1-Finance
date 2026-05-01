package com.team33.financetracker.budget.security;

import java.util.Locale;
import java.util.Set;

public class RoleAuthorizationHandler extends AuthHandler {

    private static final Set<String> ALLOWED_ROLES = Set.of("PERSONAL", "BUSINESS", "ADMIN");

    @Override
    protected void doHandle(AuthContext ctx) {
        String role = ctx.getRole().trim().toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(role)) {
            ctx.forbidden("Role is not allowed to access budget-service");
            return;
        }

        ctx.setRole(role);
    }
}
