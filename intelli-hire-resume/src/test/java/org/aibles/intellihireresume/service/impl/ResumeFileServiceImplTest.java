package org.aibles.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.entity.enums.JobType;
import org.aibles.intellihireresume.service.ParseJobService;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeFileMapper;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class ResumeFileServiceImplTest {

    private static final String USER = "u1";
    private static final String RESUME = "r1";

    @Mock ResumeRepository resumeRepository;
    @Mock ResumeFileRepository resumeFileRepository;
    @Mock ObjectStorageService storage;
    @Mock ResumeFileMapper resumeFileMapper;
    @Mock ParseJobService parseJobService;
    @InjectMocks ResumeFileServiceImpl resumeFileService;

    private void resumeIsOwned() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER))
                .thenReturn(Optional.of(Resume.builder().build()));
    }

    private MockMultipartFile file(String name, int size) {
        return new MockMultipartFile("file", name, "application/octet-stream", new byte[size]);
    }

    @Test
    void upload_resumeOfAnotherUser_throwsRes001() {
        when(resumeRepository.findByIdAndUserIdAndActiveTrue(RESUME, USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.pdf", 10)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.RES_001);
        verifyNoInteractions(storage);
    }

    @Test
    void upload_wrongExtension_throwsFile002() {
        resumeIsOwned();

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("virus.exe", 10)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_002);
        verifyNoInteractions(storage);
    }

    @Test
    void upload_emptyFile_throwsFile002() {
        resumeIsOwned();

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.pdf", 0)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_002);
    }

    @Test
    void upload_over5MB_throwsFile003() {
        resumeIsOwned();

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.pdf", 5 * 1024 * 1024 + 1)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_003);
        verifyNoInteractions(storage);
    }

    @Test
    void upload_resumeAlreadyHasFile_throwsFile004() {
        resumeIsOwned();
        when(resumeFileRepository.existsByResumeId(RESUME)).thenReturn(true);

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.pdf", 10)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_004);
        verifyNoInteractions(storage);
    }

    @Test
    void upload_valid_storesUnderResumeFolderAndSavesMetadata() {
        // 1. CHUẨN BỊ
        resumeIsOwned();
        when(storage.bucket()).thenReturn("resumes");
        when(storage.put(anyString(), any(), anyLong(), anyString())).thenReturn("etag-1");
        when(resumeFileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // 2. CHẠY: tên file có dấu cách và đuôi viết hoa
        resumeFileService.upload(USER, RESUME, file("CV của tôi.PDF", 10));

        // 3. KIỂM TRA: key nằm trong thư mục của resume, tên gốc giữ nguyên để tải về
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).put(key.capture(), any(), eq(10L), eq("application/pdf"));
        assertThat(key.getValue()).startsWith(RESUME + "/").endsWith(".pdf").doesNotContain(" ");

        ArgumentCaptor<ResumeFile> saved = ArgumentCaptor.forClass(ResumeFile.class);
        verify(resumeFileRepository).save(saved.capture());
        assertThat(saved.getValue().getOriginalName()).isEqualTo("CV của tôi.PDF");
        assertThat(saved.getValue().getFileType()).isEqualTo(FileType.PDF);
        assertThat(saved.getValue().getObjectKey()).isEqualTo(key.getValue());
        assertThat(saved.getValue().getObjectEtag()).isEqualTo("etag-1");
        // and reading the CV is queued
        verify(parseJobService).queue(RESUME, JobType.PARSE);
    }

    @Test
    void upload_parseJobAlreadyRunning_deletesUploadedObject() {
        resumeIsOwned();
        when(storage.bucket()).thenReturn("resumes");
        when(storage.put(anyString(), any(), anyLong(), anyString())).thenReturn("etag-1");
        when(resumeFileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new BaseException(ErrorCode.JOB_003)).when(parseJobService).queue(RESUME, JobType.PARSE);

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.pdf", 10)))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.JOB_003);
        verify(storage).delete(eq("resumes"), anyString());
    }

    @Test
    void upload_dbSaveFails_deletesUploadedObject() {
        resumeIsOwned();
        when(storage.bucket()).thenReturn("resumes");
        when(storage.put(anyString(), any(), anyLong(), anyString())).thenReturn("etag-1");
        when(resumeFileRepository.save(any())).thenThrow(new RuntimeException("db down"));

        assertThatThrownBy(() -> resumeFileService.upload(USER, RESUME, file("cv.docx", 10)))
                .hasMessage("db down");

        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(storage).put(key.capture(), any(), anyLong(), anyString());
        verify(storage).delete("resumes", key.getValue());
    }

    @Test
    void download_noFile_throwsFile001() {
        resumeIsOwned();
        when(resumeFileRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> resumeFileService.download(USER, RESUME))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_001);
        verifyNoInteractions(storage);
    }

    @Test
    void delete_removesRowAndObject() {
        resumeIsOwned();
        ResumeFile existing = ResumeFile.builder().resumeId(RESUME)
                .objectBucket("resumes").objectKey(RESUME + "/x.pdf").build();
        when(resumeFileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(existing));

        resumeFileService.delete(USER, RESUME);

        verify(resumeFileRepository).delete(existing);
        verify(storage).delete("resumes", RESUME + "/x.pdf");
    }
}
