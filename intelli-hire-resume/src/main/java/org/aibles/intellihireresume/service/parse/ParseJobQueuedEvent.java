package org.aibles.intellihireresume.service.parse;

/** Published when work is queued (CV parse job, JD parse, JD analysis); pushed to Redis only after the DB commit. */
public record ParseJobQueuedEvent(String jobId, QueuedWorkType type) {

    /** A CV parse job. */
    public ParseJobQueuedEvent(String jobId) {
        this(jobId, QueuedWorkType.RESUME_PARSE);
    }

    public String queueEntry() {
        return type.encode(jobId);
    }
}
