package org.aibles.intellihirequestion.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class GenerateQuestionsRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static GenerateQuestionsRequest request(String resumeId, String jdAnalysisId) {
        GenerateQuestionsRequest r = new GenerateQuestionsRequest();
        r.setResumeId(resumeId);
        r.setJdAnalysisId(jdAnalysisId);
        return r;
    }

    @Test
    void exactlyOneSource_isValid() {
        assertThat(validator.validate(request("r1", null))).isEmpty();
        assertThat(validator.validate(request(null, "a1"))).isEmpty();
        assertThat(request(null, "a1").forJdAnalysis()).isTrue();
    }

    @Test
    void noneOrBoth_isInvalid() {
        assertThat(validator.validate(request(null, " "))).extracting(v -> v.getPropertyPath().toString())
                .containsExactly("sourceValid");
        assertThat(validator.validate(request("r1", "a1"))).hasSize(1);
    }
}
