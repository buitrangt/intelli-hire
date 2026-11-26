package org.intellihire.authservice.account.adapter.repository;

import jakarta.persistence.LockModeType;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, Long> {

    Optional<AccountEntity> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE a.email = :email")
    Optional<AccountEntity> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE a.id = :id")
    Optional<AccountEntity> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("UPDATE AccountEntity a SET a.emailVerifiedAt = :verifiedAt " +
            "WHERE a.id = :accountId AND a.email = :email AND a.emailVerifiedAt IS NULL")
    int markEmailVerified(@Param("accountId") Long accountId, @Param("email") String email,
                          @Param("verifiedAt") LocalDateTime verifiedAt);

    Optional<AccountEntity> findByUsername(String username);

    Optional<AccountEntity> findByEmailOrUsername(String email, String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM AccountEntity a WHERE (a.email = :identifier OR a.username = :identifier)")
    Optional<AccountEntity> findByEmailOrUsername(@Param("identifier") String identifier);

    @Query("SELECT COUNT(a) > 0 FROM AccountEntity a WHERE a.email = :email AND a.status = :status")
    boolean existsByEmailAndStatus(@Param("email") String email, @Param("status") AccountStatus status);
}
