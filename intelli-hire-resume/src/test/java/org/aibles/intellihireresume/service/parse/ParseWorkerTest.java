package org.aibles.intellihireresume.service.parse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ParseWorkerTest {

    private static final String JOB = "j1";
    private static final String RESUME = "r1";
    private static final byte[] BYTES = {1, 2, 3};

    @Mock ParseJobStateService state;
    @Mock ResumeParseJobRepository jobRepository;
    @Mock ResumeFileRepository resumeFileRepository;
    @Mock ObjectStorageService storage;
    @Mock TextExtractor textExtractor;
    @InjectMocks ParseWorker worker;

    private void claimedJobWithFile() {
        when(state.claim(JOB)).thenReturn(true);
        when(jobRepository.findById(JOB)).thenReturn(Optional.of(ResumeParseJob.builder().resumeId(RESUME).build()));
        when(resumeFileRepository.findByResumeId(RESUME)).thenReturn(Optional.of(ResumeFile.builder()
                .resumeId(RESUME).fileType(FileType.PDF).objectBucket("resumes").objectKey("r1/a.pdf").build()));
        when(storage.get("resumes", "r1/a.pdf")).thenReturn(BYTES);
    }

    @Test
    void notClaimed_doesNothing() {
        when(state.claim(JOB)).thenReturn(false);

        worker.process(JOB);

        verifyNoInteractions(storage, textExtractor);
        verify(state, never()).succeed(anyString(), anyString());
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void textFound_savesItAndSucceeds() {
        claimedJobWithFile();
        when(textExtractor.extract(BYTES, FileType.PDF)).thenReturn("Nguyen Van A\nJava Developer");

        worker.process(JOB);

        verify(state).progress(JOB, 40);
        verify(state).succeed(JOB, "Nguyen Van A\nJava Developer");
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void noTextInFile_failsWithScannedMessage() {
        claimedJobWithFile();
        when(textExtractor.extract(BYTES, FileType.PDF)).thenReturn("");

        worker.process(JOB);

        verify(state).fail(JOB, ParseWorker.NO_TEXT);
        verify(state, never()).succeed(anyString(), anyString());
    }

    @Test
    void fileDeletedMeanwhile_fails() {
        when(state.claim(JOB)).thenReturn(true);
        when(jobRepository.findById(JOB)).thenReturn(Optional.of(ResumeParseJob.builder().resumeId(RESUME).build()));
        when(resumeFileRepository.findByResumeId(RESUME)).thenReturn(Optional.empty());

        worker.process(JOB);

        verify(state).fail(JOB, ParseWorker.NO_FILE);
        verifyNoInteractions(storage);
    }

    @Test
    void corruptFile_failsWithErrorCodeMessage() {
        claimedJobWithFile();
        when(textExtractor.extract(BYTES, FileType.PDF)).thenThrow(new BaseException(ErrorCode.FILE_006));

        worker.process(JOB);

        verify(state).fail(JOB, ErrorCode.FILE_006.getMessage());
    }

    @Test
    void unexpectedCrash_stillMarksJobFailed() {
        claimedJobWithFile();
        when(textExtractor.extract(any(), any())).thenThrow(new IllegalArgumentException("boom"));

        worker.process(JOB);

        verify(state).fail(JOB, "Unexpected error: IllegalArgumentException");
    }
}
