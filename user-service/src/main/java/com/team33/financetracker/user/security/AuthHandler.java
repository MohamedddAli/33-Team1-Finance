package com.team33.financetracker.user.security;

public abstract class AuthHandler {
    protected AuthHandler next;

    public void setNext(AuthHandler next) {
        this.next = next;
    }

    public abstract void handle(AuthContext ctx);

    protected void next(AuthContext ctx) {
        if (next != null && !ctx.hasError()) {
            next.handle(ctx);
        }
    }
}
