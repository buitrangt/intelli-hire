package org.aibles.intellihirequestion.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Spec section 3.4 limits. */
class RubricRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static RubricRequest valid() {
        RubricRequest request = new RubricRequest();
        request.setCriteria("criteria");
        return request;
    }

    private Set<String> violatedFields(RubricRequest request) {
        Set<ConstraintViolation<RubricRequest>> violations = validator.validate(request);
        return violations.stream().map(v -> v.getPropertyPath().toString()).collect(java.util.stream.Collectors.toSet());
    }

    @Test
    void valid_minimalRequestPasses() {
        assertThat(violatedFields(valid())).isEmpty();
    }

    @Test
    void criteria_requiredAndMax5000() {
        RubricRequest blank = valid();
        blank.setCriteria(" ");
        RubricRequest tooLong = valid();
        tooLong.setCriteria("x".repeat(5001));

        assertThat(violatedFields(blank)).containsExactly("criteria");
        assertThat(violatedFields(tooLong)).containsExactly("criteria");
    }

    @Test
    void exampleAnswer_max10000_andMaxScore1to100() {
        RubricRequest request = valid();
        request.setExampleAnswer("x".repeat(10001));
        request.setMaxScore(101);
        RubricRequest zero = valid();
        zero.setMaxScore(0);

        assertThat(violatedFields(request)).containsExactlyInAnyOrder("exampleAnswer", "maxScore");
        assertThat(violatedFields(zero)).containsExactly("maxScore");
    }
}
