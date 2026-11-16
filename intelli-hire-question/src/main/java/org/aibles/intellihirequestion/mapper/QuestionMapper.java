package org.aibles.intellihirequestion.mapper;

import java.util.List;
import org.aibles.intellihirequestion.dto.request.RubricRequest;
import org.aibles.intellihirequestion.dto.response.QuestionResponse;
import org.aibles.intellihirequestion.dto.response.RubricResponse;
import org.aibles.intellihirequestion.dto.response.TagResponse;
import org.aibles.intellihirequestion.entity.Question;
import org.aibles.intellihirequestion.entity.Rubric;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface QuestionMapper {

    @Mapping(target = "tags", source = "tags")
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
