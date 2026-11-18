package org.intellihireresume.mapper;

import org.intellihireresume.dto.response.SkillProfileResponse;
import org.intellihireresume.entity.ResumeSkillProfile;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SkillProfileMapper {

    SkillProfileResponse toResponse(ResumeSkillProfile profile);
}
