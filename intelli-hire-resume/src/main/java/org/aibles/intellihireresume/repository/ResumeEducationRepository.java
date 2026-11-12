package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeEducation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeEducationRepository extends JpaRepository<ResumeEducation, String> {

    List<ResumeEducation> findByResumeIdOrderByStartYearDesc(String resumeId);

    Optional<ResumeEducation> findByIdAndResumeId(String id, String resumeId);
}