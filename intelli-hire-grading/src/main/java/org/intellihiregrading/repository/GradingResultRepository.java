package org.intellihiregrading.repository;

import org.intellihiregrading.entity.GradingResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradingResultRepository extends JpaRepository<GradingResult, String> {

    List<GradingResult> findByGradingSessionId(String gradingSessionId);

    Optional<GradingResult> findFirstByGradingSessionIdAndQuestionId(String gradingSessionId, String questionId);

    @Modifying
    @Transactional
    void deleteByGradingSessionId(String gradingSessionId);
}
