package org.intellihireresume.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.intellihireresume.entity.ResumeFile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeFileRepository extends JpaRepository<ResumeFile, String> {

    Optional<ResumeFile> findByResumeId(String resumeId);

    boolean existsByResumeId(String resumeId);

    List<ResumeFile> findByResumeIdIn(Collection<String> resumeIds);
}