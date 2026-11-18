package org.aibles.intellihireresume.entity.enums;

/**
 * QUEUED -> RUNNING -> SUCCEEDED | FAILED; QUEUED -> CANCELED.
 * SUCCEEDED, FAILED and CANCELED can be queued again (reparse / retry).
 */
public enum JobStatus {
    QUEUED, RUNNING, SUCCEEDED, FAILED, CANCELED;

    /** A job in these states is waiting or being worked on, so it must not be queued again. */
    public boolean isActive() {
        return this == QUEUED || this == RUNNING;
    }
}
