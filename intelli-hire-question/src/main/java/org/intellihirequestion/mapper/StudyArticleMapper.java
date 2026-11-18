package org.intellihirequestion.mapper;

import java.util.List;
import org.intellihirequestion.dto.response.StudyArticleResponse;
import org.intellihirequestion.entity.StudyArticle;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface StudyArticleMapper {

    StudyArticleResponse toResponse(StudyArticle article);

    List<StudyArticleResponse> toResponses(List<StudyArticle> articles);
}
