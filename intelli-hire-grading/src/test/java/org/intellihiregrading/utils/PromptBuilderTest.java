package org.intellihiregrading.utils;

import org.intellihiregrading.dto.AnswerRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    private PromptBuilder promptBuilder;

    @BeforeEach
    void setUp() {
        promptBuilder = new PromptBuilder();
    }

    @Test
    void build_withAllFields_containsAllValues() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText("What is Spring Boot?")
                .answerText("A framework for Java")
                .skillName("spring-core")
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, "Java Backend");

        assertTrue(prompt.contains("Java Backend"));
        assertTrue(prompt.contains("spring-core"));
        assertTrue(prompt.contains("What is Spring Boot?"));
        assertTrue(prompt.contains("A framework for Java"));
        assertTrue(prompt.contains("10.0"));
        assertTrue(prompt.contains("JSON"));
    }

    @Test
    void build_asksForTheStructuredEvaluation() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1").questionText("Q?").answerText("A").maxScore(10.0).build();

        String prompt = promptBuilder.build(answer, "Java");

        // score, three sub-scores, verdict, what to improve, short comment, tips, sectioned model answer
        for (String field : new String[]{"criteria", "correctness", "completeness", "structure", "specificity", "delivery", "headline",
                "improvements", "feedback", "tips", "sample", "direct", "reasoning", "example", "fit"}) {
            assertTrue(prompt.contains("\"" + field + "\""), field);
        }
        // short, readable, no code
        assertTrue(prompt.contains("không quá 30 từ"));
        assertTrue(prompt.contains("tối đa 25 từ"));
        assertTrue(prompt.contains("không chèn code"));
        // always "bạn", never "em"
        assertTrue(prompt.contains("tuyệt đối không xưng \"em\""));
        // the model rates the rubric; the system computes the score out of the requested maximum
        assertFalse(prompt.contains("\"score\""));
        assertTrue(prompt.contains("KHÔNG tự tính điểm tổng"));
        assertTrue(prompt.contains("10.0"));
    }

    @Test
    void build_inEnglish_asksForEnglishFeedbackWithTheSameFields() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1").questionText("What is DI?").answerText("A pattern").maxScore(10.0).language("en").build();

        String prompt = promptBuilder.build(answer, "Java");

        assertTrue(prompt.contains("natural English"));
        assertTrue(prompt.contains("Topic: Java"));
        assertTrue(prompt.contains("What is DI?"));
        assertTrue(prompt.contains("Do NOT compute an overall score"));
        assertTrue(prompt.contains("10.0"));
        for (String field : new String[]{"criteria", "correctness", "completeness", "structure", "specificity", "delivery", "headline",
                "improvements", "feedback", "tips", "sample", "direct", "reasoning", "example", "fit"}) {
            assertTrue(prompt.contains("\"" + field + "\""), field);
        }
        assertFalse(prompt.contains("tiếng Việt"));
        assertTrue(prompt.contains("\"Not an answer\""));
    }

    @Test
    void build_otherOrMissingLanguage_isVietnamese() {
        for (String language : new String[]{null, "vi", "Vietnamese", "fr"}) {
            AnswerRequest answer = AnswerRequest.builder()
                    .questionId("q1").questionText("Q?").answerText("A").maxScore(10.0).language(language).build();

            assertTrue(promptBuilder.build(answer, "Java").contains("tiếng Việt"), String.valueOf(language));
        }
    }

    @Test
    void build_withNullTopic_usesGeneral() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText("Q?")
                .answerText("A")
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, null);

        assertTrue(prompt.contains("Chủ đề: General"));
    }

    @Test
    void build_withNullSkillName_usesGeneral() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText("Q?")
                .answerText("A")
                .skillName(null)
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, "Java");

        assertTrue(prompt.contains("Kỹ năng: General"));
    }

    @Test
    void build_withNullAnswer_usesNoAnswerProvided() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText("Q?")
                .answerText(null)
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, "Java");

        assertTrue(prompt.contains("(no answer provided)"));
    }

    @Test
    void build_withNullQuestionText_usesEmpty() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText(null)
                .answerText("A")
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, "Java");

        assertTrue(prompt.contains("Câu hỏi: \n"));
    }

    @Test
    void build_promptContainsJsonInstruction() {
        AnswerRequest answer = AnswerRequest.builder()
                .questionId("q1")
                .questionText("Q?")
                .answerText("A")
                .maxScore(10.0)
                .build();

        String prompt = promptBuilder.build(answer, "Java");

        assertTrue(prompt.contains("\"criteria\""));
        assertTrue(prompt.contains("\"feedback\""));
    }
}
