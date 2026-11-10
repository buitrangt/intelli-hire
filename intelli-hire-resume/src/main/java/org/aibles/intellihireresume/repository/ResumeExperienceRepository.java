package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeExperienceRepository extends JpaRepository<ResumeExperience, String> {

    List<ResumeExperience> findByResumeIdOrderByStartDateDesc(String resumeId);

    Optional<ResumeExperience> findByIdAndResumeId(String id, String resumeId);
}
