package com.team33.financetracker.account.security;

import com.team33.financetracker.account.patterns.chain.AuthHandler;
import com.team33.financetracker.account.patterns.chain.TokenExtractionHandler;
import com.team33.financetracker.account.patterns.chain.SignatureValidationHandler;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

public class JwtAuthenticationFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String path = req.getRequestURI();
        if ("/api/accounts/health".equals(path) || "/actuator/health".equals(path) || "/health".equals(path)) {
            chain.doFilter(request, response);
            return;
        }

        String authHeader = req.getHeader("Authorization");
        String token = null;

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            token = authHeader.substring(7);
        }

        // 🔗 Build chain
        AuthHandler extraction = new TokenExtractionHandler();
        AuthHandler validation = new SignatureValidationHandler();
        extraction.setNext(validation);

        boolean isValid = extraction.handle(token);

        if (!isValid) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        chain.doFilter(request, response);
    }
}
