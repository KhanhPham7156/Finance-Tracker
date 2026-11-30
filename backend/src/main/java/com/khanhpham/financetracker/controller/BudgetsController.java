package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.CreateBudgetRequest;
import com.khanhpham.financetracker.dto.request.UpdateBudgetRequest;
import com.khanhpham.financetracker.dto.response.BudgetAlertResponse;
import com.khanhpham.financetracker.dto.response.BudgetProgressResponse;
import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.service.BudgetsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/budgets")
@RequiredArgsConstructor
public class BudgetsController {

    private final BudgetsService budgetsService;

    @GetMapping
    public ResponseEntity<List<BudgetResponse>> getActiveBudgets(Authentication authentication) {
        String username = extractUsername(authentication);
        List<BudgetResponse> responses = budgetsService.getActiveBudgets(username);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<BudgetAlertResponse>> getBudgetAlerts(Authentication authentication) {
        String username = extractUsername(authentication);
        List<BudgetAlertResponse> responses = budgetsService.getBudgetAlerts(username);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}/progress")
    public ResponseEntity<BudgetProgressResponse> getBudgetProgress(
            Authentication authentication,
            @PathVariable Long id) {
        String username = extractUsername(authentication);
        BudgetProgressResponse response = budgetsService.getBudgetProgress(username, id);
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<BudgetResponse> createBudget(
            Authentication authentication,
            @Valid @RequestBody CreateBudgetRequest request) {
        String username = extractUsername(authentication);
        BudgetResponse response = budgetsService.createBudget(username, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BudgetResponse> updateBudget(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateBudgetRequest request) {
        String username = extractUsername(authentication);
        BudgetResponse response = budgetsService.updateBudget(username, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBudget(
            Authentication authentication,
            @PathVariable Long id) {
        String username = extractUsername(authentication);
        budgetsService.deleteBudget(username, id);
        return ResponseEntity.noContent().build();
    }

    private String extractUsername(Authentication authentication) {
        return (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
