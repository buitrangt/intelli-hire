package org.aibles.intellihireresume.service.jd;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.entity.JobDescription.Requirements;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.service.ai.AiJdParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JdParseWorkerTest {

    private static final String JD = "jd1";

    @Mock JdParseStateService state;
    @Mock AiJdParser aiJdParser;
    @InjectMocks JdParseWorker worker;

    @Test
    void notClaimed_doesNothing() {
        when(state.claim(JD)).thenReturn(Optional.empty());

        worker.process(JD);

        verifyNoInteractions(aiJdParser);
        verify(state, never()).parsed(anyString(), any());
    }

    @Test
    void success_storesRequirements() {
        Requirements r = new Requirements("Dev", "MID", List.of(), List.of(), List.of("APIs"), null, "en");
        when(state.claim(JD)).thenReturn(Optional.of("JD text"));
        when(aiJdParser.parse("JD text")).thenReturn(r);

        worker.process(JD);

        verify(state).parsed(JD, r);
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void aiFailure_marksFailedWithReason() {
        when(state.claim(JD)).thenReturn(Optional.of("JD text"));
        when(aiJdParser.parse("JD text")).thenThrow(new BaseException(ErrorCode.JD_006));

        worker.process(JD);

        verify(state).fail(JD, ErrorCode.JD_006.getMessage());
        verify(state, never()).parsed(anyString(), any());
    }

    @Test
    void aiNotConfigured_marksFailedWithThatReason() {
        when(state.claim(JD)).thenReturn(Optional.of("JD text"));
        when(aiJdParser.parse("JD text")).thenThrow(new BaseException(ErrorCode.AI_001));

        worker.process(JD);

        verify(state).fail(JD, ErrorCode.AI_001.getMessage());
    }

    @Test
    void crash_marksFailedAndDoesNotThrow() {
        when(state.claim(JD)).thenReturn(Optional.of("JD text"));
        when(aiJdParser.parse("JD text")).thenThrow(new IllegalStateException("boom"));

        worker.process(JD);

        verify(state).fail(eq(JD), startsWith("Unexpected error"));
    }
}
