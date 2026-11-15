package org.aibles.intellihireresume.mapper;

import java.util.List;
import org.aibles.intellihireresume.dto.request.ExperienceRequest;
import org.aibles.intellihireresume.dto.response.ExperienceResponse;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface ExperienceMapper {

    ExperienceResponse toResponse(ResumeExperience experience);

    List<ExperienceResponse> toResponseList(List<ResumeExperience> experiences);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "resumeId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "type", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void update(ExperienceRequest request, @MappingTarget ResumeExperience experience);
}