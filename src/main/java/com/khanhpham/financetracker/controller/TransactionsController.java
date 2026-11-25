package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.CreateTransactionRequest;
import com.khanhpham.financetracker.dto.request.UpdateTransactionRequest;
import com.khanhpham.financetracker.dto.response.TransactionResponse;
import com.khanhpham.financetracker.service.TransactionsService;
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

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionsController {

    private final TransactionsService transactionsService;

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(
            Authentication authentication,
            @Valid @RequestBody CreateTransactionRequest request) {
        String username = extractUsername(authentication);
        TransactionResponse response = transactionsService.createTransaction(username, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransactionById(
            Authentication authentication,
            @PathVariable Long id) {
        String username = extractUsername(authentication);
        TransactionResponse response = transactionsService.getTransactionById(username, id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> updateTransaction(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTransactionRequest request,
            Authentication authentication) {
        String username = extractUsername(authentication);
        TransactionResponse response = transactionsService.updateTransaction(username, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable Long id,
            Authentication authentication) {
        String username = extractUsername(authentication);
        transactionsService.deleteTransaction(username, id);
        return ResponseEntity.noContent().build();
    }

    private String extractUsername(Authentication authentication) {
        return (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
    }
}
