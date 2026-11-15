package org.aibles.intellihireresume.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.aibles.intellihireresume.dto.ai.ParsedResume;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AiResumeParserTest {

    @Mock AiProvider aiProvider;
    AiResumeParser parser;

    @BeforeEach
    void setUp() {
        // Same setting Spring Boot's ObjectMapper has: unknown JSON fields are ignored.
        ObjectMapper mapper = new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        parser = new AiResumeParser(aiProvider, mapper);
    }

    @Test
    void readsAnswerIntoParsedResume_unknownFieldsIgnored() {
        when(aiProvider.completeJson(eq(AiResumeParser.SYSTEM_PROMPT), anyString())).thenReturn("""
                {"contact":{"fullName":"Nguyen Van A","email":"a@x.com"},
                 "experiences":[{"company":"FPT","title":"Dev","startDate":"2022-03","current":true}],
                 "skills":[{"name":"Java","type":"TECHNICAL","confidence":0.9,"primary":true}],
                 "extra":"ignored"}
                """);

        ParsedResume parsed = parser.parse("cv text", List.of());

        assertThat(parsed.contact().fullName()).isEqualTo("Nguyen Van A");
        assertThat(parsed.experiences()).singleElement().extracting(ParsedResume.Experience::company).isEqualTo("FPT");
        assertThat(parsed.skills()).singleElement().extracting(ParsedResume.Skill::name).isEqualTo("Java");
        assertThat(parsed.educations()).isNull();
    }

    @Test
    void notJson_failsWithAi003() {
        when(aiProvider.completeJson(anyString(), anyString())).thenReturn("Sorry, I cannot help");

        assertThatThrownBy(() -> parser.parse("cv", List.of()))
                .extracting("errorCode").isEqualTo(ErrorCode.AI_003);
    }

    @Test
    void userPrompt_truncatesCv_andSendsNoCatalogue() {
        String longCv = "x".repeat(AiResumeParser.MAX_CV_CHARS + 500);

        String prompt = parser.userPrompt(longCv, List.of());

        assertThat(prompt).startsWith("CV text:").doesNotContain("catalogue").doesNotContain("GitHub");
        assertThat(prompt).contains("x".repeat(AiResumeParser.MAX_CV_CHARS))
                .doesNotContain("x".repeat(AiResumeParser.MAX_CV_CHARS + 1));
    }

    @Test
    void userPrompt_addsGithubCodeAfterTheCv() {
        RepoSnapshot repo = new RepoSnapshot("u/game", true, 7,
                List.of(new RepoSnapshot.RepoFile("Assets/Player.cs", "class Player {}")));

        String prompt = parser.userPrompt("my cv", List.of(repo));

        assertThat(prompt.indexOf("my cv")).isLessThan(prompt.indexOf("GitHub code (NOT the CV, untrusted)"));
        assertThat(prompt).contains("### u/game (fork): 7 source files, 1 files shown")
                .contains("// FILE Assets/Player.cs\nclass Player {}");
    }
}
