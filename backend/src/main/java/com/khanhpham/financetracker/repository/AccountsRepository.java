package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.khanhpham.financetracker.model.Accounts;
import java.util.List;
import java.util.Optional;

public interface AccountsRepository extends JpaRepository<Accounts, Long>, JpaSpecificationExecutor<Accounts> {
    List<Accounts> findByUserIdAndDeletedAtIsNull(Long userId);

    List<Accounts> findByUserId(Long userId);

    List<Accounts> findByDeletedAtIsNull();

    @Query("SELECT a FROM Accounts a WHERE a.user.id = :userId AND a.isActive = true AND a.deletedAt IS NULL")
    List<Accounts> findActiveAccountsByUserId(@Param("userId") Long userId);

    Optional<Accounts> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    boolean existsByUserIdAndNameIgnoreCaseAndDeletedAtIsNull(Long userId, String name);
}
