package org.intellihiregrading.utils;

import org.intellihiregrading.dto.AnswerEvaluation.Criteria;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RubricTest {

    private static Criteria of(double structure, double specificity, double delivery) {
        return Criteria.builder().structure(structure).specificity(specificity).delivery(delivery).build();
    }

    @Test
    void score_isTheWeightedAverageOfTheRatings() {
        // (50*7 + 30*8 + 20*9) / 100 = 7.7  ->  7.7 / 10 of the max
        assertEquals(7.7, Rubric.weightedRating(of(8, 7, 9)), 1e-9);
        assertEquals(7.7, Rubric.score(of(8, 7, 9), 10.0), 1e-9);
        assertEquals(15.4, Rubric.score(of(8, 7, 9), 20.0), 1e-9);
    }

    @Test
    void score_perfectAndEmpty() {
        assertEquals(10.0, Rubric.score(of(10, 10, 10), 10.0));
        assertEquals(0.0, Rubric.score(of(0, 0, 0), 10.0));
    }

    @Test
    void score_specificityWeighsMoreThanDelivery() {
        double wellSaidButWrong = Rubric.score(of(10, 0, 10), 10.0);
        double rightButPlain = Rubric.score(of(5, 10, 5), 10.0);
        assertTrue(rightButPlain > wellSaidButWrong);
    }

    @Test
    void score_isStableForTheSameRatings() {
        assertEquals(Rubric.score(of(7, 6, 8), 10.0), Rubric.score(of(7, 6, 8), 10.0));
    }

    @Test
    void score_isNullWhenARatingIsMissing() {
        Criteria partial = Criteria.builder().structure(7.0).specificity(5.0).build();
        assertFalse(Rubric.isComplete(partial));
        assertNull(Rubric.score(partial, 10.0));
        assertNull(Rubric.score(null, 10.0));
    }

    @Test
    void weightsAddUpToOneHundred() {
        assertEquals(100.0, Rubric.W_SPECIFICITY + Rubric.W_STRUCTURE + Rubric.W_DELIVERY);
    }
}
