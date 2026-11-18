package org.aibles.intellihireresume.entity.enums;

/**
 * UPLOADED (waiting for the AI parse) -> PARSING -> PARSED | FAILED. Editing the text or a reparse
 * puts it back to UPLOADED. DELETED is the soft delete.
 */
public enum JdStatus {
    UPLOADED, PARSING, PARSED, FAILED, DELETED;

    /** The parse is queued or running: the text must not change under it. */
    public boolean isParseActive() {
        return this == UPLOADED || this == PARSING;
    }
}
