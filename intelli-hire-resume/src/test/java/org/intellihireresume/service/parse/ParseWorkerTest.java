package org.aibles.intellihireresume.service.parse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.dto.ai.ParsedResume;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.FileType;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.service.ai.AiResumeParser;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.aibles.intellihireresume.service.github.GithubRepoReader;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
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
    @Mock GithubRepoReader githubRepoReader;
    @Mock AiResumeParser aiResumeParser;
    @Mock ParsedResumeWriter resumeWriter;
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

        verifyNoInteractions(storage, textExtractor, aiResumeParser, resumeWriter);
        verify(state, never()).succeed(anyString());
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void textFound_savesTextThenAiFillsSectionsAndSucceeds() {
        claimedJobWithFile();
        String text = "Nguyen Van A\nJava Developer";
        ParsedResume parsed = new ParsedResume(null, List.of(), List.of(), List.of(), null, null, null);
        when(textExtractor.extract(BYTES, FileType.PDF)).thenReturn(text);
        List<RepoSnapshot> repos = List.of(new RepoSnapshot("u/game", false, 1, List.of()));
        when(githubRepoReader.readLinkedRepos(text)).thenReturn(repos);
        when(aiResumeParser.parse(text, repos)).thenReturn(parsed);

        worker.process(JOB);

        InOrder order = inOrder(state, githubRepoReader, aiResumeParser, resumeWriter);
        order.verify(state).progress(JOB, 40);
        order.verify(state).saveText(JOB, text);
        order.verify(githubRepoReader).readLinkedRepos(text);
        order.verify(state).progress(JOB, 70);
        order.verify(aiResumeParser).parse(text, repos);
        order.verify(resumeWriter).write(RESUME, parsed);
        order.verify(state).succeed(JOB);
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void aiFails_textIsKeptAndJobFailsWithAiMessage() {
        claimedJobWithFile();
        when(textExtractor.extract(BYTES, FileType.PDF)).thenReturn("some cv");
        when(aiResumeParser.parse("some cv", List.of())).thenThrow(new BaseException(ErrorCode.AI_002));

        worker.process(JOB);

        verify(state).saveText(JOB, "some cv");
        verify(state).fail(JOB, ErrorCode.AI_002.getMessage());
        verifyNoInteractions(resumeWriter);
        verify(state, never()).succeed(anyString());
    }

    @Test
    void noTextInFile_failsWithScannedMessage() {
        claimedJobWithFile();
        when(textExtractor.extract(BYTES, FileType.PDF)).thenReturn("");

        worker.process(JOB);

        verify(state).fail(JOB, ParseWorker.NO_TEXT);
        verify(state, never()).succeed(anyString());
        verifyNoInteractions(aiResumeParser);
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
