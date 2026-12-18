package org.intellihireresume.service;

import org.intellihireresume.dto.request.UpsertContactRequest;
import org.intellihireresume.dto.response.ContactResponse;

public interface ContactService {

    ContactResponse get(String userId, String resumeId);

    ContactResponse upsert(String userId, String resumeId, UpsertContactRequest request);
}
