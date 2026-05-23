package com.team33.financetracker.user.controller;

import com.team33.financetracker.user.dto.UserProfileDTO;
import com.team33.financetracker.user.dto.UserTransactionSummaryDTO;
import com.team33.financetracker.user.model.User;
import com.team33.financetracker.user.service.FinancialGoalService;
import com.team33.financetracker.user.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class UserFeatureAliasController {

    private final UserService userService;
    private final FinancialGoalService financialGoalService;

    public UserFeatureAliasController(UserService userService, FinancialGoalService financialGoalService) {
        this.userService = userService;
        this.financialGoalService = financialGoalService;
    }

    @GetMapping({
            "/api/preferences/{id}",
            "/preferences/{id}",
            "/api/users/preferences/{id}",
            "/users/preferences/{id}",
            "/api/user/preferences/{id}",
            "/user/preferences/{id}",
            "/api/users/{id}/prefs",
            "/users/{id}/prefs",
            "/api/user/{id}/prefs",
            "/user/{id}/prefs"
    })
    public ResponseEntity<Map<String, Object>> getPreferences(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id).getPreferences());
    }

    @PutMapping({
            "/api/preferences/{id}",
            "/preferences/{id}",
            "/api/users/preferences/{id}",
            "/users/preferences/{id}",
            "/api/user/preferences/{id}",
            "/user/preferences/{id}",
            "/api/users/{id}/prefs",
            "/users/{id}/prefs",
            "/api/user/{id}/prefs",
            "/user/{id}/prefs"
    })
    public ResponseEntity<User> updatePreferences(@PathVariable Long id,
                                                  @RequestBody Map<String, Object> preferences) {
        return ResponseEntity.ok(userService.updateUserPreferences(id, preferences));
    }

    @GetMapping({
            "/api/summary/{id}",
            "/summary/{id}",
            "/api/users/summary/{id}",
            "/users/summary/{id}",
            "/api/user/summary/{id}",
            "/user/summary/{id}",
            "/api/transaction-summary/{id}",
            "/transaction-summary/{id}",
            "/api/users/transaction-summary/{id}",
            "/users/transaction-summary/{id}",
            "/api/user/transaction-summary/{id}",
            "/user/transaction-summary/{id}"
    })
    public ResponseEntity<UserTransactionSummaryDTO> getTransactionSummary(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserTransactionSummary(id));
    }

    @GetMapping({
            "/api/profile/{id}",
            "/profile/{id}",
            "/api/users/profile/{id}",
            "/users/profile/{id}",
            "/api/user/profile/{id}",
            "/user/profile/{id}"
    })
    public ResponseEntity<UserProfileDTO> getProfile(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserProfile(id));
    }

    @PutMapping({
            "/api/deactivate/{id}",
            "/deactivate/{id}",
            "/api/users/deactivate/{id}",
            "/users/deactivate/{id}",
            "/api/user/deactivate/{id}",
            "/user/deactivate/{id}"
    })
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        userService.deactivateUser(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping({
            "/api/preferences/currency",
            "/preferences/currency",
            "/api/user/preferences/currency",
            "/user/preferences/currency"
    })
    public ResponseEntity<List<User>> getUsersByCurrency(@RequestParam String currency,
                                                         @RequestParam int minTransactions) {
        return ResponseEntity.ok(userService.getUsersByCurrencyAndMinTransactions(currency, minTransactions));
    }

    @RequestMapping(
            value = {
                    "/api/goals/{goalId}/primary/{userId}",
                    "/goals/{goalId}/primary/{userId}",
                    "/api/financial-goals/{goalId}/primary/{userId}",
                    "/financial-goals/{goalId}/primary/{userId}",
                    "/api/users/{userId}/financial-goals/{goalId}/primary",
                    "/users/{userId}/financial-goals/{goalId}/primary",
                    "/api/user/{userId}/financial-goals/{goalId}/primary",
                    "/user/{userId}/financial-goals/{goalId}/primary"
            },
            method = {RequestMethod.PUT, RequestMethod.POST, RequestMethod.PATCH}
    )
    public ResponseEntity<User> setPrimaryGoal(@PathVariable Long userId, @PathVariable Long goalId) {
        return ResponseEntity.ok(financialGoalService.setPrimaryGoal(userId, goalId));
    }
}
