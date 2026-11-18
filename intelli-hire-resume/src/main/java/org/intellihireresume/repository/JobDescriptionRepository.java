package org.aibles.intellihireresume.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobDescriptionRepository extends JpaRepository<JobDescription, String> {

    Optional<JobDescription> findByIdAndUserIdAndStatusNot(String id, String userId, JdStatus status);

    Page<JobDescription> findByUserIdAndStatusNot(String userId, JdStatus status, Pageable pageable);

    /**
     * Moves the JD UPLOADED -> PARSING in one UPDATE. Returns 1 for the worker that won and 0 for anyone
     * else (deleted, edited, or the same id popped twice), so a parse never runs twice.
     */
    @Modifying(clearAutomatically = true)
    @Query("update JobDescription j set j.status = :parsing, j.parseStartedAt = :now, j.updatedAt = :now "
            + "where j.id = :id and j.status = :uploaded")
    int claim(@Param("id") String id, @Param("now") Instant now,
              @Param("uploaded") JdStatus uploaded, @Param("parsing") JdStatus parsing);

    List<JobDescription> findByStatusAndUpdatedAtBefore(JdStatus status, Instant cutoff);

    List<JobDescription> findByStatusAndParseStartedAtBefore(JdStatus status, Instant cutoff);
}
