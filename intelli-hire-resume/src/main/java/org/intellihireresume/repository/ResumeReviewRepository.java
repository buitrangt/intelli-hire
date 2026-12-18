package org.intellihireresume.repository;

import java.util.Optional;
import org.intellihireresume.entity.ResumeReview;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeReviewRepository extends JpaRepository<ResumeReview, String> {

    Optional<ResumeReview> findByResumeId(String resumeId);
}
