package com.team33.financetracker.user.service;

import com.team33.financetracker.user.exception.ResourceNotFoundException;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.model.UserStatus;
import com.team33.financetracker.user.repository.UserRepository;
import dto.UserTransactionSummaryDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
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
        return userRepository.save(user);
    }

    @Transactional
    public User updateUser(Long id, User userDetails) {
        User user = getUserById(id);
        user.setName(userDetails.getName());
        user.setEmail(userDetails.getEmail());
        user.setPassword(userDetails.getPassword());
        user.setPhone(userDetails.getPhone());
        user.setRole(userDetails.getRole());
        user.setStatus(userDetails.getStatus());
        user.setPreferences(userDetails.getPreferences());
        return userRepository.save(user);
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = getUserById(id);
        userRepository.delete(user);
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
                ((Number) result[0]).longValue(),   // user Id
                (String) result[1],                  // name
                ((Number) result[2]).longValue(),    // total Transactions
                ((Number) result[3]).longValue(),    // completed Transactions
                ((Number) result[4]).longValue(),    // voided Transactions
                ((Number) result[5]).doubleValue(),  // total Income
                ((Number) result[6]).doubleValue()   // total Expenses
        );
    }
}
