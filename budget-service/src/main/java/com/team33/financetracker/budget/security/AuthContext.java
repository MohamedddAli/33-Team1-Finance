package com.team33.financetracker.budget.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;

public class AuthContext {

    private final HttpServletRequest request;
    private String token;
    private Long uid;
    private String role;
    private String subject;
    private HttpStatus errorStatus;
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

    public Long getUid() {
        return uid;
    }

    public void setUid(Long uid) {
        this.uid = uid;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public HttpStatus getErrorStatus() {
        return errorStatus;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public boolean hasError() {
        return errorStatus != null;
    }

    public void unauthorized(String message) {
        fail(HttpStatus.UNAUTHORIZED, message);
    }

    public void forbidden(String message) {
        fail(HttpStatus.FORBIDDEN, message);
    }

    private void fail(HttpStatus status, String message) {
        this.errorStatus = status;
        this.errorMessage = message;
    }
}
