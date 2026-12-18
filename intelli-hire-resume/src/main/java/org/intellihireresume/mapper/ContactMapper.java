package org.intellihireresume.mapper;

import org.intellihireresume.dto.request.UpsertContactRequest;
import org.intellihireresume.dto.response.ContactResponse;
import org.intellihireresume.entity.ResumeContact;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ContactMapper {

    ContactResponse toResponse(ResumeContact contact);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "resumeId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void update(UpsertContactRequest request, @MappingTarget ResumeContact contact);
}