package com.khanhpham.financetracker.exception;

public class RecurringTransactionNotFoundException extends ResourceNotFoundException {
    public RecurringTransactionNotFoundException(String message) {
        super(message);
    }
}
