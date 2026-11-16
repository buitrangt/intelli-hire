package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResumeSkillRepository extends JpaRepository<ResumeSkill, String> {

    /** Loads the skill in the same query so listing N skills does not run N extra selects. */
    @EntityGraph(attributePaths = "skill")
    List<ResumeSkill> findByResumeIdOrderByPrimaryDescCreatedAtAsc(String resumeId);

    Optional<ResumeSkill> findByIdAndResumeId(String id, String resumeId);

    boolean existsByResumeIdAndSkillId(String resumeId, String skillId);

    /** Bulk DELETE run at once (a derived deleteBy loads rows and Hibernate flushes inserts first). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ResumeSkill e where e.resumeId = :resumeId")
    int deleteAllByResumeId(@Param("resumeId") String resumeId);
}
