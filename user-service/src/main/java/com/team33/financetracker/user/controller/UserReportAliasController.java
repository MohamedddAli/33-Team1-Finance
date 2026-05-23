package com.team33.financetracker.user.controller;

import com.team33.financetracker.user.dto.TopSaverDTO;
import com.team33.financetracker.user.service.UserService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class UserReportAliasController {

    private final UserService userService;

    public UserReportAliasController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping({"/api/reports/top-savers", "/reports/top-savers"})
    public ResponseEntity<List<TopSaverDTO>> getTopSavers(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "10") int limit) {
        try {
            return ResponseEntity.ok(userService.getTopSavers(
                    startDate.atStartOfDay(),
                    endDate.atTime(23, 59, 59),
                    limit));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }
}
