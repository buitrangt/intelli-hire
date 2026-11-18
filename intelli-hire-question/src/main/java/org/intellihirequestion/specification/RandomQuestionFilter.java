package org.aibles.intellihirequestion.specification;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.aibles.intellihirequestion.entity.enums.QuestionStatus;
import org.aibles.intellihirequestion.entity.enums.QuestionType;

/**
 * Filters of GET /v1/questions/random that select the candidate pool (excludeIds and count are applied after
 * the pool is read, so they are not part of the cache key).
 */
public record RandomQuestionFilter(String topicId, String difficultyId, QuestionType type, List<String> tagIds) {

    /** Stable Redis key suffix: questions:random:{cacheKey}. Tag order does not matter. */
    public String cacheKey() {
        String tags = tagIds == null ? "" : tagIds.stream().filter(Objects::nonNull).map(String::strip)
                .filter(t -> !t.isEmpty()).distinct().sorted().collect(Collectors.joining(","));
        return "t=" + nullToEmpty(topicId) + "|d=" + nullToEmpty(difficultyId)
                + "|type=" + (type == null ? "" : type.getValue()) + "|tags=" + tags;
    }

    /** Only APPROVED, active questions may ever reach an interview. */
    public QuestionFilter toQuestionFilter() {
        return QuestionFilter.builder()
                .topicId(topicId)
                .difficultyId(difficultyId)
                .questionType(type)
                .tagIds(tagIds)
                .status(QuestionStatus.APPROVED)
                .active(true)
                .build();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value.strip();
    }
}
