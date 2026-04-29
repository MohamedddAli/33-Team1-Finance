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
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // Skip filter for auth endpoints
        String path = request.getServletPath();
        if (path.startsWith("/api/auth/")) {
            filterChain.doFilter(request, response);
            return;
        }

        AuthContext authContext = new AuthContext(request);
        
        // Determine required role based on path (example)
        if (path.startsWith("/api/users") && (request.getMethod().equals("DELETE") || request.getMethod().equals("GET"))) {
            // For example, only ADMIN can delete or list all users
            // This is just for demonstration of RoleAuthorizationHandler
             authContext.setRequiredRole("ADMIN");
        }

        // Construct the chain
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

        // Populate SecurityContext if everything is fine
        if (authContext.getUser() != null) {
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    authContext.getUser(),
                    null,
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + authContext.getUser().getRole().name()))
            );
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }
}
