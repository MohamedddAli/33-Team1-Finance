package com.team33.financetracker.user.service;

import com.team33.financetracker.user.dto.AuthResponse;
import com.team33.financetracker.user.dto.LoginRequest;
import com.team33.financetracker.user.dto.RegisterRequest;
import com.team33.financetracker.user.event.AuthAction;
import com.team33.financetracker.user.event.AuthEvent;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.model.UserRole;
import com.team33.financetracker.user.model.UserStatus;
import com.team33.financetracker.user.repository.AuthEventRepository;
import com.team33.financetracker.user.repository.UserRepository;
import com.team33.financetracker.user.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.team33.financetracker.user.config.RabbitMQConfig;
import org.slf4j.MDC;
import java.util.HashMap;
import java.util.Map;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final org.slf4j.Logger logger =
            org.slf4j.LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final AuthEventRepository authEventRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // a) Validate fields (handled by @Valid in controller, but we can do extra checks if needed)
        if (request.getName() == null || request.getName().isBlank() ||
            request.getEmail() == null || request.getEmail().isBlank() ||
            request.getPassword() == null || request.getPassword().isBlank() ||
            request.getPhone() == null || request.getPhone().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All fields are required and cannot be blank");
        }

        // b) Check uniqueness
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }
        if (userRepository.findByPhone(request.getPhone()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Phone is already registered");
        }

        // d) Create user with role PERSONAL and status ACTIVE
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        // c) Hash password
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(UserRole.PERSONAL);
        user.setStatus(UserStatus.ACTIVE);

        user = userRepository.save(user);
        // Publish user.registered event to RabbitMQ
        try {
            Map<String, Object> eventPayload = new HashMap<>();
            eventPayload.put("userId", user.getId());
            eventPayload.put("email", user.getEmail());
            eventPayload.put("role", user.getRole().name());
            MDC.put("userId", String.valueOf(user.getId()));
            MDC.put("routingKey", "user.registered");
            logger.info("Publishing user.registered event for userId={}", user.getId());
            rabbitTemplate.convertAndSend(RabbitMQConfig.USER_EVENTS_EXCHANGE, "user.registered", eventPayload, message -> {
                String correlationId = MDC.get("correlationId");
                if (correlationId != null && !correlationId.isBlank()) {
                    message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                }
                message.getMessageProperties().setHeader("routingKey", "user.registered");
                return message;
            });
            logger.info("Published user.registered event for userId={}", user.getId());
        } catch (Exception e) {
            logger.warn("Failed to publish user.registered event: {}", e.getMessage());
        } finally {
            MDC.remove("userId");
            MDC.remove("routingKey");
        }

        // e) Log REGISTERED event to MongoDB
        AuthEvent event = AuthEvent.builder()
                .userId(user.getId())
                .action(AuthAction.REGISTERED.name())
                .timestamp(LocalDateTime.now())
                .build();
        try {
            authEventRepository.save(event);
        } catch (Exception e) {
            logger.warn("Failed to log REGISTERED event to MongoDB: " + e.getMessage());
        }

        // f) Generate token
        String token = jwtService.generateToken(user);

        // g) Return response
        return AuthResponse.builder()
                .token(token)
                .expiresIn(jwtService.getExpirationMs())
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // a) Find user by email (throws 401 if missing)
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        // b) Verify password (throws 401 if mismatch)
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        // c) Log LOGGED_IN event to MongoDB
        AuthEvent event = AuthEvent.builder()
                .userId(user.getId())
                .action(AuthAction.LOGGED_IN.name())
                .timestamp(LocalDateTime.now())
                .build();
        try {
            authEventRepository.save(event);
        } catch (Exception e) {
            System.out.println("Failed to log LOGGED_IN event to MongoDB: " + e.getMessage());
        }

        // d) Generate token
        String token = jwtService.generateToken(user);

        // e) Return response
        return AuthResponse.builder()
                .token(token)
                .expiresIn(jwtService.getExpirationMs())
                .build();
    }
}
