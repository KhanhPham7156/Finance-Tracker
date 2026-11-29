package com.khanhpham.financetracker.controller;

import com.khanhpham.financetracker.dto.request.CreateAccountRequest;
import com.khanhpham.financetracker.dto.request.UpdateAccountRequest;
import com.khanhpham.financetracker.dto.response.AccountResponse;
import com.khanhpham.financetracker.service.AccountsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
public class AccountsController {

    private final AccountsService accountsService;
    
    @PostMapping
    public ResponseEntity<AccountResponse> createAccount(
            Authentication authentication,
            @Valid @RequestBody CreateAccountRequest request) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        AccountResponse response = accountsService.createAccount(username, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AccountResponse>> getAllAccounts(Authentication authentication) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        List<AccountResponse> responses = accountsService.getAllAccounts(username);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountResponse> getAccountById(Authentication authentication, @PathVariable Long id) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        AccountResponse response = accountsService.getAccountById(username, id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<AccountResponse> updateAccount(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateAccountRequest request) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        AccountResponse response = accountsService.updateAccount(username, id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAccount(Authentication authentication, @PathVariable Long id) {
        String username = (authentication != null) ? authentication.getName()
                : SecurityContextHolder.getContext().getAuthentication().getName();
        accountsService.deleteAccount(username, id);
        return ResponseEntity.noContent().build();
    }
}
