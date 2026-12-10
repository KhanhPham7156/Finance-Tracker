package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.CreateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.request.UpdateRecurringTransactionRequest;
import com.khanhpham.financetracker.dto.response.RecurringTransactionResponse;
import com.khanhpham.financetracker.service.RecurringTransactionsService;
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

    @PostMapping
    public ResponseEntity<RecurringTransactionResponse> createRecurringTransaction(
            Authentication authentication,
            @Valid @RequestBody CreateRecurringTransactionRequest request) {
        String username = extractUsername(authentication);
        RecurringTransactionResponse response = recurringTransactionsService.createRecurringTransaction(username, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecurringTransactionResponse> updateRecurringTransaction(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRecurringTransactionRequest request) {
        String username = extractUsername(authentication);
        RecurringTransactionResponse response = recurringTransactionsService.updateRecurringTransaction(username, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRecurringTransaction(
            Authentication authentication,
            @PathVariable Long id) {
        String username = extractUsername(authentication);
        recurringTransactionsService.deleteRecurringTransaction(username, id);
        return ResponseEntity.noContent().build();
    }

    private String extractUsername(Authentication authentication) {
        return (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
