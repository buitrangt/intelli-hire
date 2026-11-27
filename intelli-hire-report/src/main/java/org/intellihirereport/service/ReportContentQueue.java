package org.intellihirereport.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.intellihirereport.entity.InterviewReport;
import org.intellihirereport.exception.ErrorCode;
import org.intellihirereport.exception.ForbiddenException;
import org.intellihirereport.exception.NotFoundException;
import org.intellihirereport.repository.InterviewReportRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Objects;

import static org.intellihirereport.entity.enums.ReportGenerationStatus.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportContentQueue {
    private final InterviewReportRepository reports;
    private final ObjectProvider<CacheManager> cacheManagers;

    @Transactional
    public void regenerate(String id, Long accountId) {
        if (accountId == null) {
            throw new ForbiddenException(ErrorCode.RPT_007);
        }
        InterviewReport report = reports.findForUpdate(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.RPT_001));
        if (!Objects.equals(accountId, report.getUserId())) {
            throw new ForbiddenException(ErrorCode.RPT_007);
        }
        if (report.getGenerationStatus() != PENDING && report.getGenerationStatus() != RUNNING) {
            enqueue(report);
        }
    }

    public void enqueue(InterviewReport report) {
        report.setGenerationStatus(PENDING);
        report.setGenerationAttempts(0);
        report.setGenerationDueAt(Instant.now());
        report.setGenerationToken(null);
        invalidateAfterCommit(report);
    }

    void invalidateAfterCommit(InterviewReport report) {
        String id = report.getId();
        String sessionId = report.getSessionId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                evict("report", id);
                evict("report_session", sessionId);
            }
        });
    }

    private void evict(String name, String key) {
        try {
            var manager = cacheManagers.getIfAvailable();
            var cache = manager == null ? null : manager.getCache(name);
            if (cache != null) {
                cache.evict(key);
            }
        } catch (RuntimeException e) {
            log.warn("Unable to evict {} cache after report content update", name, e);
        }
    }
}
