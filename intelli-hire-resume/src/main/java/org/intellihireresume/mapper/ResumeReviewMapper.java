package org.intellihireresume.mapper;

import org.intellihireresume.dto.response.ResumeReviewResponse;
import org.intellihireresume.entity.ResumeReview;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ResumeReviewMapper {

    ResumeReviewResponse toResponse(ResumeReview review);
}
