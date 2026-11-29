package com.khanhpham.financetracker.exception;

public class ReceiptNotFoundException extends ResourceNotFoundException {
    public ReceiptNotFoundException(String message) {
        super(message);
    }
}
