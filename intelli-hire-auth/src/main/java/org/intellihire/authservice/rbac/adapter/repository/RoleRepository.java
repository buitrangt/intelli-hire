package org.intellihire.authservice.rbac.adapter.repository;

import jakarta.persistence.LockModeType;
import org.intellihire.authservice.rbac.domain.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RoleEntity r WHERE r.id = :id")
    Optional<RoleEntity> findByIdForUpdate(@Param("id") Long id);

    Optional<RoleEntity> findByName(String name);

    boolean existsByName(String name);

    List<RoleEntity> findByIsActiveTrue();

    List<RoleEntity> findByIsSystemTrue();
}
