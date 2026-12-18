package org.intellihirereport.repository;

import org.intellihirereport.entity.SkillScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SkillScoreRepository extends JpaRepository<SkillScore, String> {

    List<SkillScore> findByReportId(String reportId);

    @Query("""
            SELECT s FROM SkillScore s JOIN InterviewReport r ON r.id = s.reportId
            WHERE r.userId = :userId AND s.skillName = :skillName AND r.id <> :excludedReportId
            ORDER BY r.createdAt ASC NULLS FIRST, r.id ASC
            """)
    List<SkillScore> findRemainingAttempts(@Param("userId") Long userId, @Param("skillName") String skillName,
                                          @Param("excludedReportId") String excludedReportId);
}
