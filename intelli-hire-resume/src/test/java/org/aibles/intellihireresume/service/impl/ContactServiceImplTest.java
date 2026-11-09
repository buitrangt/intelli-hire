package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.aibles.intellihireresume.dto.request.UpsertContactRequest;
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

    private void resumeOwned(boolean owned) {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(owned ? Optional.of(new Resume()) : Optional.empty());
    }

    @Test
    void get_resumeOfAnotherUser_throwsRes001() {
        resumeOwned(false);

        assertThatThrownBy(() -> contactService.get(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
    }

    @Test
    void get_noContactYet_throwsCon001() {
        resumeOwned(true);
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contactService.get(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CON_001);
    }

    @Test
    void upsert_noContactYet_createsWithResumeId() {
        resumeOwned(true);
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());
        when(contactRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        contactService.upsert(USER, RESUME, new UpsertContactRequest());

        ArgumentCaptor<ResumeContact> captor = ArgumentCaptor.forClass(ResumeContact.class);
        verify(contactRepository).save(captor.capture());
        assertThat(captor.getValue().getResumeId()).isEqualTo(RESUME);
    }

    @Test
    void upsert_existingContact_updatesSameRow() {
        resumeOwned(true);
        ResumeContact existing = ResumeContact.builder().id("c1").resumeId(RESUME).build();
        when(contactRepository.findByResumeId(RESUME)).thenReturn(Optional.of(existing));
        when(contactRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        UpsertContactRequest request = new UpsertContactRequest();

        contactService.upsert(USER, RESUME, request);

        verify(contactMapper).update(request, existing);
        verify(contactRepository).save(existing);
    }

    @Test
    void upsert_resumeOfAnotherUser_doesNotSave() {
        resumeOwned(false);

        assertThatThrownBy(() -> contactService.upsert(USER, RESUME, new UpsertContactRequest()))
                .isInstanceOf(BaseException.class);
        verify(contactRepository, never()).save(any());
    }
}
