package com.team33.financetracker.budget.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final AuthHandler firstHandler;

    public JwtAuthenticationFilter(JwtService jwtService) {
        TokenExtractionHandler tokenExtractionHandler = new TokenExtractionHandler();
        SignatureValidationHandler signatureValidationHandler = new SignatureValidationHandler(jwtService);
        UserLoaderHandler userLoaderHandler = new UserLoaderHandler();
        RoleAuthorizationHandler roleAuthorizationHandler = new RoleAuthorizationHandler();

        tokenExtractionHandler
                .setNext(signatureValidationHandler)
                .setNext(userLoaderHandler)
                .setNext(roleAuthorizationHandler);

        this.firstHandler = tokenExtractionHandler;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return "/api/budgets/health".equals(path)
                || "/actuator/health".equals(path)
                || "/health".equals(path);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        AuthContext authContext = new AuthContext(request);
        firstHandler.handle(authContext);

        if (authContext.hasError()) {
            SecurityContextHolder.clearContext();
            writeError(response, authContext);
            return;
        }

        AuthenticatedUser principal = new AuthenticatedUser(
                authContext.getUid(),
                authContext.getRole(),
                authContext.getSubject()
        );
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + authContext.getRole()))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, AuthContext authContext) throws IOException {
        response.setStatus(authContext.getErrorStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
                {"status":%d,"message":"%s"}
                """.formatted(authContext.getErrorStatus().value(), escape(authContext.getErrorMessage())));
    }

    private String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
