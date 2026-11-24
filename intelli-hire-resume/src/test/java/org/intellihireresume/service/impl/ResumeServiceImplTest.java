package org.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.intellihireresume.dto.request.CreateResumeRequest;
import org.intellihireresume.dto.request.UpdateResumeRequest;
import org.intellihireresume.dto.response.ResumeResponse;
import org.intellihireresume.entity.Resume;
import org.intellihireresume.exception.BaseException;
import org.intellihireresume.exception.ErrorCode;
import org.intellihireresume.mapper.ResumeMapper;
import org.intellihireresume.repository.ResumeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ResumeServiceImplTest {

    private static final String USER = "u1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeMapper resumeMapper;
    @InjectMocks ResumeServiceImpl resumeService;

    private CreateResumeRequest createReq(String title) {
        CreateResumeRequest r = new CreateResumeRequest();
        r.setTitle(title);
        return r;
    }

    @Test
    void create_duplicateTitle_throwsRes002() {
        when(resumeRepository.existsByUserIdAndTitleAndActiveTrue(USER, "CV Java")).thenReturn(true);

        assertThatThrownBy(() -> resumeService.create(USER, createReq("CV Java")))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_002);
        verify(resumeRepository, never()).save(any());
    }

    @Test
    void create_newTitle_savesWithUserId() {
        // 1. CHUẨN BỊ
        Resume entity = Resume.builder().title("CV Java").build();
        when(resumeRepository.existsByUserIdAndTitleAndActiveTrue(USER, "CV Java")).thenReturn(false);
        when(resumeMapper.toEntity(any())).thenReturn(entity);
        when(resumeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeMapper.toResponse(any())).thenReturn(mock(ResumeResponse.class));

        // 2. CHẠY
        resumeService.create(USER, createReq("CV Java"));

        // 3. KIỂM TRA
        ArgumentCaptor<Resume> captor = ArgumentCaptor.forClass(Resume.class);
        verify(resumeRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER);
    }
}
