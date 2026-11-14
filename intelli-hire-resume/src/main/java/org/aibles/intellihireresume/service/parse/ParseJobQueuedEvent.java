package org.aibles.intellihireresume.service.parse;

/** Published when a job is set to QUEUED; pushed to Redis only after the DB commit. */
public record ParseJobQueuedEvent(String jobId) {
}
