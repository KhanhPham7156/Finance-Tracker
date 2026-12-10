package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/recurring-transactions")
@RequiredArgsConstructor
public class RecurringTransactionsController {

    private final RecurringTransactionsService recurringTransactionsService;

    @GetMapping
    public ResponseEntity<List<RecurringTransactionResponse>> getRecurringTransactions(
            Authentication authentication,
            @RequestParam(required = false) Boolean isActive) {
        String username = extractUsername(authentication);
        List<RecurringTransactionResponse> responses = recurringTransactionsService.getRecurringTransactions(username, isActive);
        return ResponseEntity.ok(responses);
    }

    private String extractUsername(Authentication authentication) {
        return (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
