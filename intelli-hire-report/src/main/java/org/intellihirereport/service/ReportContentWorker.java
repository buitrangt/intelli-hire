package org.intellihirereport.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihirereport.entity.InterviewReport;
import org.intellihirereport.entity.enums.ReportGenerationStatus;
import org.intellihirereport.mapper.ReportMapper;
import org.intellihirereport.repository.InterviewReportRepository;
import org.intellihirereport.repository.QuestionScoreRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import static org.intellihirereport.entity.enums.ReportGenerationStatus.*;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "report.ai.worker-enabled", matchIfMissing = true, havingValue = "true")
public class ReportContentWorker {
    private static final int MAX_ATTEMPTS = 3;
    private final InterviewReportRepository reports;
    private final QuestionScoreRepository questions;
    private final ReportContentGenerator generator;
    private final ReportContentQueue queue;
    private final ReportMapper mapper;
    private final TransactionTemplate transactions;

    @Scheduled(fixedDelayString = "${report.ai.poll-ms:2000}")
    public void processNext() {
        Job job = transactions.execute(transaction -> claim());
        if (job == null) {
            return;
        }
        ReportContentGenerator.Content content;
        try {
            content = generator.generate(job.evidence());
        } catch (Exception e) {
            log.warn("Report content generation failed for report {} ({})", job.reportId(), e.getClass().getSimpleName());
            transactions.executeWithoutResult(transaction -> finish(job, null));
            return;
        }
        transactions.executeWithoutResult(transaction -> finish(job, content));
    }

    private Job claim() {
        Instant now = Instant.now();
        InterviewReport report = reports.findDueGeneration(now).orElse(null);
        if (report == null) {
            return null;
        }
        if (!generator.isConfigured() || report.getGenerationAttempts() >= MAX_ATTEMPTS) {
            settle(report, FAILED);
            queue.invalidateAfterCommit(report);
            return null;
        }
        report.setGenerationStatus(RUNNING);
        report.setGenerationAttempts(report.getGenerationAttempts() + 1);
        report.setGenerationToken(UUID.randomUUID().toString());
        report.setGenerationDueAt(now.plusSeconds(120));
        queue.invalidateAfterCommit(report);
        var evidence = questions.findByReportId(report.getId()).stream().limit(25)
                .map(q -> new ReportContentGenerator.QuestionEvidence(limit(q.getSkillName(), 120),
                        limit(q.getQuestionText(), 500), q.getScore(), q.getMaxScore(), limit(q.getFeedback(), 500)))
                .toList();
        return new Job(report.getId(), report.getGenerationToken(),
                new ReportContentGenerator.Evidence(limit(report.getTopic(), 200),
                        report.getTotalScore(), report.getMaxScore(), evidence));
    }

    private void finish(Job job, ReportContentGenerator.Content content) {
        InterviewReport report = reports.findForUpdate(job.reportId()).orElse(null);
        if (report == null || !Objects.equals(report.getGenerationToken(), job.token())) {
            return;
        }
        if (content != null) {
            report.setSummary(content.summary());
            report.setRoadmapJson(mapper.toJsonString(content.roadmap()));
            settle(report, COMPLETED);
        } else if (report.getGenerationAttempts() >= MAX_ATTEMPTS) {
            settle(report, FAILED);
        } else {
            report.setGenerationStatus(PENDING);
            report.setGenerationToken(null);
            report.setGenerationDueAt(Instant.now().plusSeconds(5L * report.getGenerationAttempts()));
        }
        queue.invalidateAfterCommit(report);
    }

    private void settle(InterviewReport report, ReportGenerationStatus status) {
        report.setGenerationStatus(status);
        report.setGenerationToken(null);
        report.setGenerationDueAt(null);
    }

    private String limit(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max);
    }

    private record Job(String reportId, String token, ReportContentGenerator.Evidence evidence) {}
}
