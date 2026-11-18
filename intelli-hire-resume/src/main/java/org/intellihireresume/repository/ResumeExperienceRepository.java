package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResumeExperienceRepository extends JpaRepository<ResumeExperience, String> {

    List<ResumeExperience> findByResumeIdOrderByStartDateDesc(String resumeId);

    Optional<ResumeExperience> findByIdAndResumeId(String id, String resumeId);

    /** Bulk DELETE run at once (a derived deleteBy loads rows and Hibernate flushes inserts first). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ResumeExperience e where e.resumeId = :resumeId")
    int deleteAllByResumeId(@Param("resumeId") String resumeId);
}
