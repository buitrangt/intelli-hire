package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.aibles.intellihireresume.dto.request.UpsertContactRequest;
import org.aibles.intellihireresume.dto.response.ContactResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeContact;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ContactMapper;
import org.aibles.intellihireresume.repository.ResumeContactRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContactServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeContactRepository contactRepository;
    @Mock ContactMapper contactMapper;
    @InjectMocks ContactServiceImpl contactService;

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private void resumeIsNotOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.empty());
    }

    @Test
    void get_resumeOfAnotherUser_throwsRes001() {
        resumeIsNotOwned();

        assertThatThrownBy(() -> contactService.get(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(contactRepository, never()).findByResumeId(any());
    }

    @Test
    void get_noContactYet_throwsCon001() {
        resumeIsOwned();
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.get(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CON_001);
    }

    @Test
    void upsert_noContactYet_createsWithResumeId() {
        // 1. CHUẨN BỊ
        resumeIsOwned();
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());
        when(contactRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(contactMapper.toResponse(any())).thenReturn(ContactResponse.builder().build());

        // 2. CHẠY
        contactService.upsert(USER, RESUME, new UpsertContactRequest());

        // 3. KIỂM TRA: object được lưu phải gắn đúng resumeId
        ArgumentCaptor<ResumeContact> captor = ArgumentCaptor.forClass(ResumeContact.class);
        verify(contactRepository).save(captor.capture());
        assertThat(captor.getValue().getResumeId()).isEqualTo(RESUME);
    }

    @Test
    void upsert_resumeOfAnotherUser_doesNotSave() {
        resumeIsNotOwned();

        assertThatThrownBy(() -> contactService.upsert(USER, RESUME, new UpsertContactRequest()))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(contactRepository, never()).save(any());
    }
}
