package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import org.aibles.intellihireresume.dto.request.ExperienceRequest;
import org.aibles.intellihireresume.dto.response.ExperienceResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeExperience;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ExperienceMapper;
import org.aibles.intellihireresume.repository.ResumeExperienceRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ExperienceServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final String EXP = "e1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeExperienceRepository experienceRepository;
    @Mock ExperienceMapper experienceMapper;
    @InjectMocks ExperienceServiceImpl experienceService;

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private ExperienceRequest request(LocalDate start, LocalDate end, boolean current) {
        ExperienceRequest r = new ExperienceRequest();
        r.setCompany("FPT Software");
        r.setTitle("Java Developer");
        r.setStartDate(start);
        r.setEndDate(end);
        r.setCurrent(current);
        return r;
    }

    @Test
    void list_resumeOfAnotherUser_throwsRes001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> experienceService.list(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(experienceRepository, never()).findByResumeIdOrderByStartDateDesc(any());
    }

    @Test
    void create_endDateWhileCurrent_throwsExp002() {
        resumeIsOwned();
        ExperienceRequest req = request(LocalDate.of(2024, 3, 1), LocalDate.of(2024, 12, 31), true);

        assertThatThrownBy(() -> experienceService.create(USER, RESUME, req))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXP_002);
        verify(experienceRepository, never()).save(any());
    }

    @Test
    void create_endBeforeStart_throwsExp002() {
        resumeIsOwned();
        ExperienceRequest req = request(LocalDate.of(2024, 3, 1), LocalDate.of(2023, 1, 1), false);

        assertThatThrownBy(() -> experienceService.create(USER, RESUME, req))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXP_002);
        verify(experienceRepository, never()).save(any());
    }

    @Test
    void create_valid_savesWithResumeId() {
        // 1. CHUẨN BỊ
        resumeIsOwned();
        when(experienceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(experienceMapper.toResponse(any())).thenReturn(ExperienceResponse.builder().build());

        // 2. CHẠY
        experienceService.create(USER, RESUME, request(LocalDate.of(2024, 3, 1), null, true));

        // 3. KIỂM TRA: experience được lưu phải gắn đúng resumeId trên URL
        ArgumentCaptor<ResumeExperience> captor = ArgumentCaptor.forClass(ResumeExperience.class);
        verify(experienceRepository).save(captor.capture());
        assertThat(captor.getValue().getResumeId()).isEqualTo(RESUME);
    }

    @Test
    void update_experienceNotInResume_throwsExp001() {
        resumeIsOwned();
        when(experienceRepository.findByIdAndResumeId(EXP, RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> experienceService.update(USER, RESUME, EXP,
                request(LocalDate.of(2024, 3, 1), null, true)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXP_001);
        verify(experienceRepository, never()).save(any());
    }

    @Test
    void delete_experienceNotInResume_throwsExp001() {
        resumeIsOwned();
        when(experienceRepository.findByIdAndResumeId(EXP, RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> experienceService.delete(USER, RESUME, EXP))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EXP_001);
        verify(experienceRepository, never()).delete(any());
    }
}