package org.aibles.intellihireresume.repository;

import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeSkillProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeSkillProfileRepository extends JpaRepository<ResumeSkillProfile, String> {

    Optional<ResumeSkillProfile> findByResumeId(String resumeId);
}
