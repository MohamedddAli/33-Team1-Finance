package com.team33.financetracker.user.controller;

import com.team33.financetracker.user.dto.UserProfileDTO;
import com.team33.financetracker.user.dto.TopSaverDTO;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.security.JwtService;
import com.team33.financetracker.user.repository.UserRepository;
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
    private final UserRepository userRepository;

    @Autowired
    public UserController(UserService userService,
                          FinancialGoalService financialGoalService,
                          JwtService jwtService,
                          UserRepository userRepository) {
        this.userService = userService;
        this.financialGoalService = financialGoalService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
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

    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<User> updateUser(@PathVariable Long id, @Valid @RequestBody User userDetails, Authentication authentication) {
        requireOwnerOrAdmin(id, authentication);
        return ResponseEntity.ok(userService.updateUser(id, userDetails));
    }

    @RequestMapping(value = "/{id}/profile", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<User> updateUserProfile(@PathVariable Long id, @Valid @RequestBody User userDetails, Authentication authentication) {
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
    public ResponseEntity<UserProfileDTO> getUserProfile(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserProfile(id));
    }

    @RequestMapping(value = "/{userId}/goals/{goalId}/primary", method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH})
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
    public ResponseEntity<Void> deactivateUser(@PathVariable Long id) {
        userService.deactivateUser(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping({"/{id}/transaction-summary", "/{id}/summary"})
    public ResponseEntity<UserTransactionSummaryDTO> getTransactionSummary(@PathVariable Long id) {
        UserTransactionSummaryDTO summary = userService.getUserTransactionSummary(id);
        return ResponseEntity.ok(summary);
    }

    @GetMapping("/{id}/preferences")
    public ResponseEntity<Map<String, Object>> getPreferences(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id).getPreferences());
    }

    @PutMapping("/{id}/preferences")
    public ResponseEntity<User> updatePreferences(@PathVariable Long id, @RequestBody Map<String, Object> preferences) {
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
        if (caller == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if ("ADMIN".equals(caller.role())) {
            return;
        }
        if (caller.id() == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (!caller.id().equals(id) && !"ADMIN".equals(caller.role())) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
    }

    private Caller caller(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof User user) {
            return new Caller(user.getId(), user.getRole().name());
        }
        try {
            org.springframework.web.context.request.ServletRequestAttributes attrs =
                    (org.springframework.web.context.request.ServletRequestAttributes)
                            org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                String header = attrs.getRequest().getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    JwtService.ParsedToken token = jwtService.validateAndExtract(header.substring(7));
                    Long signedUserId = token.uid();
                    if (token.uid() != null) {
                        User tokenUser = userRepository.findById(token.uid()).orElse(null);
                        if (tokenUser != null) {
                            return new Caller(signedUserId, tokenUser.getRole().name());
                        }
                    }
                    if (token.subject() != null && !token.subject().isBlank()) {
                        User tokenUser = userRepository.findByEmail(token.subject()).orElse(null);
                        if (tokenUser != null) {
                            return new Caller(signedUserId == null ? tokenUser.getId() : signedUserId, tokenUser.getRole().name());
                        }
                    }
                    if (signedUserId != null) {
                        return new Caller(signedUserId, "");
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private record Caller(Long id, String role) {
    }
}
