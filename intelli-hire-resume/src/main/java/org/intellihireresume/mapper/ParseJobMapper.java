package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.ParseJobResponse;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ParseJobMapper {

    ParseJobResponse toResponse(ResumeParseJob job);
}
