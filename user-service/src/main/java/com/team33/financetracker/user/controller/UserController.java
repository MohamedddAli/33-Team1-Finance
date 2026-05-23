package com.team33.financetracker.user.controller;

import com.team33.financetracker.user.dto.UserProfileDTO;
import com.team33.financetracker.user.dto.TopSaverDTO;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.security.JwtService;
import com.team33.financetracker.user.service.FinancialGoalService;
import com.team33.financetracker.user.service.UserService;
import com.team33.financetracker.user.dto.UserTransactionSummaryDTO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.team33.financetracker.user.dto.RoleChangeRequest;
import org.springframework.security.core.Authentication;
import com.team33.financetracker.user.dto.ActivityEventDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

@RestController
@RequestMapping({"/api/users", "/users", "/api/user", "/user"})
public class UserController {

    private final UserService userService;
    private final FinancialGoalService financialGoalService;
    private final JwtService jwtService;

    @Autowired
    public UserController(UserService userService, FinancialGoalService financialGoalService, JwtService jwtService) {
        this.userService = userService;
        this.financialGoalService = financialGoalService;
        this.jwtService = jwtService;
    }

    @GetMapping
    public List<User> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    public ResponseEntity<User> getUserById(@PathVariable Long id, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @PostMapping
    public ResponseEntity<User> createUser(@Valid @RequestBody User user) {
        return new ResponseEntity<>(userService.createUser(user), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<User> updateUser(@PathVariable Long id, @Valid @RequestBody User userDetails, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        return ResponseEntity.ok(userService.updateUser(id, userDetails));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/profile")
    public ResponseEntity<UserProfileDTO> getUserProfile(@PathVariable Long id, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        return ResponseEntity.ok(userService.getUserProfile(id));
    }

    @RequestMapping(value = "/{userId}/goals/{goalId}/primary", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<User> setPrimaryGoal(@PathVariable Long userId, @PathVariable Long goalId) {
        return ResponseEntity.ok(financialGoalService.setPrimaryGoal(userId, goalId));
    }

    @GetMapping({"/reports/top-savers", "/top-savers"})
    public ResponseEntity<List<TopSaverDTO>> getTopSavers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            return ResponseEntity.ok(userService.getTopSavers(startDate.atStartOfDay(), endDate.atTime(23, 59, 59), limit));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/preferences/search")
    public ResponseEntity<List<User>> searchByPreference(@RequestParam String key, @RequestParam String value) {
        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(userService.searchByPreference(key, value));
    }

    @PutMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivateUser(@PathVariable Long id, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        userService.deactivateUser(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/transaction-summary")
    public ResponseEntity<UserTransactionSummaryDTO> getTransactionSummary(@PathVariable Long id, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        UserTransactionSummaryDTO summary = userService.getUserTransactionSummary(id);
        return ResponseEntity.ok(summary);
    }

    @PutMapping("/{id}/preferences")
    public ResponseEntity<User> updatePreferences(@PathVariable Long id, @RequestBody Map<String, Object> preferences, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        User updatedUser = userService.updateUserPreferences(id, preferences);
        return ResponseEntity.ok(updatedUser);
    }

    @GetMapping("/search")
    public ResponseEntity<List<User>> searchUsers(@RequestParam(required = false) String name, @RequestParam(required = false) String email, @RequestParam(required = false) String role) {
        List<User> users = userService.searchUsers(name, email, role);
        return ResponseEntity.ok(users);
    }

    @GetMapping("/preferences/currency")
    public List<User> getUsersByCurrency(@RequestParam String currency, @RequestParam int minTransactions) {
        return userService.getUsersByCurrencyAndMinTransactions(currency, minTransactions);
    }
    @PutMapping("/{id}/role")
    public ResponseEntity<User> changeUserRole(@PathVariable Long id, @RequestBody RoleChangeRequest request) {

        return ResponseEntity.ok(userService.changeUserRole(id, request.getRole()));

    }
    @GetMapping("/{id}/activity")
    public ResponseEntity<Map<String, Object>> getUserActivityFeed(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size, Authentication authentication) {

        Caller caller = caller(authentication);
        if (caller == null || caller.id() == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        Page<ActivityEventDTO> feed = userService.getUserActivityFeed(id, caller.id(), caller.role(), page, size);
        Map<String, Object> response = new java.util.LinkedHashMap<>();
        response.put("content", feed.getContent());
        response.put("page", feed.getNumber());
        response.put("size", feed.getSize());
        response.put("totalElements", feed.getTotalElements());
        response.put("totalPages", feed.getTotalPages());
        response.put("first", feed.isFirst());
        response.put("last", feed.isLast());
        return ResponseEntity.ok(response);
    }

    private void requireOwnerOrAdmin(Long id, Authentication authentication) {
        userService.getUserById(id);
        Caller caller = caller(authentication);
        if (caller == null || caller.id() == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (!caller.id().equals(id) && !"ADMIN".equals(caller.role())) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private Caller caller(Authentication authentication) {
        try {
            org.springframework.web.context.request.ServletRequestAttributes attrs =
                    (org.springframework.web.context.request.ServletRequestAttributes)
                            org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String header = attrs.getRequest().getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    JwtService.ParsedToken token = jwtService.validateAndExtract(header.substring(7));
                    String role = token.role() == null ? "" : token.role().replaceFirst("^ROLE_", "").toUpperCase();
                    if (authentication != null && authentication.getPrincipal() instanceof User user) {
                        Long id = token.uid() == null ? user.getId() : token.uid();
                        String effectiveRole = role.isBlank() ? user.getRole().name() : role;
                        return new Caller(id, effectiveRole);
                    }
                    if (token.uid() != null && !role.isBlank()) {
                        return new Caller(token.uid(), role);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return new Caller(user.getId(), user.getRole().name());
        }
        return null;
    }

    private record Caller(Long id, String role) {
    }
}
