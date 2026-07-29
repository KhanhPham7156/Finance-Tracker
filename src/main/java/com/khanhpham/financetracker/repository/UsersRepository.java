package com.khanhpham.financetracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.khanhpham.financetracker.model.Users;
import java.util.List;
import java.util.Optional;

public interface UsersRepository extends JpaRepository<Users, Long>, JpaSpecificationExecutor<Users> {
    Optional<Users> findByUsernameAndDeletedAtIsNull(String username);

    Optional<Users> findByEmailAndDeletedAtIsNull(String email);

    boolean existsByUsernameAndDeletedAtIsNull(String username);

    boolean existsByEmailAndDeletedAtIsNull(String email);

    List<Users> findByDeletedAtIsNull();

    Optional<Users> findByIdAndDeletedAtIsNull(Long id);
}
    