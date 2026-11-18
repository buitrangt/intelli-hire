package org.intellihireinterview.repository;

import org.intellihireinterview.entity.QuestionLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface QuestionLogRepository extends JpaRepository<QuestionLog, Long> {
    List<QuestionLog> findBySessionIdOrderByQuestionOrder(Long sessionId);
}
