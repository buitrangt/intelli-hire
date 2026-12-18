package org.intellihireresume.service.impl;

import org.intellihireresume.entity.enums.JobStatus;
import org.intellihireresume.entity.enums.ResumeStatus;

/** A CV's status from what really exists: its file and the state of its (single) parse job. */
final class ResumeStatusResolver {

    private ResumeStatusResolver() {
    }

    /** {@code job} null = never parsed. */
    static ResumeStatus of(boolean hasFile, JobStatus job) {
        if (!hasFile) {
            return ResumeStatus.NO_FILE;
        }
        if (job == null) {
            return ResumeStatus.UPLOADED;
        }
        return switch (job) {
            case QUEUED, RUNNING -> ResumeStatus.PARSING;
            case SUCCEEDED -> ResumeStatus.COMPLETED;
            case FAILED -> ResumeStatus.FAILED;
            case CANCELED -> ResumeStatus.UPLOADED;
        };
    }
}
