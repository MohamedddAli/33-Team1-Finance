package com.team33.financetracker.user.service;

import com.team33.financetracker.user.exception.BadRequestException;
import com.team33.financetracker.user.exception.ResourceNotFoundException;
import com.team33.financetracker.user.model.FinancialGoal;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.repository.FinancialGoalRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FinancialGoalService {

    private final FinancialGoalRepository financialGoalRepository;
    private final UserService userService;
    private final RedisCacheService redisCacheService;

    @Autowired
    public FinancialGoalService(FinancialGoalRepository financialGoalRepository, UserService userService, RedisCacheService redisCacheService) {
        this.financialGoalRepository = financialGoalRepository;
        this.userService = userService;
        this.redisCacheService = redisCacheService;
    }

    public List<FinancialGoal> getAllFinancialGoals() {
        return financialGoalRepository.findAll();
    }

    public List<FinancialGoal> getFinancialGoalsByUserId(Long userId) {
        return financialGoalRepository.findByUserId(userId);
    }

    public FinancialGoal getFinancialGoalById(Long id) {
        return financialGoalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financial goal not found with id: " + id));
    }

    @Transactional
    public FinancialGoal createFinancialGoal(Long userId, FinancialGoal goal) {
        User user = userService.getUserById(userId);
        goal.setUser(user);
        if (goal.getCurrentAmount() == null) {
            goal.setCurrentAmount(0.0);
        }
        if (goal.getIsPrimary() == null) {
            goal.setIsPrimary(false);
        }
        return financialGoalRepository.save(goal);
    }

    @Transactional
    public FinancialGoal updateFinancialGoal(Long id, FinancialGoal goalDetails) {
        FinancialGoal goal = getFinancialGoalById(id);
        goal.setLabel(goalDetails.getLabel());
        goal.setTargetAmount(goalDetails.getTargetAmount());
        goal.setCurrentAmount(goalDetails.getCurrentAmount());
        goal.setDeadline(goalDetails.getDeadline());
        goal.setIsPrimary(goalDetails.getIsPrimary());
        goal.setMetadata(goalDetails.getMetadata());
        return financialGoalRepository.save(goal);
    }

    @Transactional
    public void deleteFinancialGoal(Long id) {
        FinancialGoal goal = getFinancialGoalById(id);
        financialGoalRepository.delete(goal);
    }

    @Transactional
    public User setPrimaryGoal(Long userId, Long goalId) {
        User user = userService.getUserById(userId);
        FinancialGoal targetGoal = getFinancialGoalById(goalId);

        if (!targetGoal.getUser().getId().equals(userId)) {
            throw new BadRequestException("Financial goal does not belong to the user with id: " + userId);
        }

        user.getFinancialGoals().forEach(goal -> goal.setIsPrimary(false));
        targetGoal.setIsPrimary(true);

        User saved = userService.createUser(user);
        redisCacheService.delete("user-service::user::" + userId);
        redisCacheService.deleteByPattern("user-service::S1-F8::" + userId);
        return saved;
    }
}
