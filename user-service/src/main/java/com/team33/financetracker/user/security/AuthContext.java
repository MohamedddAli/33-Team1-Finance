package com.team33.financetracker.user.security;

import com.team33.financetracker.user.model.User;
import jakarta.servlet.http.HttpServletRequest;

public class AuthContext {
    private final HttpServletRequest request;
    private String token;
    private User user;
    private String requiredRole;
    private int errorStatus = 0;
    private String errorMessage;

    public AuthContext(HttpServletRequest request) {
        this.request = request;
    }

    public HttpServletRequest getRequest() {
        return request;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getRequiredRole() {
        return requiredRole;
    }

    public void setRequiredRole(String requiredRole) {
        this.requiredRole = requiredRole;
    }

    public int getErrorStatus() {
        return errorStatus;
    }

    public void setError(int status, String message) {
        this.errorStatus = status;
        this.errorMessage = message;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean hasError() {
        return errorStatus != 0;
    }
}
