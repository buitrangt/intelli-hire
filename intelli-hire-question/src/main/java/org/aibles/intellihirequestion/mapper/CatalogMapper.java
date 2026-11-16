package org.aibles.intellihirequestion.mapper;

import java.util.List;
import org.aibles.intellihirequestion.dto.response.DifficultyResponse;
import org.aibles.intellihirequestion.dto.response.TagResponse;
import org.aibles.intellihirequestion.dto.response.TopicResponse;
import org.aibles.intellihirequestion.entity.DifficultyLevel;
import org.aibles.intellihirequestion.entity.Tag;
import org.aibles.intellihirequestion.entity.Topic;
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
