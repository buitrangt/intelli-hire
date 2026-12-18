package org.intellihire.authservice.profile.adapter.repository;

import jakarta.persistence.LockModeType;
import org.intellihire.authservice.profile.domain.UserProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfileEntity, Long> {

    Optional<UserProfileEntity> findByAccountId(Long accountId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM UserProfileEntity p WHERE p.accountId = :accountId")
    Optional<UserProfileEntity> findByAccountIdForUpdate(@Param("accountId") Long accountId);

    Optional<UserProfileEntity> findByPhone(String phone);

    boolean existsByAccountId(Long accountId);

    boolean existsByPhone(String phone);

    void deleteByAccountId(Long accountId);
}
