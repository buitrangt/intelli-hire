package org.aibles.intellihireresume.service.parse;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class QueuedWorkTypeTest {

    @Test
    void resumeParse_staysABareIdForOldEntries() {
        assertThat(QueuedWorkType.RESUME_PARSE.encode("j1")).isEqualTo("j1");
        assertThat(QueuedWorkType.decode("j1")).isEqualTo(new QueuedWorkType.Entry(QueuedWorkType.RESUME_PARSE, "j1"));
    }

    @Test
    void jdTypes_roundTrip() {
        for (QueuedWorkType type : new QueuedWorkType[] {QueuedWorkType.PARSE_JD, QueuedWorkType.ANALYZE_MATCH}) {
            assertThat(QueuedWorkType.decode(type.encode("abc-1"))).isEqualTo(new QueuedWorkType.Entry(type, "abc-1"));
        }
        assertThat(QueuedWorkType.PARSE_JD.encode("x")).isEqualTo("PARSE_JD:x");
    }

    @Test
    void unknownPrefix_isTreatedAsAResumeJobId() {
        assertThat(QueuedWorkType.decode("OTHER:x").type()).isEqualTo(QueuedWorkType.RESUME_PARSE);
        assertThat(QueuedWorkType.decode("RESUME_PARSE:x").id()).isEqualTo("RESUME_PARSE:x");
    }
}
