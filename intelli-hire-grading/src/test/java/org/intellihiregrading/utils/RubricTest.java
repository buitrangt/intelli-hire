package org.intellihiregrading.utils;

import org.intellihiregrading.dto.AnswerEvaluation.Criteria;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RubricTest {

    private static Criteria all(double c, double comp, double st, double sp, double d) {
        return Criteria.builder().correctness(c).completeness(comp).structure(st).specificity(sp).delivery(d).build();
    }

    @Test
    void score_isTheWeightedAverageOfTheRatings() {
        // (40*8 + 20*6 + 15*7 + 15*5 + 10*9) / 100 = 7.1  ->  7.1 / 10 of the max
        assertEquals(7.1, Rubric.weightedRating(all(8, 6, 7, 5, 9)), 1e-9);
        assertEquals(7.1, Rubric.score(all(8, 6, 7, 5, 9), 10.0), 1e-9);
        assertEquals(14.2, Rubric.score(all(8, 6, 7, 5, 9), 20.0), 1e-9);
    }

    @Test
    void score_perfectAndEmpty() {
        assertEquals(10.0, Rubric.score(all(10, 10, 10, 10, 10), 10.0));
        assertEquals(0.0, Rubric.score(all(0, 0, 0, 0, 0), 10.0));
    }

    @Test
    void score_correctnessWeighsMoreThanDelivery() {
        double wrongButWellSaid = Rubric.score(all(0, 5, 10, 10, 10), 10.0);
        double rightButPlain = Rubric.score(all(10, 5, 5, 5, 5), 10.0);
        assertTrue(rightButPlain > wrongButWellSaid);
    }

    @Test
    void score_isStableForTheSameRatings() {
        assertEquals(Rubric.score(all(7, 7, 6, 5, 8), 10.0), Rubric.score(all(7, 7, 6, 5, 8), 10.0));
    }

    @Test
    void score_isNullWhenARatingIsMissing() {
        Criteria partial = Criteria.builder().structure(7.0).specificity(5.0).delivery(8.0).build();
        assertFalse(Rubric.isComplete(partial));
        assertNull(Rubric.score(partial, 10.0));
        assertNull(Rubric.score(null, 10.0));
    }

    @Test
    void weightsAddUpToOneHundred() {
        assertEquals(100.0, Rubric.W_CORRECTNESS + Rubric.W_COMPLETENESS + Rubric.W_STRUCTURE
                + Rubric.W_SPECIFICITY + Rubric.W_DELIVERY);
    }
}
