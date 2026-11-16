package org.aibles.intellihireresume.service.parse;

/**
 * What a Redis queue entry asks for. One queue and one dispatcher serve all background AI work; the entry is
 * "TYPE:id", except a CV parse which stays a bare job id so entries queued before this change still run.
 * Kept apart from JobType: JobType is a column of resume_parse_jobs and part of the public parse-jobs API.
 */
public enum QueuedWorkType {
    /** id = resume_parse_jobs.id */
    RESUME_PARSE,
    /** id = job_descriptions.id */
    PARSE_JD,
    /** id = jd_analyses.id */
    ANALYZE_MATCH;

    private static final char SEPARATOR = ':';

    public String encode(String id) {
        return this == RESUME_PARSE ? id : name() + SEPARATOR + id;
    }

    /** One decoded queue entry. */
    public record Entry(QueuedWorkType type, String id) {
    }

    /** A bare id, or an unknown prefix, is a CV parse job id (the old format). */
    public static Entry decode(String raw) {
        int sep = raw.indexOf(SEPARATOR);
        if (sep > 0) {
            String prefix = raw.substring(0, sep);
            for (QueuedWorkType type : values()) {
                if (type != RESUME_PARSE && type.name().equals(prefix)) {
                    return new Entry(type, raw.substring(sep + 1));
                }
            }
        }
        return new Entry(RESUME_PARSE, raw);
    }
}
