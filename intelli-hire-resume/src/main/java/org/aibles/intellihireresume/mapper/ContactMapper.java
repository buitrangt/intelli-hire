package org.aibles.intellihireresume.mapper;

import org.aibles.intellihireresume.dto.request.UpsertContactRequest;
import org.aibles.intellihireresume.dto.response.ContactResponse;
import org.aibles.intellihireresume.entity.ResumeContact;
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
