package org.intellihireinterview.repository;

import org.intellihireinterview.entity.UserAnswerRaw;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UserAnswerRawRepository extends JpaRepository<UserAnswerRaw, Long> {
    List<UserAnswerRaw> findBySessionIdOrderBySubmittedAt(Long sessionId);
    boolean existsBySessionIdAndQuestionId(Long sessionId, String questionId);
}
