package org.aibles.intellihireresume.mapper;

import java.util.List;
import org.aibles.intellihireresume.dto.request.ResumeSkillRequest;
import org.aibles.intellihireresume.dto.response.ResumeSkillResponse;
import org.aibles.intellihireresume.entity.ResumeSkill;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ResumeSkillMapper {

    @Mapping(target = "skillId", source = "skill.id")
    @Mapping(target = "skillName", source = "skill.name")
    @Mapping(target = "skillType", source = "skill.type")
    ResumeSkillResponse toResponse(ResumeSkill resumeSkill);

    List<ResumeSkillResponse> toResponseList(List<ResumeSkill> resumeSkills);

    /** The service sets {@code skill} itself after checking the skill exists. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "resumeId", ignore = true)
    @Mapping(target = "skill", ignore = true)
    @Mapping(target = "confidenceScore", ignore = true)
    @Mapping(target = "evidenceText", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void update(ResumeSkillRequest request, @MappingTarget ResumeSkill resumeSkill);
}
