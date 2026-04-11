package com.team33.financetracker.budget.service;

import com.team33.financetracker.budget.dto.NearLimitBudgetDto;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.repository.BudgetAnalyticsRepository;
import com.team33.financetracker.budget.repository.BudgetRepository;
import com.team33.financetracker.budget.repository.UserQueryRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import com.team33.financetracker.budget.exception.BadRequestException;
import com.team33.financetracker.budget.exception.ResourceNotFoundException;
import com.team33.financetracker.budget.model.Budget;
import com.team33.financetracker.budget.repository.BudgetRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final UserQueryRepository userQueryRepository;
    private final BudgetAnalyticsRepository budgetAnalyticsRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            UserQueryRepository userQueryRepository,
            BudgetAnalyticsRepository budgetAnalyticsRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.userQueryRepository = userQueryRepository;
        this.budgetAnalyticsRepository = budgetAnalyticsRepository;

    public BudgetService(BudgetRepository budgetRepository) {
        this.budgetRepository = budgetRepository;
    }

    @Transactional(readOnly = true)
    public List<Budget> getAllBudgets() {
        return budgetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Budget getBudgetById(Long id) {
        return findBudgetOrThrow(id);
    }

    @Transactional
    public Budget createBudget(Budget budget) {
        validateBudget(budget);
        if (budget.getSpentAmount() == null) {
            budget.setSpentAmount(0.0);
        }
        budget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(budget);
    }

    @Transactional
    public Budget updateBudget(Long id, Budget budget) {
        validateBudget(budget);
        Budget existingBudget = findBudgetOrThrow(id);
        existingBudget.setUserId(budget.getUserId());
        existingBudget.setCategory(budget.getCategory());
        existingBudget.setBudgetAmount(budget.getBudgetAmount());
        existingBudget.setSpentAmount(budget.getSpentAmount() == null ? 0.0 : budget.getSpentAmount());
        existingBudget.setPeriod(budget.getPeriod());
        existingBudget.setStartDate(budget.getStartDate());
        existingBudget.setEndDate(budget.getEndDate());
        existingBudget.setStatus(budget.getStatus());
        existingBudget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(existingBudget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
    }

    private Budget findBudgetOrThrow(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget with id " + id + " was not found"));
    }

    private void validateBudget(Budget budget) {
        if (budget == null) {
            throw new BadRequestException("Request body is required");
        }
        if (budget.getUserId() == null) {
            throw new BadRequestException("userId is required");
        }
        if (budget.getCategory() == null) {
            throw new BadRequestException("category is required");
        }
        if (budget.getBudgetAmount() == null || budget.getBudgetAmount() <= 0) {
            throw new BadRequestException("budgetAmount must be positive");
        }
        if (budget.getSpentAmount() != null && budget.getSpentAmount() < 0) {
            throw new BadRequestException("spentAmount must be zero or greater");
        }
        if (budget.getPeriod() == null) {
            throw new BadRequestException("period is required");
        }
        if (budget.getStartDate() == null) {
            throw new BadRequestException("startDate is required");
        }
        if (budget.getEndDate() == null) {
            throw new BadRequestException("endDate is required");
        }
        if (budget.getStartDate().isAfter(budget.getEndDate())) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }
        if (budget.getStatus() == null) {
            throw new BadRequestException("status is required");
        }
    }

    private Map<String, Object> defaultMetadata(Map<String, Object> metadata) {
        return metadata == null ? new LinkedHashMap<>() : metadata;
    }

    @Transactional(readOnly = true)
    public List<Budget> getAllBudgets() {
        return budgetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Budget getBudgetById(Long id) {
        return findBudgetOrThrow(id);
    }

    @Transactional
    public Budget createBudget(Budget budget) {
        validateBudget(budget);
        if (budget.getSpentAmount() == null) {
            budget.setSpentAmount(0.0);
        }
        budget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(budget);
    }

    @Transactional
    public Budget updateBudget(Long id, Budget budget) {
        validateBudget(budget);
        Budget existingBudget = findBudgetOrThrow(id);
        existingBudget.setUserId(budget.getUserId());
        existingBudget.setCategory(budget.getCategory());
        existingBudget.setBudgetAmount(budget.getBudgetAmount());
        existingBudget.setSpentAmount(budget.getSpentAmount() == null ? 0.0 : budget.getSpentAmount());
        existingBudget.setPeriod(budget.getPeriod());
        existingBudget.setStartDate(budget.getStartDate());
        existingBudget.setEndDate(budget.getEndDate());
        existingBudget.setStatus(budget.getStatus());
        existingBudget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(existingBudget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
    }

    @Transactional(readOnly = true)
    public List<Budget> getAllBudgets() {
        return budgetRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Budget getBudgetById(Long id) {
        return findBudgetOrThrow(id);
    }

    @Transactional
    public Budget createBudget(Budget budget) {
        validateBudget(budget);
        if (budget.getSpentAmount() == null) {
            budget.setSpentAmount(0.0);
        }
        budget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(budget);
    }

    @Transactional
    public Budget updateBudget(Long id, Budget budget) {
        validateBudget(budget);
        Budget existingBudget = findBudgetOrThrow(id);
        existingBudget.setUserId(budget.getUserId());
        existingBudget.setCategory(budget.getCategory());
        existingBudget.setBudgetAmount(budget.getBudgetAmount());
        existingBudget.setSpentAmount(budget.getSpentAmount() == null ? 0.0 : budget.getSpentAmount());
        existingBudget.setPeriod(budget.getPeriod());
        existingBudget.setStartDate(budget.getStartDate());
        existingBudget.setEndDate(budget.getEndDate());
        existingBudget.setStatus(budget.getStatus());
        existingBudget.setMetadata(defaultMetadata(budget.getMetadata()));
        return budgetRepository.save(existingBudget);
    }

    @Transactional
    public void deleteBudget(Long id) {
        Budget budget = findBudgetOrThrow(id);
        budgetRepository.delete(budget);
    }

    @Transactional(readOnly = true)
    public Budget getActiveBudget(Long userId, String category) {
        if (!userQueryRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User with id " + userId + " was not found");
        }

        return budgetRepository.findMostRecentActiveBudget(userId, category.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active budget found for user " + userId + " in category " + category
                ));
    }

    @Transactional
    public Budget updateBudgetMetadata(Long budgetId, Map<String, Object> incomingMetadata) {
        Budget budget = findBudgetOrThrow(budgetId);

        Map<String, Object> mergedMetadata = new LinkedHashMap<>();
        if (budget.getMetadata() != null) {
            mergedMetadata.putAll(budget.getMetadata());
        }

        if (incomingMetadata != null) {
            mergedMetadata.putAll(incomingMetadata);
        }

        budget.setMetadata(mergedMetadata);
        return budgetRepository.save(budget);
    }

    @Transactional(readOnly = true)
    public List<NearLimitBudgetDto> findNearLimitBudgets(BigDecimal threshold, String status) {
        return budgetAnalyticsRepository.findNearLimitBudgets(threshold, normalizeStatus(status));
    }

    private Budget findBudgetOrThrow(Long id) {
        return budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget with id " + id + " was not found"));
    }

    private void validateBudget(Budget budget) {
        if (budget == null) {
            throw new BadRequestException("Request body is required");
        }
        if (budget.getUserId() == null) {
            throw new BadRequestException("userId is required");
        }
        if (budget.getCategory() == null) {
            throw new BadRequestException("category is required");
        }
        if (budget.getBudgetAmount() == null || budget.getBudgetAmount() <= 0) {
            throw new BadRequestException("budgetAmount must be positive");
        }
        if (budget.getSpentAmount() != null && budget.getSpentAmount() < 0) {
            throw new BadRequestException("spentAmount must be zero or greater");
        }
        if (budget.getPeriod() == null) {
            throw new BadRequestException("period is required");
        }
        if (budget.getStartDate() == null) {
            throw new BadRequestException("startDate is required");
        }
        if (budget.getEndDate() == null) {
            throw new BadRequestException("endDate is required");
        }
        if (budget.getStartDate().isAfter(budget.getEndDate())) {
            throw new BadRequestException("startDate must be before or equal to endDate");
        }
        if (budget.getStatus() == null) {
            throw new BadRequestException("status is required");
        }
    }

    private Map<String, Object> defaultMetadata(Map<String, Object> metadata) {
        return metadata == null ? new LinkedHashMap<>() : metadata;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }

        return status.trim().toUpperCase(Locale.ROOT);
    }
}
}
