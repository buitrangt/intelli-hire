package org.aibles.intellihireresume.service.parse;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.List;
import org.aibles.intellihireresume.entity.ResumeParseJob;
import org.aibles.intellihireresume.entity.enums.JobStatus;
import org.aibles.intellihireresume.repository.ResumeParseJobRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ParseJobSchedulerTest {

    @Mock ParseQueue queue;
    @Mock ParseWorker worker;
    @Mock org.aibles.intellihireresume.service.jd.JdParseWorker jdParseWorker;
    @Mock org.aibles.intellihireresume.service.jd.JdAnalysisWorker jdAnalysisWorker;
    @Mock ParseJobStateService state;
    @Mock ResumeParseJobRepository jobRepository;
    @InjectMocks ParseJobScheduler scheduler;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(scheduler, "batchSize", 3);
    }

    private ResumeParseJob job(String id) {
        ResumeParseJob j = ResumeParseJob.builder().build();
        j.setId(id);
        return j;
    }

    @Test
    void dispatch_handsEachQueuedIdToAWorkerUntilEmpty() {
        when(queue.pop()).thenReturn("a", "b", null);

        scheduler.dispatch();

        verify(worker).process("a");
        verify(worker).process("b");
        verify(worker, times(2)).process(any());
    }

    @Test
    void dispatch_routesJdEntriesToTheJdWorker() {
        when(queue.pop()).thenReturn("PARSE_JD:jd1", "ANALYZE_MATCH:a1", "job1");

        scheduler.dispatch();

        verify(jdParseWorker).process("jd1");
        verify(jdAnalysisWorker).process("a1");
        verify(worker).process("job1");
        verify(worker, times(1)).process(any());
    }

    @Test
    void dispatch_takesAtMostOneBatchPerTick() {
        when(queue.pop()).thenReturn("a", "b", "c", "d");

        scheduler.dispatch();

        verify(worker, times(3)).process(any());
    }

    @Test
    void dispatch_redisDown_doesNotThrow() {
        when(queue.pop()).thenThrow(new RuntimeException("connection refused"));

        scheduler.dispatch();

        verifyNoInteractions(worker);
    }

    @Test
    void recover_requeuesStuckQueuedAndFailsStuckRunning() {
        when(jobRepository.findByStatusAndUpdatedAtBefore(eq(JobStatus.QUEUED), any())).thenReturn(List.of(job("q1")));
        when(jobRepository.findByStatusAndStartedAtBefore(eq(JobStatus.RUNNING), any())).thenReturn(List.of(job("r1")));

        scheduler.recover();

        verify(queue).push("q1");
        verify(state).fail("r1", ParseJobScheduler.TIMED_OUT);
    }
}
