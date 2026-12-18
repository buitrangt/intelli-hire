package org.intellihirereport.repository;

import jakarta.persistence.LockModeType;
import org.intellihirereport.entity.InterviewReport;
import org.intellihirereport.entity.enums.ReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.time.Instant;

@Repository
public interface InterviewReportRepository extends JpaRepository<InterviewReport, String> {

    Optional<InterviewReport> findBySessionId(String sessionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from InterviewReport r where r.id = :id")
    Optional<InterviewReport> findForUpdate(@Param("id") String id);

    @Query(value = """
            SELECT * FROM {h-schema}interview_reports
            WHERE generation_status IN ('PENDING', 'RUNNING') AND generation_due_at <= :now
            ORDER BY generation_due_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<InterviewReport> findDueGeneration(@Param("now") Instant now);

    boolean existsBySessionId(String sessionId);

    Page<InterviewReport> findByUserId(Long userId, Pageable pageable);

    Page<InterviewReport> findByUserIdAndStatus(Long userId, ReportStatus status, Pageable pageable);

    @Query("SELECT COUNT(r) FROM InterviewReport r WHERE r.userId = :userId")
    int countByUserId(@Param("userId") Long userId);

    @Query("SELECT AVG(r.totalScore / r.maxScore * 100) FROM InterviewReport r WHERE r.userId = :userId AND r.maxScore > 0 AND r.totalScore IS NOT NULL")
    Double getAverageScorePercentByUserId(@Param("userId") Long userId);

    @Query("SELECT MAX(r.totalScore / r.maxScore * 100) FROM InterviewReport r WHERE r.userId = :userId AND r.maxScore > 0 AND r.totalScore IS NOT NULL")
    Double getMaxScorePercentByUserId(@Param("userId") Long userId);

    @Query("SELECT MIN(r.totalScore / r.maxScore * 100) FROM InterviewReport r WHERE r.userId = :userId AND r.maxScore > 0 AND r.totalScore IS NOT NULL")
    Double getMinScorePercentByUserId(@Param("userId") Long userId);
}
