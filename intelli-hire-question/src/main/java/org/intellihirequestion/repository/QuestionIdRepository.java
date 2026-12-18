package org.intellihirequestion.repository;

import java.util.List;
import org.intellihirequestion.entity.Question;
import org.springframework.data.jpa.domain.Specification;

/** Fragment of QuestionRepository: id-only selects, so /random never loads full rows for its pool. */
public interface QuestionIdRepository {

    List<String> findIds(Specification<Question> spec);
}
