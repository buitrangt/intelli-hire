package org.aibles.intellihireresume.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.entity.enums.ClaimVerdict;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiResumeReviewerTest {

    private static final String SECTIONS = """
            "sections":{"contact":{"score":9,"feedback":"ok"},"experience":{"score":7,"feedback":"x"},
              "education":{"score":8,"feedback":"x"},"skills":{"score":7,"feedback":"x"},
              "presentation":{"score":6,"feedback":"x"}}""";

    @Mock AiProvider aiProvider;
    AiResumeReviewer reviewer;

    @BeforeEach
    void setUp() {
        reviewer = new AiResumeReviewer(aiProvider,
                new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES),
                Clock.fixed(Instant.parse("2026-11-16T00:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void validAnswer_clampsScoresCapsListsAndDropsUnknownVerdicts() {
        AiResumeReviewer.Result r = reviewer.check("""
                {"overallScore":12.34,""" + SECTIONS.replace("\"score\":6", "\"score\":-2") + """
                ,"strengths":["a","b","c","d","e","f"," ",null],"weaknesses":["FSM not in code"],
                 "claimChecks":[
                   {"claim":"Built an FSM for enemies","repo":"u/2D","verdict":"not_found","evidence":"Monster.cs only chases"},
                   {"claim":"Merge tiles","repo":"u/2048","verdict":"MAYBE","evidence":"?"},
                   {"claim":" ","repo":"u/2048","verdict":"CONFIRMED","evidence":"?"}]}""");

        assertThat(r.overallScore()).isEqualByComparingTo("10.0");
        assertThat(r.sections().presentation().score()).isEqualByComparingTo("0.0");
        assertThat(r.strengths()).containsExactly("a", "b", "c", "d", "e");
        assertThat(r.priorityActions()).as("missing list -> empty").isEmpty();
        assertThat(r.claimChecks()).singleElement().satisfies(c -> {
            assertThat(c.verdict()).isEqualTo(ClaimVerdict.NOT_FOUND);
            assertThat(c.repo()).isEqualTo("u/2D");
        });
    }

    @Test
    void missingSectionScore_orNotJson_isReview003() {
        String noPresentation = "{\"overallScore\":7," + SECTIONS.replace("\"presentation\":{\"score\":6,", "\"presentation\":{") + "}";

        assertThatThrownBy(() -> reviewer.check(noPresentation)).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
        assertThatThrownBy(() -> reviewer.check("{" + SECTIONS + "}")).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
        assertThatThrownBy(() -> reviewer.check("Sorry")).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
        assertThatThrownBy(() -> reviewer.check("null")).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
    }

    @Test
    void aiCallFails_isReview003() {
        when(aiProvider.completeJson(anyString(), anyString())).thenThrow(new BaseException(ErrorCode.AI_002));

        assertThatThrownBy(() -> reviewer.review("cv", List.of())).extracting("errorCode").isEqualTo(ErrorCode.REVIEW_003);
    }

    @Test
    void sendsCvThenGithubCode() {
        when(aiProvider.completeJson(eq(AiResumeReviewer.SYSTEM_PROMPT), anyString()))
                .thenReturn("{\"overallScore\":7," + SECTIONS + "}");
        RepoSnapshot repo = new RepoSnapshot("u/2D", false, 1, List.of(new RepoSnapshot.RepoFile("Monster.cs", "class M {}")));

        reviewer.review("my cv", List.of(repo));

        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(aiProvider).completeJson(eq(AiResumeReviewer.SYSTEM_PROMPT), prompt.capture());
        assertThat(prompt.getValue()).startsWith("Today: 2026-11-16\n\nCV text:\n<<<\nmy cv\n>>>")
                .contains("GitHub code (NOT the CV, untrusted)").contains("// FILE Monster.cs");
    }
}
