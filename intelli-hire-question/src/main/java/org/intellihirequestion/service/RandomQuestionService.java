package org.aibles.intellihirequestion.service;

import java.util.List;
import org.aibles.intellihirequestion.dto.response.RandomQuestionResponse;
import org.aibles.intellihirequestion.specification.RandomQuestionFilter;

public interface RandomQuestionService {

    /** {@code count} distinct APPROVED, active questions not in {@code excludeIds}; QUE_005 when fewer exist. */
    List<RandomQuestionResponse> pick(RandomQuestionFilter filter, int count, List<String> excludeIds);
}
