package com.khanhpham.financetracker.repository;

import com.khanhpham.financetracker.model.RecurringTransactions;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RecurringTransactionsRepository extends JpaRepository<RecurringTransactions, Long> {

    @EntityGraph(attributePaths = {"user", "account", "category"})
    List<RecurringTransactions> findAllByUserIdAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(Long userId);

    @EntityGraph(attributePaths = {"user", "account", "category"})
    List<RecurringTransactions> findAllByUserIdAndIsActiveAndDeletedAtIsNullOrderByNextExecutionDateAscIdAsc(Long userId, Boolean isActive);

    @EntityGraph(attributePaths = {"user", "account", "category"})
    Optional<RecurringTransactions> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);
}
