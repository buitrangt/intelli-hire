package org.aibles.intellihireresume.entity.enums;

/** What an experience entry is. Only paid work (a job or an internship) counts as years of experience. */
public enum ExperienceType {
    WORK(true),
    INTERNSHIP(true),
    PERSONAL_PROJECT(false);

    private final boolean work;

    ExperienceType(boolean work) {
        this.work = work;
    }

    public boolean isWork() {
        return work;
    }
}
