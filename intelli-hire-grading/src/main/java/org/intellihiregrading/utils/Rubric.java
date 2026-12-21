package org.intellihiregrading.utils;

import org.intellihiregrading.dto.AnswerEvaluation;

/**
 * The grading rubric. The model only rates each criterion from 0 to 10; the score of an answer is computed here, so the
 * same ratings always give the same score and the score can be explained criterion by criterion.
 *
 * <pre>score = maxScore x (sum of weight_i x rating_i) / (10 x sum of weight_i)</pre>
 *
 * Technical accuracy is part of "specificity" (a wrong core fact caps it at 3), and covering the main points is part of
 * "structure", so a well-written but wrong answer cannot score well.
 */
public final class Rubric {

    /** Specificity: accurate technical detail, examples. The heaviest criterion. */
    public static final double W_SPECIFICITY = 50;
    /** Structure: ideas in a clear order, main points covered. */
    public static final double W_STRUCTURE = 30;
    /** Delivery: clear, concise, right terms. */
    public static final double W_DELIVERY = 20;

    private static final double W_TOTAL = W_SPECIFICITY + W_STRUCTURE + W_DELIVERY;

    private Rubric() {
    }

    /** True when the model rated all three criteria. */
    public static boolean isComplete(AnswerEvaluation.Criteria c) {
        return c != null && c.getStructure() != null && c.getSpecificity() != null && c.getDelivery() != null;
    }

    /** The weighted rating on a 0-10 scale, or null when a criterion is missing. */
    public static Double weightedRating(AnswerEvaluation.Criteria c) {
        if (!isComplete(c)) return null;
        double sum = W_SPECIFICITY * c.getSpecificity()
                + W_STRUCTURE * c.getStructure()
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
