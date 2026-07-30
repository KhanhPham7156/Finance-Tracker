package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.khanhpham.financetracker.model.RefreshTokens;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokensRepository extends JpaRepository<RefreshTokens, Long> {
    Optional<RefreshTokens> findByToken(String token);

    Optional<RefreshTokens> findByTokenAndIsRevokedFalse(String token);

    List<RefreshTokens> findByUserIdAndIsRevokedFalse(Long userId);

    List<RefreshTokens> findByUserIdAndIsRevokedFalseAndExpiresAtAfter(Long userId, LocalDateTime now);

    void deleteByUserId(Long userId);
}
