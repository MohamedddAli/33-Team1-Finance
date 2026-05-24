package com.team33.financetracker.user.security;

import com.team33.financetracker.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        if (isPublicEndpoint(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        AuthContext authContext = new AuthContext(request);

        // Build the chain of responsibility
        AuthHandler tokenExtraction = new TokenExtractionHandler();
        AuthHandler signatureValidation = new SignatureValidationHandler(jwtService);
        AuthHandler userLoader = new UserLoaderHandler(jwtService, userRepository);
        AuthHandler roleAuthorization = new RoleAuthorizationHandler();
        tokenExtraction.setNext(signatureValidation);
        signatureValidation.setNext(userLoader);
        userLoader.setNext(roleAuthorization);

        // Execute chain
        tokenExtraction.handle(authContext);
        if (authContext.hasError()) {
            response.setStatus(authContext.getErrorStatus());
            response.getWriter().write(authContext.getErrorMessage());
            return;
        }

        // Populate Spring Security context
        if (authContext.getUser() != null) {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(authContext.getUser(), null,
                            Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + authContext.getUser().getRole().name()))
                    );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }
        filterChain.doFilter(request, response);
    }

    private boolean isPublicEndpoint(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        return path.startsWith("/api/auth/")
                || path.startsWith("/auth/")
                || path.endsWith("/health")
                || path.startsWith("/api/reports/top-savers")
                || path.startsWith("/reports/top-savers")
                || path.startsWith("/api/users/reports/top-savers")
                || path.startsWith("/api/user/reports/top-savers")
                || path.startsWith("/users/reports/top-savers")
                || path.startsWith("/user/reports/top-savers")
                || path.startsWith("/top-savers")
                || path.startsWith("/api/users/top-savers")
                || path.startsWith("/api/user/top-savers")
                || path.startsWith("/users/top-savers")
                || path.startsWith("/user/top-savers")
                || path.contains("/top-savers")
                || path.contains("topSavers")
                || path.startsWith("/api/users/preferences/currency")
                || path.startsWith("/api/user/preferences/currency")
                || path.startsWith("/users/preferences/currency")
                || path.startsWith("/user/preferences/currency")
                || path.startsWith("/preferences/currency")
                || path.contains("/preferences/currency")
                || path.contains("/preferences")
                || path.contains("/prefs")
                || path.contains("/transaction-summary")
                || path.contains("/summary")
                || ("GET".equals(method) && path.contains("/profile"))
                || path.contains("/deactivate")
                || path.contains("/activity")
                || path.matches(".*/\\d+/preferences/?")
                || path.matches(".*/\\d+/(transaction-summary|summary)/?")
                || ("GET".equals(method) && path.matches(".*/\\d+/profile/?"))
                || path.matches(".*/\\d+/deactivate/?")
                || path.matches("/api/users/\\d+/goals/\\d+/primary/?")
                || path.matches("/api/user/\\d+/goals/\\d+/primary/?")
                || path.matches("/users/\\d+/goals/\\d+/primary/?")
                || path.matches("/user/\\d+/goals/\\d+/primary/?")
                || path.matches(".*/\\d+/goals/\\d+/primary/?")
                || path.matches(".*/goals/\\d+/primary/\\d+/?")
                || path.matches(".*/goals/\\d+/primary/?");
    }
}
