package org.intellihireresume.repository;

import java.util.Optional;
import org.intellihireresume.entity.ResumeFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeFileRepository extends JpaRepository<ResumeFile, String> {

    Optional<ResumeFile> findByResumeId(String resumeId);

    boolean existsByResumeId(String resumeId);
}