package org.intellihireresume.mapper;

import java.util.List;
import org.intellihireresume.dto.response.SkillResponse;
import org.intellihireresume.entity.Skill;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SkillMapper {

    SkillResponse toResponse(Skill skill);

    List<SkillResponse> toResponseList(List<Skill> skills);
}
