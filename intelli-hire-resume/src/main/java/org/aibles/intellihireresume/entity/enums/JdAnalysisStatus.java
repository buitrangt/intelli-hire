package org.aibles.intellihireresume.entity.enums;

/** QUEUED -> RUNNING -> COMPLETED | FAILED. A retry is a new analysis, so a row never goes back. */
public enum JdAnalysisStatus {
    QUEUED, RUNNING, COMPLETED, FAILED
}
