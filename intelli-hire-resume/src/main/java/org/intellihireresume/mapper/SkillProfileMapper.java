package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.SkillProfileResponse;
import org.aibles.intellihireresume.entity.ResumeSkillProfile;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SkillProfileMapper {

    SkillProfileResponse toResponse(ResumeSkillProfile profile);
}
