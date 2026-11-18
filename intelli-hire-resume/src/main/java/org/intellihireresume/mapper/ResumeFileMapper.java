package org.intellihireresume.mapper;

import org.intellihireresume.dto.response.ResumeFileResponse;
import org.intellihireresume.entity.ResumeFile;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResumeFileMapper {

    ResumeFileResponse toResponse(ResumeFile file);
}
