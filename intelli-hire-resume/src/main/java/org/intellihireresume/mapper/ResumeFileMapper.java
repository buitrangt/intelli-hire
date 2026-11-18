package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.ResumeFileResponse;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResumeFileMapper {

    ResumeFileResponse toResponse(ResumeFile file);
}
