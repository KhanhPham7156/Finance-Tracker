package com.khanhpham.financetracker.event.listener;

import com.khanhpham.financetracker.event.TransactionChangedEvent;
import com.khanhpham.financetracker.service.AccountsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountBalanceEventListener {

    private final AccountsService accountsService;

    @EventListener
    public void handleTransactionChangedEvent(TransactionChangedEvent event) {
        if (event != null && event.getAccountId() != null) {
            log.info("Recalculating account balance for accountId: {}", event.getAccountId());
            accountsService.updateAccountBalance(event.getAccountId());
        }
    }
}
