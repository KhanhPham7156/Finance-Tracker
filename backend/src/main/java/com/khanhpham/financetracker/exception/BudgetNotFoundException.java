package com.khanhpham.financetracker.exception;

public class BudgetNotFoundException extends ResourceNotFoundException {
    public BudgetNotFoundException(String message) {
        super(message);
    }
}
