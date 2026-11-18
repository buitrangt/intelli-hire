package org.aibles.intellihireresume.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeEducation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResumeEducationRepository extends JpaRepository<ResumeEducation, String> {

    List<ResumeEducation> findByResumeIdOrderByStartYearDesc(String resumeId);

    Optional<ResumeEducation> findByIdAndResumeId(String id, String resumeId);

    /** Bulk DELETE run at once (a derived deleteBy loads rows and Hibernate flushes inserts first). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ResumeEducation e where e.resumeId = :resumeId")
    int deleteAllByResumeId(@Param("resumeId") String resumeId);
}
