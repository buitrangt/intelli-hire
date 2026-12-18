package org.intellihireresume.repository;

import java.util.Optional;
import org.intellihireresume.entity.ResumeSkillProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeSkillProfileRepository extends JpaRepository<ResumeSkillProfile, String> {

    Optional<ResumeSkillProfile> findByResumeId(String resumeId);
}
