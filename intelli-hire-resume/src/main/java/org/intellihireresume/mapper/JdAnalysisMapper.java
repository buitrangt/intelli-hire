package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.JdAnalysisResponse;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface JdAnalysisMapper {

    JdAnalysisResponse toResponse(JdAnalysis analysis);
}
