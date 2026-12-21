package org.intellihiregrading.utils;

import org.intellihiregrading.dto.AnswerEvaluation;

/**
 * The grading rubric. The model only rates each criterion from 0 to 10; the score of an answer is computed here, so the
 * same ratings always give the same score and the score can be explained criterion by criterion.
 *
 * <pre>score = maxScore x (sum of weight_i x rating_i) / (10 x sum of weight_i)</pre>
 */
public final class Rubric {

    /** Technical accuracy: what the answer states is true. */
    public static final double W_CORRECTNESS = 40;
    /** Completeness: covers the main points the question asks for. */
    public static final double W_COMPLETENESS = 20;
    /** Structure: ideas in a clear order. */
    public static final double W_STRUCTURE = 15;
    /** Specificity: precise details and real examples. */
    public static final double W_SPECIFICITY = 15;
    /** Delivery: clear, concise, right terms. */
    public static final double W_DELIVERY = 10;

    private static final double W_TOTAL =
            W_CORRECTNESS + W_COMPLETENESS + W_STRUCTURE + W_SPECIFICITY + W_DELIVERY;

    private Rubric() {
    }

    /** True when the model rated all five criteria. */
    public static boolean isComplete(AnswerEvaluation.Criteria c) {
        return c != null && c.getCorrectness() != null && c.getCompleteness() != null
                && c.getStructure() != null && c.getSpecificity() != null && c.getDelivery() != null;
    }

    /** The weighted rating on a 0-10 scale, or null when a criterion is missing. */
    public static Double weightedRating(AnswerEvaluation.Criteria c) {
        if (!isComplete(c)) return null;
        double sum = W_CORRECTNESS * c.getCorrectness()
                + W_COMPLETENESS * c.getCompleteness()
                + W_STRUCTURE * c.getStructure()
                + W_SPECIFICITY * c.getSpecificity()
                + W_DELIVERY * c.getDelivery();
        return sum / W_TOTAL;
    }

    /** The score out of {@code maxScore}, rounded to 0.1, or null when a criterion is missing. */
    public static Double score(AnswerEvaluation.Criteria c, double maxScore) {
        Double rating = weightedRating(c);
        if (rating == null) return null;
        double score = maxScore * rating / 10.0;
        return Math.round(score * 10.0) / 10.0;
    }
}
