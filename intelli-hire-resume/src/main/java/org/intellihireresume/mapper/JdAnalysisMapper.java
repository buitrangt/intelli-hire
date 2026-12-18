package org.intellihireresume.mapper;

import org.intellihireresume.dto.response.JdAnalysisResponse;
import org.intellihireresume.entity.JdAnalysis;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface JdAnalysisMapper {

    JdAnalysisResponse toResponse(JdAnalysis analysis);
}
