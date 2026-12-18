package org.intellihirequestion.repository;

import java.util.Optional;
import org.intellihirequestion.entity.Rubric;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RubricRepository extends JpaRepository<Rubric, String> {

    Optional<Rubric> findByQuestionId(String questionId);

    Optional<Rubric> findByQuestionIdAndActiveTrue(String questionId);
}
