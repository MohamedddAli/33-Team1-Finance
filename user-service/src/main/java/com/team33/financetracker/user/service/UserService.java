package com.team33.financetracker.user.service;

import com.team33.financetracker.user.client.BudgetServiceClient;
import com.team33.financetracker.user.client.TransactionServiceClient;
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
import com.team33.financetracker.user.dto.NetIncomeDTO;
import com.team33.financetracker.user.dto.UserDTO;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.team33.financetracker.user.config.RabbitMQConfig;
import org.slf4j.MDC;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;

@Service
public class UserService {
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthEventRepository authEventRepository;
    private final RedisCacheService redisCacheService;
    private final TransactionServiceClient transactionServiceClient;
    private final BudgetServiceClient budgetServiceClient;
    private final RabbitTemplate rabbitTemplate;


    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthEventRepository authEventRepository, RedisCacheService redisCacheService,TransactionServiceClient transactionServiceClient, BudgetServiceClient budgetServiceClient, RabbitTemplate rabbitTemplate ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authEventRepository = authEventRepository;
        this.redisCacheService = redisCacheService;
        this.transactionServiceClient = transactionServiceClient;
        this.budgetServiceClient = budgetServiceClient;
        this.rabbitTemplate = rabbitTemplate;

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
        user.setName(userDetails.getName());
        user.setEmail(userDetails.getEmail());
        user.setPhone(userDetails.getPhone());
        user.setRole(userDetails.getRole());
        user.setStatus(userDetails.getStatus());
        user.setPreferences(userDetails.getPreferences());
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

    public List<TopSaverDTO> getTopSavers(String startDate, String endDate, int limit) {
        if (LocalDate.parse(startDate).isAfter(LocalDate.parse(endDate))) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }

        String cacheKey = "user-service::S1-F6::" + startDate + "::" + endDate + "::" + limit;
        List<TopSaverDTO> cached = redisCacheService.get(cacheKey, new com.fasterxml.jackson.core.type.TypeReference<List<TopSaverDTO>>() {});
        if (cached != null) return cached;

        List<User> users = userRepository.findAll();

        List<TopSaverDTO> result = users.stream()
                .map(user -> {
                    try {
                        NetIncomeDTO netIncome = transactionServiceClient.getUserNetIncome(
                                user.getId(), startDate, endDate);
                        return new TopSaverDTO(
                                user.getId(),
                                user.getName(),
                                netIncome.getNetSavings(),
                                (long) netIncome.getTransactionCount()
                        );
                    } catch (Exception e) {
                        logger.warn("Feign call to transaction-service.getUserNetIncome failed for user {}: {}", user.getId(), e.getMessage());
                        return new TopSaverDTO(user.getId(), user.getName(), java.math.BigDecimal.ZERO, 0L);
                    }
                })
                .sorted((a, b) -> b.getNetSavings().compareTo(a.getNetSavings()))
                .limit(limit)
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
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        int activeBudgets = budgetServiceClient.getActiveBudgetCount(userId);
        if (activeBudgets > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "User has active budgets");
        }

        user.setStatus(UserStatus.DEACTIVATED);
        userRepository.save(user);
   // publish user.deactivated event to RabbitMQ
        try {
            Map<String, Object> eventPayload = new HashMap<>();
            eventPayload.put("userId", userId);
            MDC.put("userId", String.valueOf(userId));
            MDC.put("routingKey", "user.deactivated");
            logger.info("Publishing user.deactivated event for userId={}", userId);
            rabbitTemplate.convertAndSend(RabbitMQConfig.USER_EVENTS_EXCHANGE, "user.deactivated", eventPayload, message -> {
                String correlationId = MDC.get("correlationId");
                if (correlationId != null && !correlationId.isBlank()) {
                    message.getMessageProperties().setHeader("X-Correlation-ID", correlationId);
                }
                message.getMessageProperties().setHeader("routingKey", "user.deactivated");
                return message;
            });
            logger.info("Published user.deactivated event for userId={}", userId);
        } catch (Exception e) {
            logger.warn("Failed to publish user.deactivated event: {}", e.getMessage());
        } finally {
            MDC.remove("userId");
            MDC.remove("routingKey");
        }

        redisCacheService.delete("user-service::user::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F1::*");
        redisCacheService.deleteByPattern("user-service::S1-F8::" + userId);
    }

    public UserTransactionSummaryDTO getUserTransactionSummary(Long userId) {
        String key = "user-service::S1-F3::" + userId;
        UserTransactionSummaryDTO cached = redisCacheService.get(key, new com.fasterxml.jackson.core.type.TypeReference<UserTransactionSummaryDTO>() {});
        if (cached != null) return cached;

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        UserTransactionSummaryDTO fromTransaction = transactionServiceClient.getUserTransactionSummary(userId);

        UserTransactionSummaryDTO dto = new UserTransactionSummaryDTO(
                userId,
                user.getName(),
                fromTransaction.getTotalTransactions(),
                fromTransaction.getCompletedTransactions(),
                fromTransaction.getVoidedTransactions(),
                fromTransaction.getTotalIncome(),
                fromTransaction.getTotalExpenses()
        );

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

        List<User> usersWithCurrency = userRepository.findByCurrency(currency);

        List<User> result = usersWithCurrency.stream()
                .filter(user -> {
                    try {
                        long count = transactionServiceClient.getCompletedTransactionCount(user.getId());
                        return count >= minTransactions;
                    } catch (Exception e) {
                        logger.warn("Feign call to transaction-service.getCompletedTransactionCount failed for user {}: {}", user.getId(), e.getMessage());
                        return false;
                    }
                })
                .collect(Collectors.toList());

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
    public List<UserDTO> getUsersByIds(List<Long> ids) {
        if (ids.size() > 100) {
            throw new ResponseStatusException(HttpStatus.valueOf(414), "Too many IDs, max 100");
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        return userRepository.findAllByIds(ids).stream()
                .map(user -> new UserDTO(user.getId(), user.getName(), user.getEmail(), user.getRole(), user.getStatus(), user.getPreferences()))
                .collect(Collectors.toList());
    }

}
