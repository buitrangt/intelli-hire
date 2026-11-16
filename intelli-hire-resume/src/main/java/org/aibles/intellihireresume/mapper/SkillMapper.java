package org.aibles.intellihireresume.mapper;

import java.util.List;
import org.aibles.intellihireresume.dto.response.SkillResponse;
import org.aibles.intellihireresume.entity.Skill;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SkillMapper {

    SkillResponse toResponse(Skill skill);

    List<SkillResponse> toResponseList(List<Skill> skills);
}
