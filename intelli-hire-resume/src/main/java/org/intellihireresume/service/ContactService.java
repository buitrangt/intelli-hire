package org.aibles.intellihireresume.service;

import org.aibles.intellihireresume.dto.request.UpsertContactRequest;
import org.aibles.intellihireresume.dto.response.ContactResponse;

public interface ContactService {

    ContactResponse get(String userId, String resumeId);

    ContactResponse upsert(String userId, String resumeId, UpsertContactRequest request);
}
