package org.aibles.intellihirequestion.mapper;

import java.util.List;
import org.aibles.intellihirequestion.dto.response.StudyArticleResponse;
import org.aibles.intellihirequestion.entity.StudyArticle;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface StudyArticleMapper {

    StudyArticleResponse toResponse(StudyArticle article);

    List<StudyArticleResponse> toResponses(List<StudyArticle> articles);
}
