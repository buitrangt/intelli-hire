package org.intellihireresume.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.intellihireresume.entity.ResumeParseJob;
import org.intellihireresume.entity.enums.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ResumeParseJobRepository extends JpaRepository<ResumeParseJob, String> {

    Optional<ResumeParseJob> findByResumeId(String resumeId);

    List<ResumeParseJob> findByResumeIdIn(Collection<String> resumeIds);

    /**
     * Moves the job QUEUED -> RUNNING in one UPDATE. Returns 1 for the worker that won and 0 for
     * anyone else (job canceled, or the same id popped twice), so a job never runs twice.
     */
    @Modifying(clearAutomatically = true)
    @Query("update ResumeParseJob j set j.status = :running, j.progress = 10, j.startedAt = :now, "
            + "j.updatedAt = :now where j.id = :id and j.status = :queued")
    int claim(@Param("id") String id, @Param("now") Instant now,
              @Param("queued") JobStatus queued, @Param("running") JobStatus running);

    List<ResumeParseJob> findByStatusAndUpdatedAtBefore(JobStatus status, Instant cutoff);

    List<ResumeParseJob> findByStatusAndStartedAtBefore(JobStatus status, Instant cutoff);
}
