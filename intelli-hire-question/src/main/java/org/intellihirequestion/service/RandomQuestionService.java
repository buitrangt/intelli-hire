package org.intellihirequestion.service;

import java.util.List;
import org.intellihirequestion.dto.response.RandomQuestionResponse;
import org.intellihirequestion.specification.RandomQuestionFilter;

public interface RandomQuestionService {

    /** {@code count} distinct APPROVED, active questions not in {@code excludeIds}; QUE_005 when fewer exist. */
    List<RandomQuestionResponse> pick(RandomQuestionFilter filter, int count, List<String> excludeIds);
}
