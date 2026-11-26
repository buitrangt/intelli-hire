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
import java.util.List;
import java.util.Optional;
import org.intellihireresume.entity.ResumeFile;
import org.intellihireresume.entity.ResumeParseJob;
import org.intellihireresume.entity.enums.JobStatus;
import org.intellihireresume.repository.ResumeFileRepository;
import org.intellihireresume.repository.ResumeParseJobRepository;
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
    @Mock ResumeFileRepository fileRepository;
    @Mock ResumeParseJobRepository parseJobRepository;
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

    @Test
    void create_newCv_isShownAsNoFile() {
        Resume entity = Resume.builder().title("CV Java").build();
        entity.setId("r1");
        when(resumeMapper.toEntity(any())).thenReturn(entity);
        when(resumeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(resumeMapper.toResponse(any())).thenAnswer(inv -> ResumeResponse.builder().status("UPLOADED").build());

        assertThat(resumeService.create(USER, createReq("CV Java")).getStatus()).isEqualTo("NO_FILE");
    }

    @Test
    void list_derivesEachStatusFromFileAndJob_inTwoQueries() {
        Resume noFile = resume("r1");
        Resume parsed = resume("r2");
        Resume failed = resume("r3");
        when(resumeRepository.findByUserIdAndActiveTrue(USER)).thenReturn(List.of(noFile, parsed, failed));
        when(fileRepository.findByResumeIdIn(List.of("r1", "r2", "r3")))
                .thenReturn(List.of(file("r2"), file("r3")));
        when(parseJobRepository.findByResumeIdIn(List.of("r1", "r2", "r3")))
                .thenReturn(List.of(job("r2", JobStatus.SUCCEEDED), job("r3", JobStatus.FAILED)));
        when(resumeMapper.toResponse(any())).thenAnswer(inv -> ResumeResponse.builder()
                .id(((Resume) inv.getArgument(0)).getId()).status("UPLOADED").build());

        List<ResumeResponse> result = resumeService.list(USER);

        assertThat(result).extracting(ResumeResponse::getStatus).containsExactly("NO_FILE", "COMPLETED", "FAILED");
        verify(fileRepository, never()).existsByResumeId(any());
        verify(parseJobRepository, never()).findByResumeId(any());
    }

    @Test
    void get_uploadedButNeverParsed_isUploaded() {
        Resume cv = resume("r1");
        when(resumeRepository.findByIdAndUserIdAndActiveTrue("r1", USER)).thenReturn(Optional.of(cv));
        when(fileRepository.existsByResumeId("r1")).thenReturn(true);
        when(parseJobRepository.findByResumeId("r1")).thenReturn(Optional.empty());
        when(resumeMapper.toResponse(cv)).thenReturn(ResumeResponse.builder().status("UPLOADED").build());

        assertThat(resumeService.get(USER, "r1").getStatus()).isEqualTo("UPLOADED");
    }

    private static Resume resume(String id) {
        Resume r = Resume.builder().title(id).userId(USER).build();
        r.setId(id);
        return r;
    }

    private static ResumeFile file(String resumeId) {
        ResumeFile f = new ResumeFile();
        f.setResumeId(resumeId);
        return f;
    }

    private static ResumeParseJob job(String resumeId, JobStatus status) {
        ResumeParseJob j = new ResumeParseJob();
        j.setResumeId(resumeId);
        j.setStatus(status);
        return j;
    }
}
