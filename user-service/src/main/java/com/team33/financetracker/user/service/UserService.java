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


    @Autowired
    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder, AuthEventRepository authEventRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authEventRepository = authEventRepository;

    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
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
        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = getUserById(id);
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public UserProfileDTO getUserProfile(Long id) {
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

        return new UserProfileDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getPreferences(),
                goalDTOs,
                goalDTOs.size()
        );
    }

    public List<TopSaverDTO> getTopSavers(LocalDateTime startDate, LocalDateTime endDate, int limit) {
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }
        return userRepository.findTopSaversNative(startDate, endDate, limit).stream()
                .map(result -> new TopSaverDTO(
                        ((Number) result[0]).longValue(),
                        (String) result[1],
                        (BigDecimal) result[2],
                        ((Number) result[3]).longValue()
                ))
                .collect(Collectors.toList());
    }

    public List<User> searchByPreference(String key, String value) {
        return userRepository.findByPreference(key, value);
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
    }

    public UserTransactionSummaryDTO getUserTransactionSummary(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        List<Object[]> results = userRepository.getUserTransactionSummary(userId);

        if (results == null || results.isEmpty()) {
            return new UserTransactionSummaryDTO(userId, user.getName(),
                    0L, 0L, 0L, 0.0, 0.0
            );
        }
        Object[] result = results.get(0);
        return new UserTransactionSummaryDTO(
                ((Number) result[0]).longValue(),   // user id
                (String) result[1],                  // name
                ((Number) result[2]).longValue(),    // total Transactions
                ((Number) result[3]).longValue(),    // completed Transactions
                ((Number) result[4]).longValue(),    // voided Transactions
                ((Number) result[5]).doubleValue(),  // total Income
                ((Number) result[6]).doubleValue()   // total Expenses
        );
    }

    @Transactional
    public User updateUserPreferences(Long userId, Map<String, Object> newPreferences) {
        //404
        User user = userRepository.findById(userId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Map<String, Object> existingPreferences = user.getPreferences();
        if (existingPreferences == null) {
            existingPreferences = new HashMap<>();
        }
        existingPreferences.putAll(newPreferences);
        user.setPreferences(existingPreferences);
        return userRepository.save(user);
    }

    public List<User> searchUsers(String name, String email, String role) {
        return userRepository.searchUsers(name, email, role);
    }

    public List<User> getUsersByCurrencyAndMinTransactions(String currency, int minTransactions) {
        if (currency == null || currency.trim().isEmpty()) {
            throw new BadRequestException("Currency cannot be blank");
        }

        return userRepository.findByCurrencyAndMinTransactions(currency, minTransactions);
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

        return user;
    }
    public Page<ActivityEventDTO> getUserActivityFeed(Long id, Long callerUid, String callerRole, int page, int size) {
        // ownership check
        if (!callerUid.equals(id) && !callerRole.equals(UserRole.ADMIN.name())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        // 404 if user not found
        userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        // max size at 100
        if (size > 100) size = 100;
        Pageable pageable = PageRequest.of(page, size);
        Page<AuthEvent> events = authEventRepository.findByUserIdOrderByTimestampDesc(id, pageable);

        return events.map(event -> new ActivityEventDTO(event.getAction(), event.getTimestamp(), event.getDetails()));
    }

}
