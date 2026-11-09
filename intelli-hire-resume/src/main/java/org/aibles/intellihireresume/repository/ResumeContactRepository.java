package org.aibles.intellihireresume.repository;

import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeContact;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResumeContactRepository extends JpaRepository<ResumeContact, String> {

    Optional<ResumeContact> findByResumeId(String resumeId);
}
