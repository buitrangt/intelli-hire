package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeRepository extends JpaRepository<Resume, String> {

    Optional<Resume> findByIdAndUserIdAndActiveTrue(String id, String userId);

    List<Resume> findByUserIdAndActiveTrue(String userId);

    boolean existsByUserIdAndTitle(String userId, String title);
}
