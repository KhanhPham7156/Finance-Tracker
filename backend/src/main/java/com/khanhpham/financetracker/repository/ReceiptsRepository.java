package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.khanhpham.financetracker.model.Receipts;
import java.util.List;
import java.util.Optional;

public interface ReceiptsRepository extends JpaRepository<Receipts, Long>, JpaSpecificationExecutor<Receipts> {
    List<Receipts> findByUserIdAndDeletedAtIsNull(Long userId);

    Optional<Receipts> findByIdAndUserIdAndDeletedAtIsNull(Long id, Long userId);

    Optional<Receipts> findByStorageKeyAndDeletedAtIsNull(String storageKey);
}
