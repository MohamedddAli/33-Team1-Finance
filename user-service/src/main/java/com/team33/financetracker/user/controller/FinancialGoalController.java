package com.team33.financetracker.user.controller;

import com.team33.financetracker.user.model.FinancialGoal;
import com.team33.financetracker.user.service.FinancialGoalService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/goals")
public class FinancialGoalController {

    private final FinancialGoalService financialGoalService;

    @Autowired
    public FinancialGoalController(FinancialGoalService financialGoalService) {
        this.financialGoalService = financialGoalService;
    }

    @GetMapping
    public List<FinancialGoal> getAllFinancialGoals() {
        return financialGoalService.getAllFinancialGoals();
    }

    @GetMapping("/{id}")
    public ResponseEntity<FinancialGoal> getFinancialGoalById(@PathVariable Long id) {
        return ResponseEntity.ok(financialGoalService.getFinancialGoalById(id));
    }

    @GetMapping("/user/{userId}")
    public List<FinancialGoal> getFinancialGoalsByUserId(@PathVariable Long userId) {
        return financialGoalService.getFinancialGoalsByUserId(userId);
    }

    @PostMapping("/user/{userId}")
    public ResponseEntity<FinancialGoal> createFinancialGoal(@PathVariable Long userId, @Valid @RequestBody FinancialGoal goal) {
        return new ResponseEntity<>(financialGoalService.createFinancialGoal(userId, goal), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FinancialGoal> updateFinancialGoal(@PathVariable Long id, @Valid @RequestBody FinancialGoal goalDetails) {
        return ResponseEntity.ok(financialGoalService.updateFinancialGoal(id, goalDetails));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFinancialGoal(@PathVariable Long id) {
        financialGoalService.deleteFinancialGoal(id);
        return ResponseEntity.noContent().build();
    }
}
