package com.team33.financetracker.budget.security;

public abstract class AuthHandler {

    private AuthHandler next;

    public AuthHandler setNext(AuthHandler next) {
        this.next = next;
        return next;
    }

    public final void handle(AuthContext ctx) {
        if (!ctx.hasError()) {
            doHandle(ctx);
        }
        if (!ctx.hasError() && next != null) {
            next.handle(ctx);
        }
    }

    protected abstract void doHandle(AuthContext ctx);
}
