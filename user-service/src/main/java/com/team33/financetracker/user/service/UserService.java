package com.team33.financetracker.user.service;

import com.team33.financetracker.user.exception.BadRequestException;
import com.team33.financetracker.user.dto.FinancialGoalDTO;
import com.team33.financetracker.user.dto.UserProfileDTO;
import com.team33.financetracker.user.dto.TopSaverDTO;
import com.team33.financetracker.user.exception.ResourceNotFoundException;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.model.UserStatus;
import com.team33.financetracker.user.repository.AuthEventRepository;
import com.team33.financetracker.user.repository.UserRepository;
import com.team33.financetracker.user.dto.UserTransactionSummaryDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.team33.financetracker.user.event.AuthAction;
import com.team33.financetracker.user.event.AuthEvent;
import com.team33.financetracker.user.model.UserRole;
import com.team33.financetracker.user.dto.ActivityEventDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;

@Service
public class UserService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthEventRepository authEventRepository;
    private final RedisCacheService redisCacheService;


    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthEventRepository authEventRepository, RedisCacheService redisCacheService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authEventRepository = authEventRepository;
        this.redisCacheService = redisCacheService;

    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(Long id) {
        String key = "user-service::user::" + id;
        User cached = redisCacheService.get(key, new com.fasterxml.jackson.core.type.TypeReference<User>() {});
        if (cached != null) return cached;

        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        redisCacheService.set(key, user, 15);
        return user;
    }

    @Transactional
    public User createUser(User user) {
        if (user.getStatus() == null) {
            user.setStatus(UserStatus.ACTIVE);
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    @Transactional
    public User updateUser(Long id, User userDetails) {
        User user = getUserById(id);
        if (userDetails.getName() != null) {
            user.setName(userDetails.getName());
        }
        if (userDetails.getEmail() != null) {
            user.setEmail(userDetails.getEmail());
        }
        if (userDetails.getPhone() != null) {
            user.setPhone(userDetails.getPhone());
        }
        if (userDetails.getRole() != null) {
            user.setRole(userDetails.getRole());
        }
        if (userDetails.getStatus() != null) {
            user.setStatus(userDetails.getStatus());
        }
        if (userDetails.getPreferences() != null) {
            user.setPreferences(userDetails.getPreferences());
        }
        if (userDetails.getPassword() != null && !userDetails.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(userDetails.getPassword()));
        }
        User saved = userRepository.save(user);
        redisCacheService.delete("user-service::user::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F1::*");
        redisCacheService.deleteByPattern("user-service::S1-F3::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F8::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F9::*");
        return saved;
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = getUserById(id);
        userRepository.delete(user);
        redisCacheService.delete("user-service::user::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F1::*");
        redisCacheService.deleteByPattern("user-service::S1-F3::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F8::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F9::*");
    }

    @Transactional(readOnly = true)
    public UserProfileDTO getUserProfile(Long id) {
        String cacheKey = "user-service::S1-F8::" + id;
        UserProfileDTO cached = redisCacheService.get(cacheKey, new com.fasterxml.jackson.core.type.TypeReference<UserProfileDTO>() {});
        if (cached != null) return cached;

        User user = getUserById(id);

        List<FinancialGoalDTO> goalDTOs = user.getFinancialGoals().stream()
                .map(goal -> new FinancialGoalDTO(
                        goal.getLabel(),
                        goal.getTargetAmount(),
                        goal.getCurrentAmount(),
                        goal.getDeadline(),
                        goal.getIsPrimary(),
                        goal.getMetadata()
                ))
                .collect(Collectors.toList());

        UserProfileDTO dto = new UserProfileDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getPreferences(),
                goalDTOs,
                goalDTOs.size()
        );
        redisCacheService.set(cacheKey, dto, 15);
        return dto;
    }

    public List<TopSaverDTO> getTopSavers(LocalDateTime startDate, LocalDateTime endDate, int limit) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }
        String cacheKey = "user-service::S1-F6::" + startDate + "::" + endDate + "::" + limit;
        List<TopSaverDTO> cached = redisCacheService.get(cacheKey, new com.fasterxml.jackson.core.type.TypeReference<List<TopSaverDTO>>() {});
        if (cached != null) return cached;

        List<TopSaverDTO> result = userRepository.findTopSaversNative(startDate, endDate, limit).stream()
                .map(r -> new TopSaverDTO(
                        ((Number) r[0]).longValue(),
                        (String) r[1],
                        (BigDecimal) r[2],
                        ((Number) r[3]).longValue()
                ))
                .collect(Collectors.toList());
        redisCacheService.set(cacheKey, result, 10);
        return result;
    }

    public List<User> searchByPreference(String prefKey, String value) {
        String cacheKey = "user-service::S1-F5::" + prefKey + "::" + value;
        List<User> cached = redisCacheService.get(cacheKey, new com.fasterxml.jackson.core.type.TypeReference<List<User>>() {});
        if (cached != null) return cached;

        List<User> result = userRepository.findByPreference(prefKey, value);
        redisCacheService.set(cacheKey, result, 5);
        return result;
    }

    @Transactional
    public void deactivateUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Long activeBudgets = userRepository.countActiveBudgets(userId);
        if (activeBudgets > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to deactivate a user with active budgets");
        }

        user.setStatus(UserStatus.DEACTIVATED);
        userRepository.voidPendingTransactions(userId);
        userRepository.save(user);
        redisCacheService.delete("user-service::user::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F1::*");
        redisCacheService.deleteByPattern("user-service::S1-F8::" + userId);
    }

    public UserTransactionSummaryDTO getUserTransactionSummary(Long userId) {
        String key = "user-service::S1-F3::" + userId;
        UserTransactionSummaryDTO cached = redisCacheService.get(key, new com.fasterxml.jackson.core.type.TypeReference<UserTransactionSummaryDTO>() {});
        if (cached != null) return cached;

        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        List<Object[]> results = userRepository.getUserTransactionSummary(userId);

        UserTransactionSummaryDTO dto;
        if (results == null || results.isEmpty()) {
            dto = new UserTransactionSummaryDTO(userId, user.getName(),
                    0L, 0L, 0L, 0.0, 0.0
            );
        } else {
            Object[] result = results.get(0);
            dto = new UserTransactionSummaryDTO(
                    ((Number) result[0]).longValue(),
                    (String) result[1],
                    ((Number) result[2]).longValue(),
                    ((Number) result[3]).longValue(),
                    ((Number) result[4]).longValue(),
                    ((Number) result[5]).doubleValue(),
                    ((Number) result[6]).doubleValue()
            );
        }
        redisCacheService.set(key, dto, 10);
        return dto;
    }

    @Transactional
    public User updateUserPreferences(Long userId, Map<String, Object> newPreferences) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Map<String, Object> existingPreferences = user.getPreferences();
        if (existingPreferences == null) {
            existingPreferences = new HashMap<>();
        }
        existingPreferences.putAll(newPreferences);
        user.setPreferences(existingPreferences);
        User saved = userRepository.save(user);
        redisCacheService.delete("user-service::user::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F1::*");
        redisCacheService.deleteByPattern("user-service::S1-F3::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F5::*");
        redisCacheService.deleteByPattern("user-service::S1-F8::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F9::*");
        AuthEvent event = AuthEvent.builder()
                .userId(saved.getId())
                .action(AuthAction.USER_UPDATED.name())
                .timestamp(LocalDateTime.now())
                .details(Map.of("preferences", new HashMap<>(newPreferences)))
                .build();
        try {
            authEventRepository.save(event);
        } catch (Exception e) {
            logger.warn("Failed to log USER_UPDATED event to MongoDB: {}", e.getMessage());
        }
        return saved;
    }

    public List<User> searchUsers(String name, String email, String role) {
        String key = "user-service::S1-F1::" + name + "::" + email + "::" + role;
        List<User> cached = redisCacheService.get(key, new com.fasterxml.jackson.core.type.TypeReference<List<User>>() {});
        if (cached != null) return cached;

        List<User> result = userRepository.searchUsers(name, email, role);
        redisCacheService.set(key, result, 5);
        return result;
    }

    public List<User> getUsersByCurrencyAndMinTransactions(String currency, int minTransactions) {
        if (currency == null || currency.trim().isEmpty()) {
            throw new BadRequestException("Currency cannot be blank");
        }

        String cacheKey = "user-service::S1-F9::" + currency + "::" + minTransactions;
        List<User> cached = redisCacheService.get(cacheKey, new com.fasterxml.jackson.core.type.TypeReference<List<User>>() {});
        if (cached != null) return cached;

        List<User> result = userRepository.findByCurrencyAndMinTransactions(currency, minTransactions);
        redisCacheService.set(cacheKey, result, 10);
        return result;
    }

    @Transactional
    public User changeUserRole(Long id, String roleStr) {
        User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
        UserRole newRole;

        try {
            newRole = UserRole.valueOf(roleStr);
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role: " + roleStr);
        }

        UserRole oldRole = user.getRole();
        user.setRole(newRole);
        userRepository.save(user);

        Map<String, Object> details = new HashMap<>();
        details.put("oldRole", oldRole.name());
        details.put("newRole", newRole.name());

        AuthEvent event = AuthEvent.builder().userId(user.getId()).action(AuthAction.ROLE_CHANGED.name()).timestamp(LocalDateTime.now()).details(details).build();

        try {
            authEventRepository.save(event);
        } catch (Exception e) {
            logger.warn("Failed to log ROLE_CHANGED event to MongoDB: {}", e.getMessage());
        }

        redisCacheService.delete("user-service::user::" + id);
        redisCacheService.deleteByPattern("user-service::S1-F12::" + id + "::*");

        return user;
    }
    public Page<ActivityEventDTO> getUserActivityFeed(Long id, Long callerUid, String callerRole, int page, int size) {
        // ownership check
        if (!callerUid.equals(id) && !callerRole.equals(UserRole.ADMIN.name())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }

        // 404 if user not found
        userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        // max size at 100
        if (size > 100) size = 100;

        String cacheKey = "user-service::S1-F12::" + id + "::" + page + "::" + size;
        Page<ActivityEventDTO> cached = redisCacheService.get(cacheKey,
                new com.fasterxml.jackson.core.type.TypeReference<org.springframework.data.domain.PageImpl<ActivityEventDTO>>() {});
        if (cached != null) return cached;

        Pageable pageable = PageRequest.of(page, size);
        Page<AuthEvent> events = authEventRepository.findByUserIdOrderByTimestampDesc(id, pageable);

        Page<ActivityEventDTO> result = events.map(event -> new ActivityEventDTO(
                event.getAction(),
                event.getTimestamp(),
                event.getDetails()
        ));

        redisCacheService.set(cacheKey, result, 5);
        return result;
    }

}
