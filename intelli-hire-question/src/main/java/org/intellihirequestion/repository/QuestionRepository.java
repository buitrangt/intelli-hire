package org.aibles.intellihirequestion.repository;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihirequestion.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface QuestionRepository extends JpaRepository<Question, String>, JpaSpecificationExecutor<Question>,
        QuestionIdRepository {

    Optional<Question> findByIdAndActiveTrue(String id);

    List<Question> findByIdInAndActiveTrue(List<String> ids);

    boolean existsByTopicIdAndActiveTrue(String topicId);

    boolean existsByDifficultyId(String difficultyId);
}
