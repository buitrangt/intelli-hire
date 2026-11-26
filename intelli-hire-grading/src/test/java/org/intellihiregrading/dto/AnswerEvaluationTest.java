package org.intellihiregrading.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AnswerEvaluationTest {

    private AnswerEvaluation full() {
        return AnswerEvaluation.builder()
                .headline("  Đúng hướng, còn thiếu ")
                .criteria(AnswerEvaluation.Criteria.builder().structure(7.0).specificity(14.0).delivery(-2.0).build())
                .improvements(List.of("Nêu rõ cơ chế", " ", "Thêm ví dụ", "Nói về trade-off", "Mục thứ tư"))
                .tips(List.of("Trả lời đủ vài câu", "Nêu một ví dụ thật", "Mục thừa"))
                .sample(AnswerEvaluation.Sample.builder()
                        .direct("JVM chạy bytecode.").reasoning(" Vì bytecode độc lập nền tảng. ")
                        .example(null).fit("Dùng khi triển khai lên nhiều máy.").build())
                .build();
    }

    @Test
    void normalized_trimsCapsAndClamps() {
        AnswerEvaluation n = full().normalized();

        assertEquals("Đúng hướng, còn thiếu", n.getHeadline());
        assertEquals(7.0, n.getCriteria().getStructure());
        assertEquals(10.0, n.getCriteria().getSpecificity());   // clamped down
        assertEquals(0.0, n.getCriteria().getDelivery());       // clamped up
        assertEquals(List.of("Nêu rõ cơ chế", "Thêm ví dụ", "Nói về trade-off"), n.getImprovements()); // blank dropped, max 3
        assertEquals(List.of("Trả lời đủ vài câu", "Nêu một ví dụ thật"), n.getTips());                // max 2
        assertEquals("Vì bytecode độc lập nền tảng.", n.getSample().getReasoning());
        assertNull(n.getSample().getExample());
    }

    @Test
    void normalized_keepsTheLanguage_butItAloneIsNotContent() {
        AnswerEvaluation withLanguage = full();
        withLanguage.setLanguage(" en ");
        assertEquals("en", withLanguage.normalized().getLanguage());
        assertNull(AnswerEvaluation.builder().language("en").build().normalized());
    }

    @Test
    void normalized_nothingUsable_isNull() {
        assertNull(new AnswerEvaluation().normalized());
        assertNull(AnswerEvaluation.builder().headline(" ").improvements(List.of(" ")).tips(List.of())
                .sample(AnswerEvaluation.Sample.builder().direct("  ").build()).build().normalized());
    }

    @Test
    void sampleText_joinsTheParts_skippingMissingOnes() {
        assertEquals("JVM chạy bytecode. Vì bytecode độc lập nền tảng. Dùng khi triển khai lên nhiều máy.",
                full().normalized().sampleText());
        assertNull(new AnswerEvaluation().sampleText());
    }

    @Test
    void json_roundTripsWithSnakeCaseFields() {
        String json = AnswerEvaluation.toJson(full().normalized());

        assertTrue(json.contains("\"headline\""));
        assertTrue(json.contains("\"specificity\":10.0"));
        assertTrue(json.contains("\"direct\""));
        assertFalse(json.contains("sampleText"), "the derived text must not be stored");

        AnswerEvaluation back = AnswerEvaluation.fromJson(json);
        assertEquals("Đúng hướng, còn thiếu", back.getHeadline());
        assertEquals(3, back.getImprovements().size());
        assertEquals("JVM chạy bytecode.", back.getSample().getDirect());
    }

    @Test
    void fromJson_badOrEmptyInput_isNull() {
        assertNull(AnswerEvaluation.fromJson(null));
        assertNull(AnswerEvaluation.fromJson(" "));
        assertNull(AnswerEvaluation.fromJson("{not json"));
    }
}
