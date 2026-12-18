package org.intellihire.authservice.account.adapter.repository;

import jakarta.persistence.LockModeType;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, Long> {

    String ADMIN_ACCOUNT_SCOPE = """
            (:includeAdministrators = true OR NOT EXISTS (
                SELECT ar.id FROM AccountRoleEntity ar JOIN ar.role r
                WHERE ar.accountId = a.id AND r.name IN :roles AND r.isActive = true
                  AND (ar.expiresAt IS NULL OR ar.expiresAt > CURRENT_TIMESTAMP)
            ))
            """;

    @Query("""
            SELECT a FROM AccountEntity a
            WHERE (:status IS NULL OR a.status = :status)
              AND (:search = '' OR locate(:search, lower(a.username)) > 0 OR locate(:search, lower(a.email)) > 0)
              AND
            """ + ADMIN_ACCOUNT_SCOPE)
    Page<AccountEntity> findAdminAccounts(@Param("includeAdministrators") boolean includeAdministrators,
                                          @Param("roles") Set<String> roles,
                                          @Param("status") AccountStatus status,
                                          @Param("search") String search,
                                          Pageable pageable);

    @Query("""
            SELECT a.id AS id, a.username AS username FROM AccountEntity a
            WHERE a.id IN :ids AND
            """ + ADMIN_ACCOUNT_SCOPE)
    List<AccountUsername> findAdminAccountUsernames(@Param("ids") Set<Long> ids,
                                                    @Param("includeAdministrators") boolean includeAdministrators,
                                                    @Param("roles") Set<String> roles);

    interface AccountUsername {
        Long getId();
        String getUsername();
    }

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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE AccountEntity a SET a.emailVerifiedAt = NULL WHERE a.id = :accountId")
    void clearEmailVerification(@Param("accountId") Long accountId);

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
