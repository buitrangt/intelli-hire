package org.aibles.intellihireresume.service.parse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.enums.JdStatus;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.service.jd.JdParseStateService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JdQueueRecoveryTest {

    @Mock ParseQueue queue;
    @Mock JobDescriptionRepository jdRepository;
    @Mock JdParseStateService jdState;
    @Mock org.aibles.intellihireresume.repository.JdAnalysisRepository analysisRepository;
    @Mock org.aibles.intellihireresume.service.jd.JdAnalysisStateService analysisState;
    @InjectMocks JdQueueRecovery recovery;

    private static JobDescription jd(String id) {
        JobDescription jd = JobDescription.builder().build();
        jd.setId(id);
        return jd;
    }

    @Test
    void recover_requeuesStuckUploadedAndFailsStuckParsing() {
        when(jdRepository.findByStatusAndUpdatedAtBefore(eq(JdStatus.UPLOADED), any())).thenReturn(List.of(jd("u1")));
        when(jdRepository.findByStatusAndParseStartedAtBefore(eq(JdStatus.PARSING), any())).thenReturn(List.of(jd("p1")));

        recovery.recover();

        verify(queue).push("PARSE_JD:u1");
        verify(jdState).fail("p1", ParseJobScheduler.TIMED_OUT);
    }

    @Test
    void recover_requeuesStuckQueuedAnalysesAndFailsStuckRunning() {
        org.aibles.intellihireresume.entity.JdAnalysis q = org.aibles.intellihireresume.entity.JdAnalysis.builder().build();
        q.setId("q1");
        org.aibles.intellihireresume.entity.JdAnalysis r = org.aibles.intellihireresume.entity.JdAnalysis.builder().build();
        r.setId("r1");
        when(analysisRepository.findByStatusAndUpdatedAtBefore(eq(org.aibles.intellihireresume.entity.enums.JdAnalysisStatus.QUEUED), any()))
                .thenReturn(List.of(q));
        when(analysisRepository.findByStatusAndStartedAtBefore(eq(org.aibles.intellihireresume.entity.enums.JdAnalysisStatus.RUNNING), any()))
                .thenReturn(List.of(r));

        recovery.recover();

        verify(queue).push("ANALYZE_MATCH:q1");
        verify(analysisState).fail("r1", ParseJobScheduler.TIMED_OUT);
    }
}
