package org.intellihireresume.mapper;

import org.intellihireresume.dto.response.ParseJobResponse;
import org.intellihireresume.entity.ResumeParseJob;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ParseJobMapper {

    ParseJobResponse toResponse(ResumeParseJob job);
}
