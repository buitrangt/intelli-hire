package org.intellihirequestion.mapper;

import java.util.List;
import org.intellihirequestion.dto.request.RubricRequest;
import org.intellihirequestion.dto.response.QuestionResponse;
import org.intellihirequestion.dto.response.RubricResponse;
import org.intellihirequestion.dto.response.TagResponse;
import org.intellihirequestion.entity.Question;
import org.intellihirequestion.entity.Rubric;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mapping(target = "tags", source = "tags")
    @Mapping(target = "topicName", ignore = true)
    QuestionResponse toResponse(Question question, List<TagResponse> tags);

    RubricResponse toResponse(Rubric rubric);

    /** Copies the request onto a rubric; a null maxScore means the default 10. */
    default void apply(RubricRequest request, Rubric rubric) {
        rubric.setCriteria(request.getCriteria().strip());
        rubric.setKeywords(request.getKeywords());
        rubric.setCommonMistakes(request.getCommonMistakes());
        rubric.setHints(request.getHints());
        rubric.setExampleAnswer(request.getExampleAnswer());
        rubric.setMaxScore(request.getMaxScore() == null ? Rubric.DEFAULT_MAX_SCORE : request.getMaxScore());
    }
}
