package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.aibles.intellihireresume.dto.request.EducationRequest;
import org.aibles.intellihireresume.dto.response.EducationResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeEducation;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.EducationMapper;
import org.aibles.intellihireresume.repository.ResumeEducationRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EducationServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";
    private static final String EDU = "ed1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeEducationRepository educationRepository;
    @Mock EducationMapper educationMapper;
    @InjectMocks EducationServiceImpl educationService;

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private EducationRequest request(Integer startYear, Integer endYear) {
        EducationRequest r = new EducationRequest();
        r.setSchool("PTIT");
        r.setDegree("Bachelor");
        r.setField("Computer Science");
        r.setStartYear(startYear);
        r.setEndYear(endYear);
        return r;
    }

    @Test
    void list_resumeOfAnotherUser_throwsRes001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> educationService.list(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verify(educationRepository, never()).findByResumeIdOrderByStartYearDesc(any());
    }

    @Test
    void create_endYearBeforeStartYear_throwsEdu002() {
        resumeIsOwned();
        EducationRequest req = request(2020, 2018);

        assertThatThrownBy(() -> educationService.create(USER, RESUME, req))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EDU_002);
        verify(educationRepository, never()).save(any());
    }

    @Test
    void create_valid_savesWithResumeId() {
        // 1. CHUẨN BỊ
        resumeIsOwned();
        when(educationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(educationMapper.toResponse(any())).thenReturn(EducationResponse.builder().build());

        // 2. CHẠY: endYear để trống (đang học) vẫn hợp lệ
        educationService.create(USER, RESUME, request(2020, null));

        // 3. KIỂM TRA: education được lưu phải gắn đúng resumeId trên URL
        ArgumentCaptor<ResumeEducation> captor = ArgumentCaptor.forClass(ResumeEducation.class);
        verify(educationRepository).save(captor.capture());
        assertThat(captor.getValue().getResumeId()).isEqualTo(RESUME);
    }

    @Test
    void update_educationNotInResume_throwsEdu001() {
        resumeIsOwned();
        when(educationRepository.findByIdAndResumeId(EDU, RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> educationService.update(USER, RESUME, EDU, request(2020, 2024)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EDU_001);
        verify(educationRepository, never()).save(any());
    }

    @Test
    void delete_educationNotInResume_throwsEdu001() {
        resumeIsOwned();
        when(educationRepository.findByIdAndResumeId(EDU, RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> educationService.delete(USER, RESUME, EDU))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EDU_001);
        verify(educationRepository, never()).delete(any());
    }
}
