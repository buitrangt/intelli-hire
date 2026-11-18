package org.aibles.intellihireresume.service.parse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.AsyncConfig;
import java.util.List;
import org.aibles.intellihireresume.dto.ai.ParsedResume;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.entity.ResumeFile;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.repository.ResumeFileRepository;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.aibles.intellihireresume.service.ai.AiResumeParser;
import org.aibles.intellihireresume.service.extract.TextExtractor;
import org.aibles.intellihireresume.service.github.GithubRepoReader;
import org.aibles.intellihireresume.service.storage.ObjectStorageService;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Runs one parse job on a worker thread:
 * claim -> download from MinIO -> extract text -> save it -> read linked GitHub repos -> AI reads both
 * -> write the sections -> succeed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ParseWorker {

    static final String NO_FILE = "The CV file no longer exists";
    static final String NO_TEXT = "No text found in the file; a scanned image CV cannot be read yet";

    private final ParseJobStateService state;
    private final ResumeParseJobRepository jobRepository;
    private final ResumeFileRepository resumeFileRepository;
    private final ObjectStorageService storage;
    private final TextExtractor textExtractor;
    private final GithubRepoReader githubRepoReader;
    private final AiResumeParser aiResumeParser;
    private final ParsedResumeWriter resumeWriter;

    @Async(AsyncConfig.WORKER_POOL)
    public void process(String jobId) {
        if (!state.claim(jobId)) {
            log.debug("Parse job {} skipped: canceled, finished or taken by another worker", jobId);
            return;
        }
        long start = System.currentTimeMillis();
        try {
            String resumeId = jobRepository.findById(jobId).orElseThrow().getResumeId();
            ResumeFile file = resumeFileRepository.findByResumeId(resumeId)
                    .orElseThrow(() -> new ParseFailure(NO_FILE));

            byte[] content = storage.get(file.getObjectBucket(), file.getObjectKey());
            state.progress(jobId, 40);

            String text = textExtractor.extract(content, file.getFileType());
            if (text.isBlank()) {
                throw new ParseFailure(NO_TEXT);
            }
            state.saveText(jobId, text);

            List<RepoSnapshot> repos = githubRepoReader.readLinkedRepos(text);
            state.progress(jobId, 70);

            ParsedResume parsed = aiResumeParser.parse(text, repos);
            resumeWriter.write(resumeId, parsed);
            state.succeed(jobId);
            log.info("Parse job {} succeeded in {} ms ({} chars, {} GitHub repos)", jobId,
                    System.currentTimeMillis() - start, text.length(), repos.size());
        } catch (ParseFailure e) {
            failQuietly(jobId, e.getMessage());
        } catch (BaseException e) {
            failQuietly(jobId, e.getErrorCode().getMessage());
        } catch (RuntimeException e) {
            log.error("Parse job {} crashed", jobId, e);
            failQuietly(jobId, "Unexpected error: " + e.getClass().getSimpleName());
        }
    }

    private void failQuietly(String jobId, String reason) {
        log.warn("Parse job {} failed: {}", jobId, reason);
        try {
            state.fail(jobId, reason);
        } catch (RuntimeException e) {
            // Left RUNNING; ParseJobScheduler.recover() fails it after the timeout.
            log.error("Could not mark parse job {} as failed", jobId, e);
        }
    }

    /** An expected reason to stop (missing file, no text), not a bug. */
    static class ParseFailure extends RuntimeException {
        ParseFailure(String message) {
            super(message);
        }
    }
}
