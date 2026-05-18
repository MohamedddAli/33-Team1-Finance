package com.team33.financetracker.user.security;

import com.team33.financetracker.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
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

        String path = request.getServletPath();

        // Public endpoints — skip filter ?
        // /profile is open for service-to-service calls (the reporting-service
        // saga listener has no JWT to propagate); see SecurityConfig.
        if (path.startsWith("/api/auth/") || path.startsWith("/actuator/")
                || path.endsWith("/health") || path.endsWith("/profile")) {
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
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
        }
        filterChain.doFilter(request, response);
    }
}
