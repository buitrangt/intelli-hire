package org.intellihirequestion.mapper;

import java.util.List;
import org.intellihirequestion.dto.response.DifficultyResponse;
import org.intellihirequestion.dto.response.TagResponse;
import org.intellihirequestion.dto.response.TopicResponse;
import org.intellihirequestion.entity.DifficultyLevel;
import org.intellihirequestion.entity.Tag;
import org.intellihirequestion.entity.Topic;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CatalogMapper {

    DifficultyResponse toResponse(DifficultyLevel difficulty);

    List<DifficultyResponse> toDifficultyResponses(List<DifficultyLevel> difficulties);

    TopicResponse toResponse(Topic topic);

    List<TopicResponse> toTopicResponses(List<Topic> topics);

    TagResponse toResponse(Tag tag);

    List<TagResponse> toTagResponses(List<Tag> tags);
}
