package com.team33.financetracker.user.security;

import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.model.UserRole;
import com.team33.financetracker.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;

public class UserLoaderHandler extends AuthHandler {
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public UserLoaderHandler(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public void handle(AuthContext ctx) {
        try {
            JwtService.ParsedToken parsedToken = jwtService.validateAndExtract(ctx.getToken());
            String email = parsedToken.subject();
            User user = userRepository.findByEmail(email).orElse(null);
            if (user == null && parsedToken.uid() != null) {
                user = userRepository.findById(parsedToken.uid()).orElse(null);
            }
            if (user == null) {
                ctx.setError(HttpServletResponse.SC_UNAUTHORIZED, "User not found");
                return;
            }
            if (parsedToken.uid() != null) {
                user.setId(parsedToken.uid());
            }
            if (parsedToken.role() != null && !parsedToken.role().isBlank()) {
                String role = parsedToken.role().replaceFirst("^ROLE_", "").toUpperCase();
                user.setRole(UserRole.valueOf(role));
            }
            ctx.setUser(user);
            next(ctx);
        } catch (Exception e) {
            ctx.setError(HttpServletResponse.SC_UNAUTHORIZED, "Error loading user");
        }
    }
}
