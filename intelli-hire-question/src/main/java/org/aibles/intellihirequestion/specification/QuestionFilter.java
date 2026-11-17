package org.aibles.intellihirequestion.specification;

import java.util.List;
import lombok.Builder;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/**
 * Every field is optional; null means "no filter".
 *
 * @param tagIds a question matches when it has ANY of these tags
 */
@Builder(toBuilder = true)
public record QuestionFilter(String keyword, String topicId, String difficultyId, QuestionType questionType,
                             List<String> tagIds, QuestionStatus status, Boolean active, String submittedById) {
}
