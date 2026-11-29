package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.khanhpham.financetracker.model.Budgets;
import com.khanhpham.financetracker.model.enums.BudgetPeriod;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BudgetsRepository extends JpaRepository<Budgets, Long>, JpaSpecificationExecutor<Budgets> {
    List<Budgets> findByUserIdAndDeletedAtIsNull(Long userId);

    @Query("SELECT b FROM Budgets b WHERE b.user.id = :userId AND b.isActive = true AND b.deletedAt IS NULL")
    List<Budgets> findActiveBudgetsByUserId(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"user", "category"})
    Optional<Budgets> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    @Query("SELECT b FROM Budgets b WHERE b.user.id = :userId AND b.startDate <= :date1 AND b.endDate >= :date2 AND b.deletedAt IS NULL")
    List<Budgets> findActiveBudgets(@Param("userId") Long userId, @Param("date1") LocalDate date1, @Param("date2") LocalDate date2);

    @EntityGraph(attributePaths = {"user", "category"})
    @Query("SELECT b FROM Budgets b WHERE b.user.id = :userId AND b.isActive = true AND b.deletedAt IS NULL AND b.startDate <= :date AND b.endDate >= :date")
    List<Budgets> findActiveBudgetsForDate(@Param("userId") Long userId, @Param("date") LocalDate date);

    @Query("""
            SELECT COUNT(b) > 0 FROM Budgets b
            WHERE b.user.id = :userId
              AND b.isActive = true
              AND b.deletedAt IS NULL
              AND b.period = :period
              AND ((:categoryId IS NULL AND b.category IS NULL) OR (:categoryId IS NOT NULL AND b.category.id = :categoryId))
              AND b.startDate <= :endDate
              AND b.endDate >= :startDate
            """)
    boolean existsOverlappingActiveBudget(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("period") BudgetPeriod period,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("""
            SELECT COUNT(b) > 0 FROM Budgets b
            WHERE b.user.id = :userId
              AND b.id <> :excludeBudgetId
              AND b.isActive = true
              AND b.deletedAt IS NULL
              AND b.period = :period
              AND ((:categoryId IS NULL AND b.category IS NULL) OR (:categoryId IS NOT NULL AND b.category.id = :categoryId))
              AND b.startDate <= :endDate
              AND b.endDate >= :startDate
            """)
    boolean existsOverlappingActiveBudgetExcludingId(
            @Param("userId") Long userId,
            @Param("excludeBudgetId") Long excludeBudgetId,
            @Param("categoryId") Long categoryId,
            @Param("period") BudgetPeriod period,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
