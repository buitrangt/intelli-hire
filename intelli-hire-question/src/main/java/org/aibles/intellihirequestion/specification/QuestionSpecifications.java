package org.aibles.intellihirequestion.specification;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.QuestionTag;
import org.springframework.data.jpa.domain.Specification;

/** Builds the JPA Specification for search, admin listing, count and the /random id pool. */
public final class QuestionSpecifications {

    private QuestionSpecifications() {
    }

    public static Specification<Question> matching(QuestionFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(filter.keyword())) {
                String like = "%" + escapeLike(filter.keyword().strip().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.like(cb.lower(root.get("questionText")), like, '\\'));
            }
            if (hasText(filter.topicId())) {
                predicates.add(cb.equal(root.get("topicId"), filter.topicId()));
            }
            if (hasText(filter.difficultyId())) {
                predicates.add(cb.equal(root.get("difficultyId"), filter.difficultyId()));
            }
            if (filter.questionType() != null) {
                predicates.add(cb.equal(root.get("questionType"), filter.questionType()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.active() != null) {
                predicates.add(cb.equal(root.get("active"), filter.active()));
            }
            if (hasText(filter.submittedById())) {
                predicates.add(cb.equal(root.get("submittedById"), filter.submittedById()));
            }
            if (filter.tagIds() != null && !filter.tagIds().isEmpty()) {
                Subquery<String> tagged = query.subquery(String.class);
                Root<QuestionTag> qt = tagged.from(QuestionTag.class);
                tagged.select(qt.get("id").get("questionId"))
                        .where(qt.get("id").get("tagId").in(filter.tagIds()));
                predicates.add(root.get("id").in(tagged));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
