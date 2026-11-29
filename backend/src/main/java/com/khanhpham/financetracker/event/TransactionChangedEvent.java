package com.khanhpham.financetracker.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class TransactionChangedEvent {
    private final Long accountId;
}
