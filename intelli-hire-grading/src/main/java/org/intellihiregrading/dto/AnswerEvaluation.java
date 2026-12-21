package org.intellihiregrading.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What the candidate sees for one answer besides the score: a short verdict, five rubric ratings, what to improve,
 * tips (only for answers too weak to coach), and a model answer in short sections. Stored as JSON.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnswerEvaluation {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int MAX_IMPROVEMENTS = 3;
    private static final int MAX_TIPS = 2;

    /** Language the evaluation is written in: "en" or "vi". Set by the grading service, not by the model. */
    private String language;
    /** 2-5 words, e.g. "Đúng hướng, còn thiếu". */
    private String headline;
    private Criteria criteria;
    /** At most 3 short items. */
    private List<String> improvements;
    /** At most 2, only when the answer is empty, too short or off topic. */
    private List<String> tips;
    private Sample sample;

    /** Ratings of the grading rubric, each 0-10 (see {@code Rubric} for the weights). */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Criteria {
        /** Độ đúng kỹ thuật: what the answer states is true. */
        private Double correctness;
        /** Độ đầy đủ: covers the main points the question asks for. */
        private Double completeness;
        /** Cấu trúc: ideas in a clear order. */
        private Double structure;
        /** Độ cụ thể: precise details and examples instead of generalities. */
        private Double specificity;
        /** Cách diễn đạt: clear, concise, right terms. */
        private Double delivery;
    }

    /** The model answer, one short sentence per part. */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Sample {
        private String direct;
        private String reasoning;
        private String example;
        private String fit;
    }

    /** The model answer as one paragraph (for consumers that only know plain text). */
    @JsonIgnore
    public String sampleText() {
        if (sample == null) return null;
        String text = Stream.of(sample.direct, sample.reasoning, sample.example, sample.fit)
                .filter(AnswerEvaluation::hasText)
                .map(String::trim)
                .collect(Collectors.joining(" "));
        return text.isEmpty() ? null : text;
    }

    /** Trimmed, capped and clamped; null when the model sent nothing usable. */
    public AnswerEvaluation normalized() {
        AnswerEvaluation out = AnswerEvaluation.builder()
                .language(hasText(language) ? language.trim() : null)
                .headline(hasText(headline) ? headline.trim() : null)
                .criteria(criteria == null ? null : Criteria.builder()
                        .correctness(clamp(criteria.correctness))
                        .completeness(clamp(criteria.completeness))
                        .structure(clamp(criteria.structure))
                        .specificity(clamp(criteria.specificity))
                        .delivery(clamp(criteria.delivery))
                        .build())
                .improvements(clean(improvements, MAX_IMPROVEMENTS))
                .tips(clean(tips, MAX_TIPS))
                .sample(sample == null ? null : Sample.builder()
                        .direct(trimOrNull(sample.direct))
                        .reasoning(trimOrNull(sample.reasoning))
                        .example(trimOrNull(sample.example))
                        .fit(trimOrNull(sample.fit))
                        .build())
                .build();
        boolean empty = out.headline == null
                && (out.criteria == null || (out.criteria.correctness == null && out.criteria.completeness == null
                        && out.criteria.structure == null && out.criteria.specificity == null
                        && out.criteria.delivery == null))
                && out.improvements.isEmpty() && out.tips.isEmpty() && out.sampleText() == null;
        return empty ? null : out;
    }

    public static String toJson(AnswerEvaluation evaluation) {
        if (evaluation == null) return null;
        try {
            return JSON.writeValueAsString(evaluation);
        } catch (Exception e) {
            return null;
        }
    }

    public static AnswerEvaluation fromJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return JSON.readValue(json, AnswerEvaluation.class);
        } catch (Exception e) {
            return null;
        }
    }

    private static Double clamp(Double value) {
        return value == null ? null : Math.max(0.0, Math.min(10.0, value));
    }

    private static List<String> clean(List<String> items, int max) {
        if (items == null) return List.of();
        return items.stream().filter(AnswerEvaluation::hasText).map(String::trim).limit(max).toList();
    }

    private static String trimOrNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
