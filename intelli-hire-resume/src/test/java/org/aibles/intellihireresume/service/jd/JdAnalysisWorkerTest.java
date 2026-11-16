package org.aibles.intellihireresume.service.jd;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.aibles.intellihireresume.config.AiProperties;
import org.aibles.intellihireresume.entity.JdAnalysis;
import org.aibles.intellihireresume.entity.JdAnalysis.PracticeItem;
import org.aibles.intellihireresume.entity.JobDescription;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.repository.JobDescriptionRepository;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeSkillRepository;
import org.aibles.intellihireresume.service.ai.AiJdMatcher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JdAnalysisWorkerTest {

    private static final String ANALYSIS = "a1";
    private static final JobDescription.Requirements REQ = new JobDescription.Requirements("Dev", "MID",
            List.of(new JobDescription.SkillRequirement("Java", null)), List.of(), List.of(), null, "en");

    @Mock JdAnalysisStateService state;
    @Mock JobDescriptionRepository jdRepository;
    @Mock ResumeRepository resumeRepository;
    @Mock ResumeSkillRepository resumeSkillRepository;
    @Mock AiJdMatcher aiJdMatcher;
    JdAnalysisWorker worker;

    @BeforeEach
    void setUp() {
        AiProperties props = new AiProperties("openrouter",
                new AiProperties.OpenRouter("key", "openai/gpt-4o-mini", "http://x", 60, 3));
        worker = new JdAnalysisWorker(state, jdRepository, resumeRepository, resumeSkillRepository, aiJdMatcher, props);
    }

    private void claimed(String cvText) {
        JdAnalysis a = JdAnalysis.builder().jobDescriptionId("jd1").resumeId("r1").build();
        a.setId(ANALYSIS);
        when(state.claim(ANALYSIS)).thenReturn(Optional.of(a));
        lenient().when(jdRepository.findById("jd1"))
                .thenReturn(Optional.of(JobDescription.builder().requirements(REQ).build()));
        lenient().when(resumeRepository.findById("r1")).thenReturn(Optional.of(Resume.builder().rawText(cvText).build()));
        lenient().when(resumeSkillRepository.findByResumeIdOrderByPrimaryDescCreatedAtAsc("r1")).thenReturn(List.of());
    }

    @Test
    void notClaimed_doesNothing() {
        when(state.claim(ANALYSIS)).thenReturn(Optional.empty());

        worker.process(ANALYSIS);

        verifyNoInteractions(aiJdMatcher);
    }

    @Test
    void success_completesWithModelName() {
        claimed("Java dev");
        AiJdMatcher.Result result = new AiJdMatcher.Result(new BigDecimal("70.0"), List.of(), List.of(), List.of(),
                List.of(new PracticeItem("Kafka", "Kafka", 1, "r", List.of("technical"), "MEDIUM")), "ok");
        when(aiJdMatcher.match(REQ, "Java dev", List.of())).thenReturn(result);

        worker.process(ANALYSIS);

        verify(state).complete(ANALYSIS, result, "openai/gpt-4o-mini");
        verify(state, never()).fail(anyString(), anyString());
    }

    @Test
    void aiFailure_marksFailed() {
        claimed("Java dev");
        when(aiJdMatcher.match(any(), anyString(), any())).thenThrow(new BaseException(ErrorCode.JD_006));

        worker.process(ANALYSIS);

        verify(state).fail(ANALYSIS, ErrorCode.JD_006.getMessage());
        verify(state, never()).complete(anyString(), any(), any());
    }

    @Test
    void cvTextGone_marksFailedWithoutCallingAi() {
        claimed(" ");

        worker.process(ANALYSIS);

        verify(state).fail(eq(ANALYSIS), eq(ErrorCode.JD_005.getMessage()));
        verifyNoInteractions(aiJdMatcher);
    }
}
