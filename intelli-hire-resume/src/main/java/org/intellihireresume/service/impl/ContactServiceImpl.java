package org.intellihireresume.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihireresume.dto.request.UpsertContactRequest;
import org.intellihireresume.dto.response.ContactResponse;
import org.intellihireresume.entity.ResumeContact;
import org.intellihireresume.exception.BaseException;
import org.intellihireresume.exception.ErrorCode;
import org.intellihireresume.mapper.ContactMapper;
import org.intellihireresume.repository.ResumeContactRepository;
import org.intellihireresume.repository.ResumeRepository;
import org.intellihireresume.service.ContactService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContactServiceImpl implements ContactService {

    private final ResumeRepository resumeRepository;
    private final ResumeContactRepository contactRepository;
    private final ContactMapper contactMapper;

    @Override
    @Transactional(readOnly = true)
    public ContactResponse get(String userId, String resumeId) {
        ensureOwned(userId, resumeId);
        return contactRepository.findByResumeId(resumeId)
                .map(contactMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.CON_001));
    }

    @Override
    @Transactional
    public ContactResponse upsert(String userId, String resumeId, UpsertContactRequest request) {
        ensureOwned(userId, resumeId);
        ResumeContact contact = contactRepository.findByResumeId(resumeId)
                .orElseGet(() -> ResumeContact.builder().resumeId(resumeId).build());
        contactMapper.update(request, contact);
        ResumeContact saved = contactRepository.save(contact);
        log.info("Saved contact for resume {}", resumeId);
        return contactMapper.toResponse(saved);
    }

    private void ensureOwned(String userId, String resumeId) {
        if (resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId).isEmpty()) {
            throw new BaseException(ErrorCode.RES_001);
        }
    }
}
