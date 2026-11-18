package org.intellihireresume.mapper;

import java.util.List;
import org.intellihireresume.dto.request.EducationRequest;
import org.intellihireresume.dto.response.EducationResponse;
import org.intellihireresume.entity.ResumeEducation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface EducationMapper {

    EducationResponse toResponse(ResumeEducation education);

    List<EducationResponse> toResponseList(List<ResumeEducation> educations);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "resumeId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void update(EducationRequest request, @MappingTarget ResumeEducation education);
}
