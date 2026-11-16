package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.response.ResumeReviewResponse;
import org.aibles.intellihireresume.entity.ResumeReview;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResumeReviewMapper {

    ResumeReviewResponse toResponse(ResumeReview review);
}
