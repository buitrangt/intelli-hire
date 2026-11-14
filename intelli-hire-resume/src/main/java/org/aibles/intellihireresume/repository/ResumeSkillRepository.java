package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeSkillRepository extends JpaRepository<ResumeSkill, String> {

    /** Loads the skill in the same query so listing N skills does not run N extra selects. */
    @EntityGraph(attributePaths = "skill")
    List<ResumeSkill> findByResumeIdOrderByPrimaryDescCreatedAtAsc(String resumeId);

    Optional<ResumeSkill> findByIdAndResumeId(String id, String resumeId);

    boolean existsByResumeIdAndSkillId(String resumeId, String skillId);
}
