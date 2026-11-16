package org.aibles.intellihirequestion.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.List;
import org.aibles.intellihirequestion.entity.Question;
import org.springframework.data.jpa.domain.Specification;

class QuestionIdRepositoryImpl implements QuestionIdRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<String> findIds(Specification<Question> spec) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<String> query = cb.createQuery(String.class);
        Root<Question> root = query.from(Question.class);
        Predicate predicate = spec.toPredicate(root, query, cb);
        query.select(root.get("id"));
        if (predicate != null) {
            query.where(predicate);
        }
        return entityManager.createQuery(query).getResultList();
    }
}
