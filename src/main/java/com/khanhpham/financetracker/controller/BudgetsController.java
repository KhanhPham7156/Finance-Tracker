package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.response.BudgetResponse;
import com.khanhpham.financetracker.service.BudgetsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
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
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        List<BudgetResponse> responses = budgetsService.getActiveBudgets(username);
        return ResponseEntity.ok(responses);
    }
}
