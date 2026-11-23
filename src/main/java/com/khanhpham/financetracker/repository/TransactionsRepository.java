package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.khanhpham.financetracker.model.enums.CategoryType;
import com.khanhpham.financetracker.model.Transactions;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionsRepository extends JpaRepository<Transactions, Long>, JpaSpecificationExecutor<Transactions> {
    List<Transactions> findByUserIdAndDeletedAtIsNull(Long userId);

    @Query("SELECT t FROM Transactions t WHERE t.user.id = :userId AND t.transactionDate BETWEEN :start AND :end AND t.deletedAt IS NULL")
    List<Transactions> findTransactionsInPeriod(@Param("userId") Long userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    List<Transactions> findByAccountIdAndDeletedAtIsNull(Long accountId);

    List<Transactions> findByCategoryIdAndDeletedAtIsNull(Long categoryId);

    List<Transactions> findByReceiptIdAndDeletedAtIsNull(Long receiptId);

    @EntityGraph(attributePaths = {"user", "account", "category", "receipt"})
    Optional<Transactions> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transactions t WHERE t.account.id = :accountId AND t.category.type = :categoryType AND t.deletedAt IS NULL")
    BigDecimal sumAmountByAccountIdAndCategoryType(@Param("accountId") Long accountId, @Param("categoryType") CategoryType categoryType);
}
