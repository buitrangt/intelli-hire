package org.intellihireresume.entity.enums;

/**
 * What the API shows for a CV. NO_FILE / UPLOADED / PARSING / COMPLETED / FAILED are derived on every read
 * from the CV's file and its parse job (ResumeStatusResolver); the resumes.status column is no longer read.
 */
public enum ResumeStatus {
    NO_FILE, UPLOADED, PARSING, COMPLETED, FAILED, DELETED
}
