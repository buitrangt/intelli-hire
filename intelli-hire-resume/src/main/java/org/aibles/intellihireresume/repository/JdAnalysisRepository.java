package org.aibles.intellihireresume.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.enums.JdAnalysisStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JdAnalysisRepository extends JpaRepository<JdAnalysis, String> {

    Optional<JdAnalysis> findByIdAndUserId(String id, String userId);

    List<JdAnalysis> findByJobDescriptionIdAndUserIdOrderByCreatedAtDesc(String jobDescriptionId, String userId);

    /** QUEUED -> RUNNING in one UPDATE: 1 for the worker that won, 0 for anyone else. */
    @Modifying(clearAutomatically = true)
    @Query("update JdAnalysis a set a.status = :running, a.startedAt = :now, a.updatedAt = :now "
            + "where a.id = :id and a.status = :queued")
    int claim(@Param("id") String id, @Param("now") Instant now,
              @Param("queued") JdAnalysisStatus queued, @Param("running") JdAnalysisStatus running);

    List<JdAnalysis> findByStatusAndUpdatedAtBefore(JdAnalysisStatus status, Instant cutoff);

    List<JdAnalysis> findByStatusAndStartedAtBefore(JdAnalysisStatus status, Instant cutoff);
}
