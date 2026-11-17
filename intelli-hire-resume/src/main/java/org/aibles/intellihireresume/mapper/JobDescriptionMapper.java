package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.JobDescriptionResponse;
import org.aibles.intellihireresume.entity.JobDescription;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface JobDescriptionMapper {

    JobDescriptionResponse toResponse(JobDescription jd);

    /** For the list: the full text can be 30k characters, so it is left out. */
    @Mapping(target = "rawText", ignore = true)
    JobDescriptionResponse toSummary(JobDescription jd);
}
