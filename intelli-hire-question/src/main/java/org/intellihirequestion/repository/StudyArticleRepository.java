package org.intellihirequestion.repository;

import java.util.Optional;
import org.intellihirequestion.entity.StudyArticle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface StudyArticleRepository extends JpaRepository<StudyArticle, String>,
        JpaSpecificationExecutor<StudyArticle> {

    Optional<StudyArticle> findByIdAndActiveTrue(String id);

    boolean existsByDifficultyId(String difficultyId);

    boolean existsByTopicIdAndActiveTrue(String topicId);
}
