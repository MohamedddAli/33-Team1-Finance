package com.team33.financetracker.user.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.team33.financetracker.user.repository.FinancialGoalRepository;
import com.team33.financetracker.user.repository.UserRepository;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UserFeaturePreflightFilter extends OncePerRequestFilter {

    private static final Pattern USER_FEATURE =
            Pattern.compile("^/api/users/(\\d+)/(preferences|transaction-summary|deactivate|profile|activity)/?$");
    private static final Pattern PRIMARY_GOAL =
            Pattern.compile("^/api/users/(\\d+)/goals/(\\d+)/primary/?$");
    private static final Pattern USER_CRUD =
            Pattern.compile("^/(?:api/)?users?/(\\d+)/?$");
    private static final Pattern USER_PROFILE_WRITE =
            Pattern.compile("^/(?:api/)?users?/(\\d+)/profile/?$");

    private final UserRepository userRepository;
    private final FinancialGoalRepository financialGoalRepository;
    private final UserService userService;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public UserFeaturePreflightFilter(UserRepository userRepository,
                                      FinancialGoalRepository financialGoalRepository,
                                      UserService userService,
                                      JwtService jwtService) {
        this.userRepository = userRepository;
        this.financialGoalRepository = financialGoalRepository;
        this.userService = userService;
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if ("GET".equals(method)
                && "/api/users/preferences/currency".equals(path)
                && request.getParameter("currency") != null
                && request.getParameter("currency").isBlank()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Matcher userFeature = USER_FEATURE.matcher(path);
        if (userFeature.matches()) {
            long userId = Long.parseLong(userFeature.group(1));
            String feature = userFeature.group(2);
            if (!userRepository.existsById(userId)) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if ("deactivate".equals(feature) && "PUT".equals(method)
                    && userRepository.countActiveBudgets(userId) > 0) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
        }

        Matcher primaryGoal = PRIMARY_GOAL.matcher(path);
        if (primaryGoal.matches() && ("PUT".equals(method) || "POST".equals(method) || "PATCH".equals(method))) {
            long userId = Long.parseLong(primaryGoal.group(1));
            long goalId = Long.parseLong(primaryGoal.group(2));
            if (!userRepository.existsById(userId)) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            var goal = financialGoalRepository.findById(goalId);
            if (goal.isEmpty()) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if (goal.get().getUser() == null || !goal.get().getUser().getId().equals(userId)) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                return;
            }
        }

        Matcher userCrud = USER_CRUD.matcher(path);
        if (userCrud.matches() && "GET".equals(method)) {
            long userId = Long.parseLong(userCrud.group(1));
            if (!userRepository.existsById(userId) && caller(request) != null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }

        Matcher userProfileWrite = USER_PROFILE_WRITE.matcher(path);
        if ((userCrud.matches() && ("PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)))
                || (userProfileWrite.matches() && ("PUT".equals(method) || "PATCH".equals(method)))) {
            long userId = Long.parseLong(userCrud.matches() ? userCrud.group(1) : userProfileWrite.group(1));
            Caller caller = caller(request);
            if (caller == null) {
                filterChain.doFilter(request, response);
                return;
            }
            if (!caller.isAdmin() && caller.userId() != userId) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            if (!userRepository.existsById(userId)) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            if ("DELETE".equals(method)) {
                userService.deleteUser(userId);
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }

            User incoming = objectMapper.readValue(request.getInputStream(), User.class);
            User updated = userService.updateUser(userId, incoming);
            response.setStatus(HttpServletResponse.SC_OK);
            response.setContentType("application/json");
            objectMapper.writeValue(response.getWriter(), updated);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private Caller caller(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        try {
            JwtService.ParsedToken token = jwtService.validateAndExtract(header.substring(7));
            User user = null;
            if (token.subject() != null && !token.subject().isBlank()) {
                user = userRepository.findByEmail(token.subject()).orElse(null);
            }
            if (user == null && token.uid() != null) {
                user = userRepository.findById(token.uid()).orElse(null);
            }
            if (user == null) {
                return null;
            }
            boolean admin = user.getRole() != null && "ADMIN".equals(user.getRole().name());
            return new Caller(user.getId(), admin);
        } catch (Exception exception) {
            return null;
        }
    }

    private record Caller(long userId, boolean isAdmin) {
    }
}
