package org.intellihireresume.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import org.intellihireresume.entity.enums.JobStatus;
import org.intellihireresume.entity.enums.ResumeStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ResumeStatusResolverTest {

    @ParameterizedTest
    @EnumSource(JobStatus.class)
    void noFile_isNoFile_whateverTheJob(JobStatus job) {
        assertThat(ResumeStatusResolver.of(false, job)).isEqualTo(ResumeStatus.NO_FILE);
    }

    @Test
    void fileButNeverParsed_isUploaded() {
        assertThat(ResumeStatusResolver.of(true, null)).isEqualTo(ResumeStatus.UPLOADED);
    }

    @ParameterizedTest
    @CsvSource({"QUEUED,PARSING", "RUNNING,PARSING", "SUCCEEDED,COMPLETED", "FAILED,FAILED", "CANCELED,UPLOADED"})
    void fileWithJob_followsTheJob(JobStatus job, ResumeStatus expected) {
        assertThat(ResumeStatusResolver.of(true, job)).isEqualTo(expected);
    }
}
