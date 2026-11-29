package com.khanhpham.financetracker.exception;

public class InvalidCategoryOperationException extends IllegalArgumentException {
    public InvalidCategoryOperationException(String message) {
        super(message);
    }
}
